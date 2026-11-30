package com.accessmap.app.routing

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.provider.Settings
import androidx.core.content.ContextCompat

sealed class GpsOriginResult {
    data class Success(val node: CampusNode, val distanceMeters: Double, val location: Location) : GpsOriginResult()
    data class OutsideCampus(val nearestNode: CampusNode, val distanceMeters: Double) : GpsOriginResult()
    data object NoPermission : GpsOriginResult()
    data object LocationUnavailable : GpsOriginResult()
}

/**
 * Shared GPS helper using Android's built-in LocationManager (no Google Play Services or API key).
 */
object CampusLocationHelper {

    // Maximum distance from any LPU node to consider the user "on campus"
    const val MAX_CAMPUS_RADIUS_METERS = 5000.0

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    fun getBestLastKnownLocation(context: Context): Location? {
        if (!hasLocationPermission(context)) return null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        var best: Location? = null
        for (provider in providers) {
            val loc = try {
                if (lm.isProviderEnabled(provider)) lm.getLastKnownLocation(provider) else null
            } catch (_: SecurityException) {
                null
            } catch (_: Exception) {
                null
            } ?: continue
            if (best == null || loc.accuracy < best.accuracy || loc.time > best.time + 60_000L) {
                best = loc
            }
        }
        return best
    }

    fun nearestCampusNodeFromGps(
        context: Context,
        graph: CampusGraph,
        knownLocation: Location? = null
    ): GpsOriginResult {
        if (!hasLocationPermission(context)) return GpsOriginResult.NoPermission
        val loc = knownLocation ?: getBestLastKnownLocation(context) ?: return GpsOriginResult.LocationUnavailable
        val (nearest, dist) = graph.nearestNodeWithDistance(loc.latitude, loc.longitude)
            ?: return GpsOriginResult.LocationUnavailable
        return if (dist <= MAX_CAMPUS_RADIUS_METERS) {
            GpsOriginResult.Success(nearest, dist, loc)
        } else {
            GpsOriginResult.OutsideCampus(nearest, dist)
        }
    }

    fun openAppPermissionSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    /**
     * Opens Android's native share sheet (SMS, WhatsApp, etc.) with the user's live GPS
     * coordinates and nearest LPU landmark (100% free, no API key).
     */
    fun shareCurrentLocation(
        context: Context,
        graph: CampusGraph,
        knownLocation: Location? = null
    ) {
        val loc = knownLocation ?: getBestLastKnownLocation(context)
        val lat = loc?.latitude ?: 31.2525
        val lon = loc?.longitude ?: 75.7038
        val nearest = graph.nearestNodeWithDistance(lat, lon)?.first
        val landmarkText = nearest?.let { "Near ${it.name} (${it.id})" } ?: "LPU Campus"
        val gpsNote = if (loc != null) "Live GPS" else "Campus Fallback (GPS unavailable)"
        val message = buildString {
            appendLine("🆘 AccessMap LPU — Location / SOS Share")
            appendLine("📍 $landmarkText ($gpsNote)")
            appendLine("Coordinates: ${"%.5f".format(lat)}, ${"%.5f".format(lon)}")
            append("Map: https://maps.google.com/?q=$lat,$lon")
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "My LPU Campus Location (AccessMap SOS)")
            putExtra(Intent.EXTRA_TEXT, message)
        }
        val chooser = Intent.createChooser(shareIntent, "Share Live Location / SOS").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}

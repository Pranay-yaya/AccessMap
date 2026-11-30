package com.accessmap.app.sos

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.telephony.SmsManager
import androidx.core.content.ContextCompat
import com.accessmap.app.routing.LPU_CAMPUS_NODES
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class SosLocation(val lat: Double, val lon: Double, val nearestBuilding: String?)

data class SosResult(val sent: Int, val failed: Int, val message: String)

private fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val earthRadius = 6371000.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2).pow(2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
    return 2 * earthRadius * atan2(sqrt(a), sqrt(1 - a))
}

object SosLocationProvider {

    /** Best recent position the phone already knows, with the nearest surveyed building. */
    @SuppressLint("MissingPermission")
    fun lastKnown(context: Context): SosLocation? {
        val fine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!fine && !coarse) return null

        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val best = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
            .mapNotNull { provider ->
                runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
            }
            .maxByOrNull { it.time }
            ?: return null

        val nearest = LPU_CAMPUS_NODES.minByOrNull {
            distanceMeters(best.latitude, best.longitude, it.latitude, it.longitude)
        }
        val nearestName = nearest?.takeIf {
            distanceMeters(best.latitude, best.longitude, it.latitude, it.longitude) <= 500.0
        }?.name

        return SosLocation(best.latitude, best.longitude, nearestName)
    }
}

object SosSender {

    fun buildMessage(userName: String, location: SosLocation?): String {
        val who = if (userName.isBlank()) "Someone" else userName
        val text = StringBuilder("SOS! $who needs help at LPU campus.")
        if (location != null) {
            val lat = String.format(Locale.US, "%.5f", location.lat)
            val lon = String.format(Locale.US, "%.5f", location.lon)
            text.append(" Location: https://maps.google.com/?q=$lat,$lon")
            location.nearestBuilding?.let { text.append(" (near $it)") }
        } else {
            text.append(" Exact location unavailable.")
        }
        text.append(" - sent from AccessMap")
        return text.toString()
    }

    private fun smsManager(context: Context): SmsManager =
        if (Build.VERSION.SDK_INT >= 31) {
            context.getSystemService(SmsManager::class.java)
        } else {
            @Suppress("DEPRECATION")
            SmsManager.getDefault()
        }

    private fun cleanNumber(raw: String): String =
        raw.filter { it.isDigit() || it == '+' }

    /**
     * Hands the message to the phone's SMS service for every contact.
     * "sent" means the phone accepted it, not that it was delivered.
     */
    fun send(
        context: Context,
        userName: String,
        contacts: List<EmergencyContact>,
        location: SosLocation?
    ): SosResult {
        val message = buildMessage(userName, location)
        val sms = smsManager(context)
        var sent = 0
        var failed = 0
        for (contact in contacts) {
            try {
                val parts = sms.divideMessage(message)
                sms.sendMultipartTextMessage(cleanNumber(contact.phone), null, parts, null, null)
                sent++
            } catch (e: Exception) {
                failed++
            }
        }
        return SosResult(sent, failed, message)
    }

    /** Opens the normal SMS app with the numbers and text filled in. */
    fun smsAppIntent(contacts: List<EmergencyContact>, message: String): Intent {
        val numbers = contacts.joinToString(";") { cleanNumber(it.phone) }
        return Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$numbers")).apply {
            putExtra("sms_body", message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}

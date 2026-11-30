package com.accessmap.app.sos

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay

private const val MAX_CONTACTS = 3
private const val COUNTDOWN_SECONDS = 5
private val SosRed = Color(0xFFC62828)

/** Big red button. Put it on the home and map screens. */
@Composable
fun SosButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 56.dp)
            .semantics {
                contentDescription =
                    "Emergency SOS. Sends your location to your emergency contacts."
            },
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = SosRed,
            contentColor = Color.White
        )
    ) {
        Text("🆘  SOS", fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

/** Screen where the user saves their name and up to three emergency contacts. */
@Composable
fun EmergencyContactsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val store = remember { EmergencyContactStore(context) }
    var userName by remember { mutableStateOf(store.userName) }
    val saved = remember { store.getContacts() }
    val names = remember {
        mutableStateListOf<String>().apply {
            repeat(MAX_CONTACTS) { add(saved.getOrNull(it)?.name ?: "") }
        }
    }
    val phones = remember {
        mutableStateListOf<String>().apply {
            repeat(MAX_CONTACTS) { add(saved.getOrNull(it)?.phone ?: "") }
        }
    }
    var feedback by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TextButton(onClick = onBack) { Text("← Back") }

        Text(
            text = "Emergency contacts",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "These details stay on this phone only. When you press SOS, " +
                "they receive an SMS with your location.",
            style = MaterialTheme.typography.bodyMedium
        )

        OutlinedTextField(
            value = userName,
            onValueChange = { userName = it },
            label = { Text("Your name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        for (i in 0 until MAX_CONTACTS) {
            Text(
                text = "Contact ${i + 1}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            OutlinedTextField(
                value = names[i],
                onValueChange = { names[i] = it },
                label = { Text("Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = phones[i],
                onValueChange = { phones[i] = it },
                label = { Text("Phone number") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Button(
            onClick = {
                val contacts = mutableListOf<EmergencyContact>()
                var invalid = false
                for (i in 0 until MAX_CONTACTS) {
                    val phone = phones[i].trim()
                    if (phone.isBlank()) continue
                    if (phone.count { it.isDigit() } < 7) {
                        invalid = true
                    } else {
                        contacts.add(
                            EmergencyContact(
                                names[i].trim().ifBlank { "Contact ${i + 1}" },
                                phone
                            )
                        )
                    }
                }
                when {
                    invalid -> {
                        isError = true
                        feedback = "Check the phone numbers: each needs at least 7 digits."
                    }
                    contacts.isEmpty() -> {
                        isError = true
                        feedback = "Add at least one contact with a phone number."
                    }
                    else -> {
                        store.userName = userName
                        store.saveContacts(contacts)
                        isError = false
                        feedback = "Saved ${contacts.size} contact(s)."
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("Save", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }

        feedback?.let {
            Text(
                text = it,
                color = if (isError) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

/**
 * Show this when the user taps SOS.
 * Flow: counts down 5 seconds (with Cancel), then sends the SMS to every saved contact.
 */
@Composable
fun SosDialog(onDismiss: () -> Unit, onOpenContacts: () -> Unit) {
    val context = LocalContext.current
    val store = remember { EmergencyContactStore(context) }
    val contacts = remember { store.getContacts() }

    var smsGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDenied by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        smsGranted = granted
        permissionDenied = !granted
    }
    var secondsLeft by remember { mutableStateOf(COUNTDOWN_SECONDS) }
    var result by remember { mutableStateOf<SosResult?>(null) }

    LaunchedEffect(smsGranted) {
        if (contacts.isEmpty()) return@LaunchedEffect
        if (!smsGranted) {
            if (!permissionDenied) permissionLauncher.launch(Manifest.permission.SEND_SMS)
            return@LaunchedEffect
        }
        secondsLeft = COUNTDOWN_SECONDS
        while (secondsLeft > 0) {
            delay(1000)
            secondsLeft -= 1
        }
        val location = SosLocationProvider.lastKnown(context)
        result = SosSender.send(context, store.userName, contacts, location)
    }

    fun openSmsApp() {
        val message = SosSender.buildMessage(
            store.userName,
            SosLocationProvider.lastKnown(context)
        )
        runCatching { context.startActivity(SosSender.smsAppIntent(contacts, message)) }
    }

    val finished = result

    when {
        contacts.isEmpty() -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Add an emergency contact first") },
            text = { Text("SOS needs at least one phone number to alert. It takes less than a minute.") },
            confirmButton = {
                Button(onClick = onOpenContacts) { Text("Add contacts") }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        )

        permissionDenied && !smsGranted -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("SMS permission needed") },
            text = {
                Text(
                    "Without permission the app cannot send the SOS itself. " +
                        "You can still send it from your messaging app."
                )
            },
            confirmButton = {
                Button(onClick = {
                    openSmsApp()
                    onDismiss()
                }) { Text("Open SMS app") }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        )

        finished != null -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(if (finished.sent > 0) "SOS sent" else "SOS could not be sent") },
            text = {
                Text(
                    if (finished.sent > 0) {
                        "Sent to ${finished.sent} of ${contacts.size} contact(s). " +
                            "Check your messages app to confirm delivery."
                    } else {
                        "The phone refused to send the message. Use your messaging app instead."
                    }
                )
            },
            confirmButton = {
                Button(onClick = onDismiss) { Text("Done") }
            },
            dismissButton = {
                if (finished.failed > 0) {
                    TextButton(onClick = { openSmsApp() }) { Text("Open SMS app") }
                }
            }
        )

        else -> AlertDialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(dismissOnClickOutside = false),
            title = { Text("Sending SOS in $secondsLeft...") },
            text = {
                Text(
                    "Your location and a map link will be sent to " +
                        "${contacts.size} contact(s). Tap Cancel to stop."
                )
            },
            confirmButton = {},
            dismissButton = {
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 52.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SosRed,
                        contentColor = Color.White
                    )
                ) { Text("CANCEL", fontWeight = FontWeight.Bold) }
            }
        )
    }
}

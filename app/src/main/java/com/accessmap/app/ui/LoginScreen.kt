package com.accessmap.app.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.accessmap.app.sos.EmergencyContactStore

/**
 * Local-only account store (no cloud backend or API keys required).
 * Also syncs the signed-in user's name into EmergencyContactStore for SOS SMS alerts.
 */
class LocalAuthStore(private val context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("accessmap_auth", Context.MODE_PRIVATE)

    var isLoggedIn: Boolean
        get() = prefs.getBoolean(KEY_LOGGED_IN, false)
        private set(value) = prefs.edit().putBoolean(KEY_LOGGED_IN, value).apply()

    val savedName: String
        get() = prefs.getString(KEY_NAME, "") ?: ""

    val savedAccount: String
        get() = prefs.getString(KEY_ACCOUNT, "") ?: ""

    fun hasRegisteredAccount(): Boolean = savedAccount.isNotBlank()

    fun signUp(name: String, accountId: String, password: String): String? {
        val cleanName = name.trim()
        val cleanId = accountId.trim()
        if (cleanName.isBlank()) return "Please enter your full name."
        if (cleanId.length < 3) return "Enter a valid LPU ID or email."
        if (password.length < 4) return "Password must be at least 4 characters."

        prefs.edit()
            .putString(KEY_NAME, cleanName)
            .putString(KEY_ACCOUNT, cleanId)
            .putString(KEY_PASSWORD, password)
            .putBoolean(KEY_LOGGED_IN, true)
            .apply()

        EmergencyContactStore(context).userName = cleanName
        return null
    }

    fun login(accountId: String, password: String): String? {
        val cleanId = accountId.trim()
        if (!hasRegisteredAccount()) return "No account found on this device. Please Sign Up first."
        val storedId = savedAccount
        val storedPass = prefs.getString(KEY_PASSWORD, "") ?: ""
        if (!cleanId.equals(storedId, ignoreCase = true) || password != storedPass) {
            return "Incorrect LPU ID / email or password."
        }
        isLoggedIn = true
        if (savedName.isNotBlank()) {
            EmergencyContactStore(context).userName = savedName
        }
        return null
    }

    fun continueAsGuest() {
        isLoggedIn = true
    }

    fun logout() {
        isLoggedIn = false
    }

    private companion object {
        const val KEY_LOGGED_IN = "logged_in"
        const val KEY_NAME = "name"
        const val KEY_ACCOUNT = "account_id"
        const val KEY_PASSWORD = "password"
    }
}

@Composable
fun LoginScreen(navController: NavHostController) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val auth = remember { LocalAuthStore(context) }

    var isSignUp by remember { mutableStateOf(!auth.hasRegisteredAccount()) }
    var name by remember { mutableStateOf("") }
    var accountId by remember { mutableStateOf(auth.savedAccount) }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
    ) {
        // Header banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF0D47A1), Color(0xFF1565C0), Color(0xFF1E88E5))
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "♿ AccessMap LPU",
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Sign in or create your local profile for personalized SOS & campus navigation",
                    color = Color(0xFFBBDEFB),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Login / Sign Up toggle row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterChip(
                    selected = !isSignUp,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        isSignUp = false
                        errorMsg = null
                    },
                    label = { Text("Log In", fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                )
                FilterChip(
                    selected = isSignUp,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        isSignUp = true
                        errorMsg = null
                    },
                    label = { Text("Sign Up", fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                )
            }

            if (isSignUp) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name (used in SOS alerts)") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = accountId,
                onValueChange = { accountId = it },
                label = { Text("LPU Reg. No. or Email") },
                leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (showPassword) "Hide password" else "Show password"
                        )
                    }
                },
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            errorMsg?.let { msg ->
                Text(
                    text = msg,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    val err = if (isSignUp) {
                        auth.signUp(name, accountId, password)
                    } else {
                        auth.login(accountId, password)
                    }
                    if (err != null) {
                        errorMsg = err
                    } else {
                        navController.navigate("welcome") {
                            popUpTo("login") { inclusive = true }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .semantics { contentDescription = if (isSignUp) "Create account" else "Log in" },
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = if (isSignUp) "Create Account & Continue" else "Log In",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    auth.continueAsGuest()
                    navController.navigate("welcome") {
                        popUpTo("login") { inclusive = true }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Continue as Guest", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

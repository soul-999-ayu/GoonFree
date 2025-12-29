package com.devayu.goonfree.ui

import android.widget.Toast
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

@Composable
fun LockScreen(
    storedPin: String,
    isBiometricEnabled: Boolean,
    onUnlock: () -> Unit
) {
    var pinInput by remember { mutableStateOf("") }
    val context = LocalContext.current

    // Auto-trigger Biometric if enabled
    LaunchedEffect(Unit) {
        if (isBiometricEnabled) {
            val activity = context as? FragmentActivity ?: return@LaunchedEffect
            val executor = ContextCompat.getMainExecutor(context)
            val prompt = BiometricPrompt(activity, executor, object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onUnlock()
                }
            })
            prompt.authenticate(BiometricPrompt.PromptInfo.Builder()
                .setTitle("GoonFree Security")
                .setSubtitle("Verify identity to access protocols")
                .setNegativeButtonText("Use PIN")
                .build())
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(Color(0xFF0F172A)),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Default.Lock, null, tint = Color(0xFF00E5FF), modifier = Modifier.size(64.dp))
        Spacer(modifier = Modifier.height(32.dp))

        Text("ENTER PASSCODE", color = Color.White, style = MaterialTheme.typography.titleMedium)

        OutlinedTextField(
            value = pinInput,
            onValueChange = {
                if (it.length <= 4) pinInput = it
                if (it == storedPin) onUnlock()
            },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = TextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = Color(0xFF00E5FF)
            ),
            modifier = Modifier.width(200.dp)
        )
    }
}
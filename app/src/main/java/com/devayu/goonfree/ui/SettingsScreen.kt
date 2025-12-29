package com.devayu.goonfree.ui

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.devayu.goonfree.MainActivity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    selectedImageUri: Uri?, // Received from MainActivity result handler
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val currentHour by viewModel.notificationHour.collectAsState()
    var sliderPosition by remember(currentHour) { mutableStateOf(currentHour.toFloat()) }

    var showPinDialog by remember { mutableStateOf(false) }
    val hasPin = viewModel.getPin() != null
    var bioEnabled by remember { mutableStateOf(viewModel.isBiometricEnabled()) }

    var showShortcutDialog by remember { mutableStateOf(false) }
    var shortcutName by remember { mutableStateOf("Calculator") }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back", tint = Color.White) }
            Text("Control Center", style = MaterialTheme.typography.headlineMedium, color = Color.White)
        }
        Spacer(modifier = Modifier.height(24.dp))

        // 1. Notification Time
        Text("Notification Time", color = Color(0xFF00E5FF))
        Slider(
            value = sliderPosition,
            onValueChange = { sliderPosition = it },
            onValueChangeFinished = { viewModel.setNotificationHour(sliderPosition.toInt()) },
            valueRange = 18f..24f, steps = 5
        )
        Text("Selected: ${sliderPosition.toInt()}:00", color = Color.White)
        Spacer(modifier = Modifier.height(24.dp))

        // 2. Security
        Text("Security", color = Color(0xFF00E5FF), style = MaterialTheme.typography.titleMedium)
        GlassCard(modifier = Modifier.fillMaxWidth(), onClick = { showPinDialog = true }) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(if (hasPin) "Change PIN" else "Set PIN", color = Color.White)
                Icon(Icons.Default.Lock, null, tint = Color.Gray)
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = bioEnabled, onCheckedChange = { bioEnabled = it; viewModel.toggleBiometric(it) })
            Text("Use Biometrics", color = Color.White)
        }
        Spacer(modifier = Modifier.height(24.dp))

        Text("Stealth Mode", color = Color.Red, style = MaterialTheme.typography.titleMedium)
        Text("Change the actual app icon and name.", color = Color.Gray, style = MaterialTheme.typography.bodySmall)

        Spacer(modifier = Modifier.height(8.dp))

        val iconOptions = listOf(
            "Default" to "LauncherDefault",
            "Calc" to "LauncherCalc",
            "Notes" to "LauncherNotes",
            "Clock" to "LauncherClock",
            "Calendar" to "LauncherCalendar",
            "Messages" to "LauncherMessages"
        )

        // Grid of buttons
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            iconOptions.chunked(3).forEach { row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { (label, alias) ->
                        Button(
                            onClick = { viewModel.changeAppIcon(alias) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray)
                        ) {
                            Text(label, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))
        AppFooter()
    }

    if (showPinDialog) {
        var newPin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("Set 4-Digit PIN") },
            text = { OutlinedTextField(value = newPin, onValueChange = { if(it.length <= 4) newPin = it }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)) },
            confirmButton = { Button(onClick = { if(newPin.length==4) { viewModel.setPin(newPin); showPinDialog = false } }) { Text("Save") } }
        )
    }

    if (showShortcutDialog) {
        AlertDialog(
            onDismissRequest = { showShortcutDialog = false },
            title = { Text("Disguise Shortcut") },
            text = {
                Column {
                    OutlinedTextField(value = shortcutName, onValueChange = { shortcutName = it }, label = { Text("App Name") })
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = {
                        // Directly trigger the MainActivity function to avoid crash
                        (context as? MainActivity)?.pickImage()
                    }) {
                        Text(if (selectedImageUri == null) "Select Icon from Gallery" else "Icon Selected ✅")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
                        try {
                            val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
                            if (intent != null && selectedImageUri != null) {
                                intent.action = Intent.ACTION_MAIN

                                val inputStream = context.contentResolver.openInputStream(selectedImageUri)
                                val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                                BitmapFactory.decodeStream(inputStream, null, options)
                                inputStream?.close()

                                var sampleSize = 1
                                while (options.outWidth / sampleSize > 128) { sampleSize *= 2 }

                                val finalOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                                val realStream = context.contentResolver.openInputStream(selectedImageUri)
                                val bitmap = BitmapFactory.decodeStream(realStream, null, finalOptions)
                                realStream?.close()

                                if (bitmap != null) {
                                    val shortcutInfo = ShortcutInfoCompat.Builder(context, "disguise_${System.currentTimeMillis()}")
                                        .setShortLabel(shortcutName)
                                        .setIcon(IconCompat.createWithBitmap(bitmap))
                                        .setIntent(intent)
                                        .build()
                                    ShortcutManagerCompat.requestPinShortcut(context, shortcutInfo, null)
                                }
                            }
                        } catch (e: Exception) {
                            android.widget.Toast.makeText(context, "Error: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
                        }
                    }
                    showShortcutDialog = false
                }) { Text("Create") }
            }
        )
    }
}
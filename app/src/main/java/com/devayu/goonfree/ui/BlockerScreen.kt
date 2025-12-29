package com.devayu.goonfree.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap

@Composable
fun BlockerScreen(viewModel: MainViewModel) {
    var selectedTab by remember { mutableStateOf(0) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
            TabButton("Apps", selectedTab == 0, Modifier.weight(1f)) { selectedTab = 0 }
            Spacer(modifier = Modifier.width(8.dp))
            TabButton("Websites", selectedTab == 1, Modifier.weight(1f)) { selectedTab = 1 }
        }

        if (selectedTab == 0) {
            AppBlockerList(viewModel)
        } else {
            WebsiteBlockerList(viewModel)
        }
    }
}

@Composable
fun AppBlockerList(viewModel: MainViewModel) {
    val apps by viewModel.installedApps.collectAsState()
    var showCustomDialog by remember { mutableStateOf<String?>(null) } // Holds pkg name

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items(apps) { app ->
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (app.icon != null) {
                            Image(bitmap = app.icon.toBitmap().asImageBitmap(), contentDescription = null, modifier = Modifier.size(40.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.name, color = Color.White, style = MaterialTheme.typography.titleMedium)
                            if (app.isException) {
                                Text("∞ Unlimited", color = Color.Green, style = MaterialTheme.typography.bodySmall)
                            } else {
                                Text("Limit: ${app.limitMinutes} min/day", color = Color(0xFF00E5FF), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Checkbox(
                            checked = app.isException,
                            onCheckedChange = { isChecked ->
                                viewModel.updateAppLimit(app.packageName, app.limitMinutes, isChecked)
                            },
                            colors = CheckboxDefaults.colors(checkedColor = Color.Green)
                        )
                    }

                    if (!app.isException) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // --- FIXED SLIDER LOGIC ---
                            Slider(
                                value = app.limitMinutes.toFloat(),
                                onValueChange = {
                                    // Update locally/instantly as user drags
                                    viewModel.updateAppLimit(app.packageName, it.toInt(), false)
                                },
                                valueRange = 0f..240f,
                                modifier = Modifier.weight(1f),
                                colors = SliderDefaults.colors(thumbColor = Color(0xFF00E5FF), activeTrackColor = Color(0xFF00E5FF))
                            )
                            // CUSTOM TIME BUTTON
                            IconButton(onClick = { showCustomDialog = app.packageName }) {
                                Icon(Icons.Default.Edit, "Custom Time", tint = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }

    // CUSTOM TIME DIALOG
    if (showCustomDialog != null) {
        var inputTime by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCustomDialog = null },
            containerColor = Color(0xFF1E293B),
            title = { Text("Set Custom Limit (Minutes)", color = Color.White) },
            text = {
                OutlinedTextField(
                    value = inputTime,
                    onValueChange = { if (it.all { c -> c.isDigit() }) inputTime = it },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text("Minutes") },
                    colors = TextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    )
                )
            },
            confirmButton = {
                Button(onClick = {
                    val mins = inputTime.toIntOrNull()
                    if (mins != null) {
                        viewModel.updateAppLimit(showCustomDialog!!, mins, false)
                    }
                    showCustomDialog = null
                }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF))) { Text("Set", color = Color.Black) }
            }
        )
    }
}

@Composable
fun WebsiteBlockerList(viewModel: MainViewModel) {
    val blockedWords by viewModel.blockedKeywords.collectAsState()
    var newWord by remember { mutableStateOf("") }

    Column {
        Text("Blocked Keywords", color = Color.Red, style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = newWord, onValueChange = { newWord = it },
                label = { Text("Add Keyword") },
                modifier = Modifier.weight(1f),
                colors = TextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent
                )
            )
            Button(onClick = { if (newWord.isNotEmpty()) { viewModel.addBlockedKeyword(newWord); newWord = "" } },
                colors = ButtonDefaults.buttonColors(containerColor = Color.Red)) {
                Text("Block")
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        LazyColumn {
            items(blockedWords.toList()) { word ->
                Row(modifier = Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("🚫 $word", color = Color.White)
                    IconButton(onClick = { viewModel.removeBlockedKeyword(word) }) {
                        Icon(Icons.Default.Delete, "Remove", tint = Color.Gray)
                    }
                }
            }
        }
    }
}

@Composable
fun TabButton(text: String, isSelected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier,
        colors = ButtonDefaults.buttonColors(containerColor = if (isSelected) Color(0xFF00E5FF) else Color.DarkGray)
    ) {
        Text(text, color = if (isSelected) Color.Black else Color.White)
    }
}
package com.devayu.goonfree.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.devayu.goonfree.data.Resolution

@Composable
fun HomeScreen(viewModel: MainViewModel, onNavigateSettings: () -> Unit) {
    val resolutions by viewModel.resolutions.collectAsState()
    // 1. COLLECT THE DYNAMIC QUOTE
    val dailyQuote by viewModel.dailyQuote.collectAsState()
    var showDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("GOONFREE", color = Color.White, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.headlineSmall)
                Spacer(modifier = Modifier.size(24.dp))
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showDialog = true },
                containerColor = Color(0xFF00E5FF)
            ) { Icon(Icons.Default.Add, "Add") }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.weight(1f)
            ) {
                item {
                    GlassCard(Modifier.fillMaxWidth()) {
                        Column {
                            Text("DAILY INSIGHT", color = Color(0xFF00E5FF), style = MaterialTheme.typography.labelSmall)
                            Spacer(Modifier.height(8.dp))

                            // 2. THE FIX: Use the variable 'dailyQuote'
                            Text(
                                text = dailyQuote,
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
                items(resolutions) { res ->
                    ResolutionItem(
                        res = res,
                        onCheckIn = { viewModel.checkIn(res, true) },
                        onDelete = { viewModel.deleteResolution(res) }
                    )
                }
            }
        }
    }

    if (showDialog) {
        AddResolutionDialog(
            onDismiss = { showDialog = false },
            onConfirm = { t, q -> viewModel.addResolution(t, q); showDialog = false }
        )
    }
}

@Composable
fun ResolutionItem(res: Resolution, onCheckIn: () -> Unit, onDelete: () -> Unit) {
    GlassCard(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(res.title, color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
                Text("🔥 Streak: ${res.streak} Days", color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold)
            }

            // 3. THE FIX: Added Check-In Button
            IconButton(onClick = onCheckIn) {
                Icon(Icons.Default.Check, "Check In", tint = Color.Green)
            }

            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, "Delete", tint = Color.Red.copy(0.7f))
            }
        }
    }
}

@Composable
fun AddResolutionDialog(onDismiss: () -> Unit, onConfirm: (String, String) -> Unit) {
    var title by remember { mutableStateOf("") }
    var question by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1E293B),
        title = { Text("New Protocol", color = Color.White) },
        text = { Column {
            OutlinedTextField(
                value = title, onValueChange = { title = it },
                label = { Text("Goal (e.g. No Smoking)") },
                colors = TextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent
                )
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = question, onValueChange = { question = it },
                label = { Text("Question (e.g. Did you smoke?)") },
                colors = TextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent
                )
            )
        }},
        confirmButton = {
            Button(
                onClick = { if(title.isNotEmpty()) onConfirm(title, question) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF))
            ) { Text("INITIATE", color = Color.Black) }
        }
    )
}
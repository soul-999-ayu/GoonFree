package com.devayu.goonfree

import android.app.Activity
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.devayu.goonfree.ui.*

class MainActivity : FragmentActivity() {
    private val viewModel: MainViewModel by viewModels()
    private val _selectedImageUri = mutableStateOf<Uri?>(null)
    val selectedImageUri: State<Uri?> = _selectedImageUri

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                var hasPermissions by remember { mutableStateOf(checkPermissions()) }
                val isLocked by viewModel.isLocked.collectAsState()
                val storedPin = viewModel.getPin()
                val currentImageUri by selectedImageUri

                if (!hasPermissions) {
                    PermissionScreen { hasPermissions = checkPermissions() }
                } else if (storedPin != null && isLocked) {
                    LockScreen(
                        storedPin = storedPin,
                        isBiometricEnabled = viewModel.isBiometricEnabled(),
                        onUnlock = { viewModel.unlockApp() }
                    )
                } else {
                    MainScreen(viewModel, currentImageUri)
                }
            }
        }
    }

    // Forces the Daily Insight to refresh whenever the app comes to foreground
    override fun onResume() {
        super.onResume()
        viewModel.refreshInsight()
    }

    fun pickImage() {
        val intent = Intent(Intent.ACTION_GET_CONTENT).apply { type = "image/*" }
        startActivityForResult(intent, 1001)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 1001 && resultCode == Activity.RESULT_OK) {
            _selectedImageUri.value = data?.data
        }
    }

    private fun checkPermissions(): Boolean {
        val appOps = getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), packageName)
        return mode == AppOpsManager.MODE_ALLOWED
    }
}

@Composable
fun MainScreen(viewModel: MainViewModel, selectedUri: Uri?) {
    var currentScreen by remember { mutableStateOf(0) }

    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF0F172A)) {
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Home, "Goals") },
                    label = { Text("Goals") },
                    selected = currentScreen == 0,
                    onClick = { currentScreen = 0 },
                    colors = NavigationBarItemDefaults.colors(indicatorColor = Color(0xFF00E5FF))
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Lock, "Blocker") },
                    label = { Text("Blocker") },
                    selected = currentScreen == 1,
                    onClick = { currentScreen = 1 },
                    colors = NavigationBarItemDefaults.colors(indicatorColor = Color(0xFF00E5FF))
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Settings, "Settings") },
                    label = { Text("Settings") },
                    selected = currentScreen == 2,
                    onClick = { currentScreen = 2 },
                    colors = NavigationBarItemDefaults.colors(indicatorColor = Color(0xFF00E5FF))
                )
            }
        }
    ) { padding ->
        Box(modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .background(Brush.verticalGradient(listOf(Color(0xFF0F172A), Color(0xFF1E1B4B))))
        ) {
            when (currentScreen) {
                0 -> HomeScreen(viewModel) { currentScreen = 2 }
                1 -> BlockerScreen(viewModel)
                2 -> SettingsScreen(viewModel, selectedUri) { currentScreen = 0 }
            }
        }
    }
}

@Composable
fun PermissionScreen(onCheckAgain: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val pm = context.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
    val isIgnoringBattery = pm.isIgnoringBatteryOptimizations(context.packageName)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0F172A), Color(0xFF1E1B4B))))
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("REQUIRED ACCESS", style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))

            // Usage Access
            GlassCard(modifier = Modifier.fillMaxWidth(), onClick = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Settings, null, tint = Color(0xFF00E5FF))
                    Spacer(modifier = Modifier.width(16.dp))
                    Text("1. Usage Access", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }

            // Accessibility
            GlassCard(modifier = Modifier.fillMaxWidth(), onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Lock, null, tint = Color(0xFF00E5FF))
                    Spacer(modifier = Modifier.width(16.dp))
                    Text("2. Accessibility Service", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }

            // Device Admin
            GlassCard(modifier = Modifier.fillMaxWidth(), onClick = {
                val intent = Intent(android.app.admin.DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                intent.putExtra(android.app.admin.DevicePolicyManager.EXTRA_DEVICE_ADMIN, android.content.ComponentName(context, "com.devayu.goonfree.services.MyDeviceAdminReceiver"))
                context.startActivity(intent)
            }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Security, null, tint = Color(0xFF00E5FF))
                    Spacer(modifier = Modifier.width(16.dp))
                    Text("3. Device Admin", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }

            // Battery Optimization
            GlassCard(modifier = Modifier.fillMaxWidth(), onClick = {
                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                intent.data = Uri.parse("package:${context.packageName}")
                context.startActivity(intent)
            }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.BatteryAlert, null, tint = if(isIgnoringBattery) Color.Green else Color(0xFF00E5FF))
                    Spacer(modifier = Modifier.width(16.dp))
                    Text("4. No Battery Restrictions", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }

            Button(
                onClick = onCheckAgain,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("I HAVE GRANTED ALL", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        }
    }
}
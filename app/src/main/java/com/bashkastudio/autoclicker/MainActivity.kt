package com.bashkastudio.autoclicker

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {

    private var isOverlayGranted by mutableStateOf(false)
    private var isAccessibilityGranted by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        checkPermissions()
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF0F1219)) {
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(top = 24.dp)
                        ) {
                            Text("BASHKA STUDIO", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFD700), letterSpacing = 2.sp)
                            Text("AUTO CLICKER PRO", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF00F0FF), letterSpacing = 1.sp)
                            Text("Multi-Target Neon Edition", fontSize = 13.sp, color = Color(0xFF8B949E), modifier = Modifier.padding(top = 4.dp))
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
                            PermissionCard(
                                title = "Overlay Permission",
                                description = "Draws the vertical toolbar and neon glowing tap markers over other apps.",
                                isGranted = isOverlayGranted,
                                onGrantClick = {
                                    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                                },
                                onRefreshClick = { checkPermissions() }
                            )
                            PermissionCard(
                                title = "Accessibility Service",
                                description = "Dispatches real system taps across apps without root access.",
                                isGranted = isAccessibilityGranted,
                                onGrantClick = { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                                onRefreshClick = { checkPermissions() }
                            )
                        }
                        InstructionsAndSettings()
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val allGranted = isOverlayGranted && isAccessibilityGranted
                            Button(
                                onClick = {
                                    if (allGranted) {
                                        startForegroundService(Intent(this@MainActivity, OverlayService::class.java).apply { action = OverlayService.ACTION_START })
                                    }
                                },
                                enabled = allGranted,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (allGranted) Color(0xFF00F0FF) else Color(0x3300F0FF),
                                    disabledContainerColor = Color(0x1F00F0FF)
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(56.dp)
                                    .shadow(if (allGranted) 12.dp else 0.dp, ambientColor = Color(0xFF00F0FF), spotColor = Color(0xFF00F0FF))
                            ) {
                                Text(
                                    text = if (allGranted) "LAUNCH FLOATING PANEL" else "GRANT PERMISSIONS TO LAUNCH",
                                    fontSize = 15.sp, fontWeight = FontWeight.Bold,
                                    color = if (allGranted) Color(0xFF0B0E14) else Color(0x66FFFFFF)
                                )
                            }
                            Button(
                                onClick = {
                                    startService(Intent(this@MainActivity, OverlayService::class.java).apply { action = OverlayService.ACTION_STOP })
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF21262D)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("STOP SERVICE", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color(0xFFFF453A))
                            }
                            Button(
                                onClick = {
                                    startActivity(Intent(this@MainActivity, SimulatorActivity::class.java))
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF161B22)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("🎁 MOCK LIVE SIMULATOR", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFD700))
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        checkPermissions()
    }

    private fun checkPermissions() {
        isOverlayGranted = Settings.canDrawOverlays(this)
        val am = getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        val enabledServices = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_GENERIC)
        isAccessibilityGranted = enabledServices.any { it.resolveInfo.serviceInfo.packageName == packageName }
    }
}

@Composable
private fun PermissionCard(
    title: String,
    description: String,
    isGranted: Boolean,
    onGrantClick: () -> Unit,
    onRefreshClick: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxWidth()
            .background(Color(0xFF161B22), RoundedCornerShape(14.dp))
            .border(1.dp, if (isGranted) Color(0xFF00FF88) else Color(0xFFFFD700).copy(alpha = 0.3f), RoundedCornerShape(14.dp))
            .padding(16.dp)
    ) {
        Column {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Box(modifier = Modifier.background(if (isGranted) Color(0x2200FF88) else Color(0x22FFD700), RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 4.dp)) {
                    Text(if (isGranted) "CONNECTED" else "REQUIRED", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (isGranted) Color(0xFF00FF88) else Color(0xFFFFD700))
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(description, fontSize = 12.sp, color = Color(0xFF8B949E))
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onGrantClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isGranted) Color(0xFF21262D) else Color(0xFFFFD700),
                        contentColor = if (isGranted) Color(0xFF00FF88) else Color(0xFF0B0E14)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (isGranted) "Permission Granted" else "Configure Settings", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(onClick = onRefreshClick, shape = RoundedCornerShape(10.dp)) {
                    Text("↻", color = Color(0xFF00F0FF), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}


@Composable
private fun InstructionsAndSettings() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = context.getSharedPreferences(OverlayService.PREFS, Context.MODE_PRIVATE)
    var targetSize by mutableStateOf(prefs.getInt("targetSizeDp", 72).toFloat())
    var barScale by mutableStateOf(prefs.getFloat("barScale", 1.0f))
    Column(modifier = Modifier.fillMaxWidth()) {
        Text("Common settings", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF00F0FF))
        Text("Target size: ${targetSize.toInt()}", fontSize = 13.sp, color = Color(0xFF8B949E))
        Slider(
            value = targetSize,
            onValueChange = {
                targetSize = it
                prefs.edit().putInt("targetSizeDp", it.toInt()).apply()
            },
            valueRange = 40f..120f
        )
        Text("Control bar size", fontSize = 13.sp, color = Color(0xFF8B949E))
        Slider(
            value = barScale,
            onValueChange = {
                barScale = it
                prefs.edit().putFloat("barScale", it).apply()
            },
            valueRange = 0.6f..1.6f
        )
        Text("Instructions", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF00F0FF))
        Text(
            "▶ Play clicking   + Add tap target   ↷ Add swipe target\n" +
                "− Remove last target   ⚙ Settings (interval, stop after, anti-detection, configurations)\n" +
                "✥ Drag to move panel. Drag a target to position it; tap a target to set its delay.",
            fontSize = 13.sp, color = Color(0xFF8B949E)
        )
    }
}

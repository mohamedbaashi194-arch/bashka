package com.bashkastudio.autoclicker

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bashkastudio.autoclicker.model.ExecutionState
import com.bashkastudio.autoclicker.model.OverlayController
import com.bashkastudio.autoclicker.service.BashkaAccessibilityService
import com.bashkastudio.autoclicker.service.FloatingOverlayService
import com.bashkastudio.autoclicker.ui.theme.BashkaBlack
import com.bashkastudio.autoclicker.ui.theme.BashkaDanger
import com.bashkastudio.autoclicker.ui.theme.BashkaGold
import com.bashkastudio.autoclicker.ui.theme.BashkaGoldBright
import com.bashkastudio.autoclicker.ui.theme.BashkaSurface
import com.bashkastudio.autoclicker.ui.theme.BashkaTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BashkaTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = BashkaBlack) {
                    BashkaDashboard(
                        hasOverlayPermission = { Settings.canDrawOverlays(this) },
                        onRequestOverlay = {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:$packageName")
                            )
                            startActivity(intent)
                        },
                        onRequestAccessibility = {
                            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                        },
                        onStartOverlay = {
                            val intent = Intent(this, FloatingOverlayService::class.java)
                            startForegroundService(intent)
                        },
                        onStopAll = {
                            val stopIntent = Intent(this, FloatingOverlayService::class.java).apply {
                                action = FloatingOverlayService.ACTION_STOP
                            }
                            startService(stopIntent)
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        OverlayController.setAccessibilityConnected(BashkaAccessibilityService.instance != null)
    }
}

@Composable
private fun BashkaDashboard(
    hasOverlayPermission: () -> Boolean,
    onRequestOverlay: () -> Unit,
    onRequestAccessibility: () -> Unit,
    onStartOverlay: () -> Unit,
    onStopAll: () -> Unit
) {
    val config by OverlayController.config.collectAsState()
    val points by OverlayController.points.collectAsState()
    val state by OverlayController.executionState.collectAsState()
    val taps by OverlayController.completedTaps.collectAsState()
    val overlayActive by OverlayController.overlayActive.collectAsState()
    val a11yReady by OverlayController.accessibilityConnected.collectAsState()

    val overlayGranted = hasOverlayPermission()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "BASHKA STUDIO AUTO CLICKER",
            style = MaterialTheme.typography.headlineSmall,
            color = BashkaGoldBright,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Authorized cross-app UI testing via Android AccessibilityService.",
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFB5B5C0)
        )

        BashkaCard(title = "Transparent Permissions") {
            Text(
                text = "• Overlay Permission: ${if (overlayGranted) "GRANTED" else "REQUIRED"} — Draws the movable black-and-gold toolbar and numbered tap markers above other apps.",
                color = Color.White
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "• Accessibility Service: ${if (a11yReady) "CONNECTED" else "REQUIRED"} — Dispatches real system tap gestures across apps. Not for fake likes, gifts, votes, views, or battle scores.",
                color = Color.White
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onRequestOverlay,
                    border = BorderStroke(1.dp, BashkaGold),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Overlay Settings", color = BashkaGoldBright)
                }
                OutlinedButton(
                    onClick = onRequestAccessibility,
                    border = BorderStroke(1.dp, BashkaGold),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Accessibility", color = BashkaGoldBright)
                }
            }
        }

        BashkaCard(title = "Tap Sequence & Timing") {
            Text("Interval: ${config.globalIntervalMs} ms", color = BashkaGoldBright)
            Slider(
                value = config.globalIntervalMs.toFloat(),
                onValueChange = { v ->
                    OverlayController.updateConfig { it.copy(globalIntervalMs = v.toLong().coerceIn(50L, 5000L)) }
                },
                valueRange = 50f..5000f
            )

            Text(
                text = "Repeat Cycles: ${if (config.repeatCount == 0) "Until STOP/Duration" else config.repeatCount.toString()}",
                color = BashkaGoldBright
            )
            Slider(
                value = config.repeatCount.toFloat(),
                onValueChange = { v ->
                    OverlayController.updateConfig { it.copy(repeatCount = v.toInt()) }
                },
                valueRange = 0f..500f
            )

            Text(
                text = "Session Duration: ${if (config.sessionDurationSec == 0L) "Unlimited" else "${config.sessionDurationSec}s"}",
                color = BashkaGoldBright
            )
            Slider(
                value = config.sessionDurationSec.toFloat(),
                onValueChange = { v ->
                    OverlayController.updateConfig { it.copy(sessionDurationSec = v.toLong()) }
                },
                valueRange = 0f..600f
            )
        }

        BashkaCard(title = "Live Session") {
            Text("State: $state  |  Points: ${points.size}  |  Dispatched Taps: $taps", color = Color.White)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onStartOverlay,
                    enabled = overlayGranted && !overlayActive,
                    colors = ButtonDefaults.buttonColors(containerColor = BashkaGold, contentColor = BashkaBlack),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Launch Floating Panel", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onStopAll,
                    colors = ButtonDefaults.buttonColors(containerColor = BashkaDanger, contentColor = Color.White),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("EMERGENCY STOP", fontWeight = FontWeight.Bold)
                }
            }
            if (overlayActive && a11yReady) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            val next = if (state == ExecutionState.RUNNING) ExecutionState.PAUSED else ExecutionState.RUNNING
                            OverlayController.setExecutionState(next)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BashkaGoldBright, contentColor = BashkaBlack),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (state == ExecutionState.RUNNING) "Pause" else "Start / Resume")
                    }
                }
            }
        }
    }
}

@Composable
private fun BashkaCard(title: String, content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = BashkaSurface),
        border = BorderStroke(1.dp, BashkaGold.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, color = BashkaGold, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

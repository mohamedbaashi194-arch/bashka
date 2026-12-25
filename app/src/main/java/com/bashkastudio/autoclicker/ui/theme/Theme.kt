package com.bashkastudio.autoclicker.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BashkaBlack = Color(0xFF0B0B10)
val BashkaSurface = Color(0xFF17171F)
val BashkaGold = Color(0xFFC9A227)
val BashkaGoldBright = Color(0xFFFFD54F)
val BashkaDanger = Color(0xFFD32F2F)

private val BashkaColorScheme = darkColorScheme(
    primary = BashkaGold,
    onPrimary = BashkaBlack,
    secondary = BashkaGoldBright,
    background = BashkaBlack,
    onBackground = Color.White,
    surface = BashkaSurface,
    onSurface = Color.White,
    error = BashkaDanger
)

@Composable
fun BashkaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BashkaColorScheme,
        content = content
    )
}

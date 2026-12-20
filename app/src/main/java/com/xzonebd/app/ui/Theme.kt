package com.xzonebd.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Light = lightColorScheme(
    primary = Color(0xFF5B3FD9), secondary = Color(0xFFE1306C),
    background = Color(0xFFF7F6FB), surface = Color.White,
    surfaceVariant = Color(0xFFECE9F8)
)
private val Dark = darkColorScheme(
    primary = Color(0xFFB7A6FF), secondary = Color(0xFFFF7AA8),
    background = Color(0xFF121118), surface = Color(0xFF1C1A24),
    surfaceVariant = Color(0xFF2A2735)
)

@Composable
fun XZoneTheme(mode: Int, content: @Composable () -> Unit) {
    val dark = when (mode) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }
    MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)
}

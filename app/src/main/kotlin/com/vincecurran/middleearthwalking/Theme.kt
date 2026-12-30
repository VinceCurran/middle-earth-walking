package com.vincecurran.middleearthwalking

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Light = lightColorScheme(
    primary = Color(0xFF2F4F3A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCFE3D2),
    onPrimaryContainer = Color(0xFF10261A),
    secondary = Color(0xFF6B5B2A),
    secondaryContainer = Color(0xFFE3D7B5),
    onSecondaryContainer = Color(0xFF2B2412),
    background = Color(0xFFFAF6EC),
    onBackground = Color(0xFF23211B),
    surface = Color(0xFFFAF6EC),
    onSurface = Color(0xFF23211B),
    onSurfaceVariant = Color(0xFF5B574B),
    surfaceContainer = Color(0xFFF0EAD9),
    outlineVariant = Color(0xFFCBC5B4),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFA6CFAE),
    onPrimary = Color(0xFF12301D),
    primaryContainer = Color(0xFF2F4F3A),
    onPrimaryContainer = Color(0xFFD5EBD8),
    secondary = Color(0xFFD8C68F),
    secondaryContainer = Color(0xFF5A5034),
    onSecondaryContainer = Color(0xFFF3E8C8),
    background = Color(0xFF171813),
    onBackground = Color(0xFFE8E3D6),
    surface = Color(0xFF171813),
    onSurface = Color(0xFFE8E3D6),
    onSurfaceVariant = Color(0xFFBAB5A6),
    surfaceContainer = Color(0xFF22231C),
    outlineVariant = Color(0xFF4A483E),
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}

package com.miniskidster.android.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DashboardColorScheme = darkColorScheme(
    primary = Color(0xFFFF3038),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF42171B),
    onPrimaryContainer = Color(0xFFFFE7E8),
    secondary = Color(0xFF19E64A),
    onSecondary = Color(0xFF002108),
    secondaryContainer = Color(0xFF12351C),
    onSecondaryContainer = Color(0xFF9AFFAE),
    tertiary = Color(0xFFFFC928),
    onTertiary = Color(0xFF241A00),
    background = Color(0xFF0B0D10),
    onBackground = Color(0xFFF4F5F6),
    surface = Color(0xFF171A1E),
    onSurface = Color(0xFFF2F3F4),
    surfaceVariant = Color(0xFF252A30),
    onSurfaceVariant = Color(0xFFCBD0D6),
    outline = Color(0xFF59616A),
    error = Color(0xFFFF5252),
    onError = Color(0xFF2A0000)
)

@Composable
fun MiniSkidsterTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    // The control dashboard uses a fixed dark palette rather than Android
    // wallpaper-based dynamic colors, so its appearance stays consistent.
    MaterialTheme(
        colorScheme = DashboardColorScheme,
        typography = Typography,
        content = content
    )
}

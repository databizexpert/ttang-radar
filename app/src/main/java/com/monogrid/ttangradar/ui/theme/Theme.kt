package com.monogrid.ttangradar.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// 땡처리 미니앱과 동일한 브랜드 팔레트
private val LightColors = lightColorScheme(
    primary = Color(0xFFD9383A),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFF111214),
    onSecondary = Color(0xFFFFFFFF),
    tertiary = Color(0xFF14804A),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF6F7F9),
    onBackground = Color(0xFF111214),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111214),
    surfaceVariant = Color(0xFFF0F2F5),
    onSurfaceVariant = Color(0xFF6B7078),
    outline = Color(0xFFDDE1E6)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFF6B6B),
    onPrimary = Color(0xFF1A0B0B),
    secondary = Color(0xFFF4F5F7),
    onSecondary = Color(0xFF111214),
    tertiary = Color(0xFF3CD082),
    onTertiary = Color(0xFF04150C),
    background = Color(0xFF101114),
    onBackground = Color(0xFFF4F5F7),
    surface = Color(0xFF1B1D22),
    onSurface = Color(0xFFF4F5F7),
    surfaceVariant = Color(0xFF2A2D33),
    onSurfaceVariant = Color(0xFFB6BAC4),
    outline = Color(0xFF3A3F48)
)

@Composable
fun TtangRadarTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content
    )
}

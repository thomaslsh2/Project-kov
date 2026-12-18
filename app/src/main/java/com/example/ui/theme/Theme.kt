package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val AegisLightColorScheme =
  lightColorScheme(
    primary = SkyCerulean,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDDF2FD),
    onPrimaryContainer = TacticalInk,
    secondary = MintTeal,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD5F7F2),
    onSecondaryContainer = TacticalInk,
    tertiary = WarmMarigold,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = TacticalInk,
    error = CoralRose,
    onError = Color.White,
    background = SkyMistBg,
    onBackground = TacticalInk,
    surface = DioramaSurface,
    onSurface = TacticalInk,
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = TacticalMuted,
    outline = Color(0xFFCBD5E1),
  )

@Composable
fun MyApplicationTheme(content: @Composable () -> Unit) {
  MaterialTheme(colorScheme = AegisLightColorScheme, typography = Typography, content = content)
}

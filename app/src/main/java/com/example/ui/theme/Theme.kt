package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val StadiumDarkColorScheme =
  darkColorScheme(
    primary = PitchEmerald,
    onPrimary = Color(0xFF00210D),
    primaryContainer = Color(0xFF003919),
    onPrimaryContainer = Color(0xFF7EFFB2),
    secondary = FloodlightCyan,
    onSecondary = Color(0xFF001E2E),
    secondaryContainer = Color(0xFF0C2D48),
    onSecondaryContainer = Color(0xFFBAE6FD),
    tertiary = BroadcastCrimson,
    onTertiary = Color.White,
    background = StadiumBg,
    onBackground = TextPrimary,
    surface = StadiumSurface,
    onSurface = TextPrimary,
    surfaceVariant = StadiumSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    outline = StadiumBorder,
    error = BroadcastCrimson,
    onError = Color.White,
  )

private val StadiumLightColorScheme =
  lightColorScheme(
    primary = PitchEmeraldDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD1FAE5),
    onPrimaryContainer = Color(0xFF064E3B),
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    tertiary = BroadcastCrimson,
    onTertiary = Color.White,
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceHigh,
    onSurfaceVariant = LightTextSecondary,
    outline = Color(0xFFCBD5E1),
  )

@Composable
fun SportCastTheme(
  darkTheme: Boolean = true,
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) StadiumDarkColorScheme else StadiumLightColorScheme
  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    content = content,
  )
}

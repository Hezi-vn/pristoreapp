package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

private val DarkColorScheme =
  darkColorScheme(
    primary = AppStoreBlueDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF0A397A),
    onPrimaryContainer = Color(0xFFD6E8FF),
    secondary = AppStoreCyan,
    onSecondary = Color.White,
    tertiary = AppStoreIndigo,
    onTertiary = Color.White,
    background = Color(0xFF050A14),
    onBackground = Color(0xFFF3F7FF),
    surface = Color(0xFF101829),
    onSurface = Color(0xFFF3F7FF),
    surfaceVariant = Color(0xFF1C273F),
    onSurfaceVariant = Color(0xFFAAB8D0),
    error = UpdateBadgeRed,
    onError = Color.White,
    outline = Color.White.copy(alpha = 0.20f),
  )

private val LightColorScheme =
  lightColorScheme(
    primary = AppStoreBlueLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEBFF),
    onPrimaryContainer = Color(0xFF002B66),
    secondary = AppStoreCyan,
    onSecondary = Color.White,
    tertiary = AppStoreIndigo,
    onTertiary = Color.White,
    background = Color(0xFFEEF5FF),
    onBackground = Color(0xFF0D172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0D172A),
    surfaceVariant = Color(0xFFE3ECFA),
    onSurfaceVariant = Color(0xFF52637D),
    error = UpdateBadgeRed,
    onError = Color.White,
    outline = Color(0xFF007AFF).copy(alpha = 0.16f),
  )

@Composable
fun PriStoreTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  val glassPalette = if (darkTheme) DarkLiquidGlassPalette else LightLiquidGlassPalette

  CompositionLocalProvider(
    LocalLiquidGlassPalette provides glassPalette,
    LocalContentColor provides colorScheme.onBackground,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = PriStoreTypography,
      content = content,
    )
  }
}

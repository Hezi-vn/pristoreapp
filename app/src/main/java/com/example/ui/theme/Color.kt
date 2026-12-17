package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val AppStoreBlueLight = Color(0xFF007AFF)
val AppStoreBlueDark = Color(0xFF0A84FF)
val AppStoreCyan = Color(0xFF32ADE6)
val AppStoreIndigo = Color(0xFF5E5CE6)
val UpdateBadgeRed = Color(0xFFFF3B30)
val SuccessGreen = Color(0xFF34C759)

@Immutable
data class LiquidGlassPalette(
  val isDark: Boolean,
  val backgroundBase: Color,
  val backgroundSecondary: Color,
  val orbPrimary: Color,
  val orbSecondary: Color,
  val orbTertiary: Color,
  val glassFill: Color,
  val glassFillElevated: Color,
  val glassBorderTop: Color,
  val glassBorderBottom: Color,
  val specularSheen: Color,
  val pillTrack: Color,
  val shadowColor: Color,
  val accentBlue: Color,
)

val LightLiquidGlassPalette =
  LiquidGlassPalette(
    isDark = false,
    backgroundBase = Color(0xFFEEF5FF),
    backgroundSecondary = Color(0xFFF8FBFF),
    orbPrimary = Color(0xFF4CA8FF).copy(alpha = 0.28f),
    orbSecondary = Color(0xFF32ADE6).copy(alpha = 0.22f),
    orbTertiary = Color(0xFF6B7BFF).copy(alpha = 0.16f),
    glassFill = Color.White.copy(alpha = 0.66f),
    glassFillElevated = Color.White.copy(alpha = 0.82f),
    glassBorderTop = Color.White.copy(alpha = 0.95f),
    glassBorderBottom = Color(0xFF007AFF).copy(alpha = 0.18f),
    specularSheen = Color.White.copy(alpha = 0.48f),
    pillTrack = Color(0xFF007AFF).copy(alpha = 0.12f),
    shadowColor = Color(0xFF0A3A8C).copy(alpha = 0.10f),
    accentBlue = AppStoreBlueLight,
  )

val DarkLiquidGlassPalette =
  LiquidGlassPalette(
    isDark = true,
    backgroundBase = Color(0xFF050A14),
    backgroundSecondary = Color(0xFF0B1424),
    orbPrimary = Color(0xFF0A84FF).copy(alpha = 0.28f),
    orbSecondary = Color(0xFF32ADE6).copy(alpha = 0.18f),
    orbTertiary = Color(0xFF5E5CE6).copy(alpha = 0.22f),
    glassFill = Color(0xFF141E33).copy(alpha = 0.70f),
    glassFillElevated = Color(0xFF1A2742).copy(alpha = 0.84f),
    glassBorderTop = Color.White.copy(alpha = 0.26f),
    glassBorderBottom = Color(0xFF0A84FF).copy(alpha = 0.18f),
    specularSheen = Color.White.copy(alpha = 0.10f),
    pillTrack = Color(0xFF0A84FF).copy(alpha = 0.22f),
    shadowColor = Color.Black.copy(alpha = 0.45f),
    accentBlue = AppStoreBlueDark,
  )

val LocalLiquidGlassPalette = staticCompositionLocalOf { LightLiquidGlassPalette }

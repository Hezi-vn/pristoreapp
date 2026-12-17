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
    backgroundBase = Color(0xFFEAF2FF),
    backgroundSecondary = Color(0xFFF6F9FF),
    orbPrimary = Color(0xFF389BFF).copy(alpha = 0.34f),
    orbSecondary = Color(0xFF1FB5F0).copy(alpha = 0.28f),
    orbTertiary = Color(0xFF5D6EFF).copy(alpha = 0.24f),
    glassFill = Color.White.copy(alpha = 0.66f),
    glassFillElevated = Color.White.copy(alpha = 0.82f),
    glassBorderTop = Color.White.copy(alpha = 0.95f),
    glassBorderBottom = Color(0xFF007AFF).copy(alpha = 0.20f),
    specularSheen = Color.White.copy(alpha = 0.50f),
    pillTrack = Color(0xFF007AFF).copy(alpha = 0.13f),
    shadowColor = Color(0xFF0A3A8C).copy(alpha = 0.11f),
    accentBlue = AppStoreBlueLight,
  )

val DarkLiquidGlassPalette =
  LiquidGlassPalette(
    isDark = true,
    backgroundBase = Color(0xFF050A14),
    backgroundSecondary = Color(0xFF0B1424),
    orbPrimary = Color(0xFF0A84FF).copy(alpha = 0.34f),
    orbSecondary = Color(0xFF1EB8FF).copy(alpha = 0.24f),
    orbTertiary = Color(0xFF5E5CE6).copy(alpha = 0.28f),
    glassFill = Color(0xFF141E33).copy(alpha = 0.70f),
    glassFillElevated = Color(0xFF1A2742).copy(alpha = 0.84f),
    glassBorderTop = Color.White.copy(alpha = 0.28f),
    glassBorderBottom = Color(0xFF0A84FF).copy(alpha = 0.22f),
    specularSheen = Color.White.copy(alpha = 0.12f),
    pillTrack = Color(0xFF0A84FF).copy(alpha = 0.22f),
    shadowColor = Color.Black.copy(alpha = 0.45f),
    accentBlue = AppStoreBlueDark,
  )

val LocalLiquidGlassPalette = staticCompositionLocalOf { LightLiquidGlassPalette }

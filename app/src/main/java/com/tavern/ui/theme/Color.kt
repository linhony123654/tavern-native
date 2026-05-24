package com.tavern.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class TavernColors(
    val bg: Color,
    val card: Color,
    val text: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val border: Color,
    val borderLight: Color,
    val accent: Color,
    val accentDark: Color,
    val accentGlow: Color,
    val accentSoft: Color,
    val danger: Color,
    val success: Color,
    val warning: Color,
)

val LightTavernColors = TavernColors(
    bg = Color(0xFFFAF9F5),
    card = Color(0xFFFFFFFF),
    text = Color(0xFF1A1917),
    textSecondary = Color(0xFF4A4A48),
    textTertiary = Color(0xFF848580),
    border = Color(0xFFE2E2E2),
    borderLight = Color(0xFFF0EEEA),
    accent = Color(0xFFC57E62),
    accentDark = Color(0xFFB86A50),
    accentGlow = Color(0x1FC57E62),
    accentSoft = Color(0x14C57E62),
    danger = Color(0xFFDC3545),
    success = Color(0xFF28A745),
    warning = Color(0xFFFFA500),
)

val DarkTavernColors = TavernColors(
    bg = Color(0xFF1A1917),
    card = Color(0xFF2A2927),
    text = Color(0xFFFAF9F5),
    textSecondary = Color(0xFFB5B5B3),
    textTertiary = Color(0xFF6A6A68),
    border = Color(0xFF3A3A38),
    borderLight = Color(0xFF2F2F2D),
    accent = Color(0xFFC57E62),
    accentDark = Color(0xFFD48A72),
    accentGlow = Color(0x1FC57E62),
    accentSoft = Color(0x14C57E62),
    danger = Color(0xFFDC3545),
    success = Color(0xFF28A745),
    warning = Color(0xFFFFA500),
)

val LocalTavernColors = staticCompositionLocalOf { LightTavernColors }

// Legacy aliases — these are NOT theme-aware; use LocalTavernColors.current.xxx for dark mode support.
@Deprecated("Use LocalTavernColors.current.bg", ReplaceWith("LocalTavernColors.current.bg"))
val TavernBg get() = LightTavernColors.bg
@Deprecated("Use LocalTavernColors.current.card", ReplaceWith("LocalTavernColors.current.card"))
val TavernCard get() = LightTavernColors.card
@Deprecated("Use LocalTavernColors.current.text", ReplaceWith("LocalTavernColors.current.text"))
val TavernText get() = LightTavernColors.text
@Deprecated("Use LocalTavernColors.current.textSecondary", ReplaceWith("LocalTavernColors.current.textSecondary"))
val TavernTextSecondary get() = LightTavernColors.textSecondary
@Deprecated("Use LocalTavernColors.current.textTertiary", ReplaceWith("LocalTavernColors.current.textTertiary"))
val TavernTextTertiary get() = LightTavernColors.textTertiary
@Deprecated("Use LocalTavernColors.current.border", ReplaceWith("LocalTavernColors.current.border"))
val TavernBorder get() = LightTavernColors.border
@Deprecated("Use LocalTavernColors.current.borderLight", ReplaceWith("LocalTavernColors.current.borderLight"))
val TavernBorderLight get() = LightTavernColors.borderLight
@Deprecated("Use LocalTavernColors.current.accent", ReplaceWith("LocalTavernColors.current.accent"))
val TavernAccent get() = LightTavernColors.accent
@Deprecated("Use LocalTavernColors.current.accentDark", ReplaceWith("LocalTavernColors.current.accentDark"))
val TavernAccentDark get() = LightTavernColors.accentDark
@Deprecated("Use LocalTavernColors.current.accentGlow", ReplaceWith("LocalTavernColors.current.accentGlow"))
val TavernAccentGlow get() = LightTavernColors.accentGlow
@Deprecated("Use LocalTavernColors.current.accentSoft", ReplaceWith("LocalTavernColors.current.accentSoft"))
val TavernAccentSoft get() = LightTavernColors.accentSoft
@Deprecated("Use LocalTavernColors.current.danger", ReplaceWith("LocalTavernColors.current.danger"))
val TavernDanger get() = LightTavernColors.danger
@Deprecated("Use LocalTavernColors.current.success", ReplaceWith("LocalTavernColors.current.success"))
val TavernSuccess get() = LightTavernColors.success
@Deprecated("Use LocalTavernColors.current.warning", ReplaceWith("LocalTavernColors.current.warning"))
val TavernWarning get() = LightTavernColors.warning

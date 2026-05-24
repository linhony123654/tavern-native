package com.tavern.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColors = lightColorScheme(
    primary = LightTavernColors.accent,
    onPrimary = Color.White,
    primaryContainer = LightTavernColors.accentSoft,
    onPrimaryContainer = LightTavernColors.accentDark,
    secondary = LightTavernColors.accentDark,
    onSecondary = Color.White,
    background = LightTavernColors.bg,
    onBackground = LightTavernColors.text,
    surface = LightTavernColors.card,
    onSurface = LightTavernColors.text,
    surfaceVariant = LightTavernColors.borderLight,
    onSurfaceVariant = LightTavernColors.textSecondary,
    outline = LightTavernColors.border,
    error = LightTavernColors.danger,
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = DarkTavernColors.accent,
    onPrimary = Color.White,
    primaryContainer = DarkTavernColors.accentDark,
    onPrimaryContainer = DarkTavernColors.accentSoft,
    secondary = DarkTavernColors.accentDark,
    onSecondary = Color.White,
    background = DarkTavernColors.bg,
    onBackground = DarkTavernColors.text,
    surface = DarkTavernColors.card,
    onSurface = DarkTavernColors.text,
    surfaceVariant = DarkTavernColors.borderLight,
    onSurfaceVariant = DarkTavernColors.textSecondary,
    outline = DarkTavernColors.border,
    error = DarkTavernColors.danger,
    onError = Color.White
)

@Composable
private fun animateColorScheme(target: ColorScheme): ColorScheme {
    val animSpec = tween<Color>(400)
    return ColorScheme(
        primary = animateColorAsState(target.primary, animSpec, label = "p").value,
        onPrimary = animateColorAsState(target.onPrimary, animSpec, label = "op").value,
        primaryContainer = animateColorAsState(target.primaryContainer, animSpec, label = "pc").value,
        onPrimaryContainer = animateColorAsState(target.onPrimaryContainer, animSpec, label = "opc").value,
        inversePrimary = animateColorAsState(target.inversePrimary, animSpec, label = "ip").value,
        secondary = animateColorAsState(target.secondary, animSpec, label = "s").value,
        onSecondary = animateColorAsState(target.onSecondary, animSpec, label = "os").value,
        secondaryContainer = animateColorAsState(target.secondaryContainer, animSpec, label = "sc").value,
        onSecondaryContainer = animateColorAsState(target.onSecondaryContainer, animSpec, label = "osc").value,
        tertiary = animateColorAsState(target.tertiary, animSpec, label = "t").value,
        onTertiary = animateColorAsState(target.onTertiary, animSpec, label = "ot").value,
        tertiaryContainer = animateColorAsState(target.tertiaryContainer, animSpec, label = "tc").value,
        onTertiaryContainer = animateColorAsState(target.onTertiaryContainer, animSpec, label = "otc").value,
        background = animateColorAsState(target.background, animSpec, label = "bg").value,
        onBackground = animateColorAsState(target.onBackground, animSpec, label = "obg").value,
        surface = animateColorAsState(target.surface, animSpec, label = "sf").value,
        onSurface = animateColorAsState(target.onSurface, animSpec, label = "osf").value,
        surfaceVariant = animateColorAsState(target.surfaceVariant, animSpec, label = "sv").value,
        onSurfaceVariant = animateColorAsState(target.onSurfaceVariant, animSpec, label = "osv").value,
        surfaceTint = animateColorAsState(target.surfaceTint, animSpec, label = "st").value,
        inverseSurface = animateColorAsState(target.inverseSurface, animSpec, label = "is").value,
        inverseOnSurface = animateColorAsState(target.inverseOnSurface, animSpec, label = "ios").value,
        error = animateColorAsState(target.error, animSpec, label = "e").value,
        onError = animateColorAsState(target.onError, animSpec, label = "oe").value,
        errorContainer = animateColorAsState(target.errorContainer, animSpec, label = "ec").value,
        onErrorContainer = animateColorAsState(target.onErrorContainer, animSpec, label = "oec").value,
        outline = animateColorAsState(target.outline, animSpec, label = "o").value,
        outlineVariant = animateColorAsState(target.outlineVariant, animSpec, label = "ov").value,
        scrim = animateColorAsState(target.scrim, animSpec, label = "sc").value,
    )
}

@Composable
fun TavernTheme(
    themeMode: String = "auto",
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }
    val animatedScheme = animateColorScheme(colorScheme)
    val tavernColors = if (darkTheme) DarkTavernColors else LightTavernColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = animatedScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    androidx.compose.runtime.CompositionLocalProvider(LocalTavernColors provides tavernColors) {
        MaterialTheme(
            colorScheme = animatedScheme,
            typography = TavernTypography,
            content = content
        )
    }
}

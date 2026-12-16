package com.pulsebento.monitor.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.pulsebento.monitor.data.model.ThemeMode

val LocalPulseColors = staticCompositionLocalOf { ObsidianPalette }

object PulseTheme {
    val colors: PulseColorPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalPulseColors.current
}

fun paletteForThemeMode(
    themeMode: ThemeMode,
    dynamicScheme: ColorScheme? = null,
    isSystemDark: Boolean = true
): PulseColorPalette {
    return when (themeMode) {
        ThemeMode.OBSIDIAN -> ObsidianPalette
        ThemeMode.OLED -> OledPalette
        ThemeMode.MATERIAL_YOU -> {
            if (dynamicScheme != null) {
                PulseColorPalette(
                    bgCanvas = dynamicScheme.background,
                    surfaceCard = dynamicScheme.surfaceContainerLow,
                    surfaceCardElevated = dynamicScheme.surfaceContainerHigh,
                    surfaceTrack = dynamicScheme.surfaceVariant,
                    borderSubtle = dynamicScheme.outlineVariant.copy(alpha = 0.45f),
                    textPrimary = dynamicScheme.onBackground,
                    textSecondary = dynamicScheme.onSurfaceVariant,
                    textMuted = dynamicScheme.outline,
                    accentPrimary = dynamicScheme.primary,
                    accentContainer = dynamicScheme.primaryContainer,
                    isDark = isSystemDark
                )
            } else {
                ObsidianPalette
            }
        }
    }
}

@Composable
fun PulseBentoTheme(
    themeMode: ThemeMode = ThemeMode.OBSIDIAN,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()

    val dynamicScheme = if (themeMode == ThemeMode.MATERIAL_YOU && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (systemDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        null
    }

    val pulsePalette = paletteForThemeMode(
        themeMode = themeMode,
        dynamicScheme = dynamicScheme,
        isSystemDark = systemDark
    )

    val materialScheme = dynamicScheme ?: darkColorScheme(
        primary = pulsePalette.accentPrimary,
        onPrimary = pulsePalette.bgCanvas,
        primaryContainer = pulsePalette.accentContainer,
        onPrimaryContainer = pulsePalette.textPrimary,
        background = pulsePalette.bgCanvas,
        onBackground = pulsePalette.textPrimary,
        surface = pulsePalette.surfaceCard,
        onSurface = pulsePalette.textPrimary,
        surfaceVariant = pulsePalette.surfaceTrack,
        onSurfaceVariant = pulsePalette.textSecondary,
        outline = pulsePalette.borderSubtle,
        error = PulseSemanticColors.statusCritical
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                @Suppress("DEPRECATION")
                window.statusBarColor = pulsePalette.bgCanvas.toArgb()
                @Suppress("DEPRECATION")
                window.navigationBarColor = pulsePalette.surfaceCard.toArgb()
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = !pulsePalette.isDark
                insetsController.isAppearanceLightNavigationBars = !pulsePalette.isDark
            }
        }
    }

    CompositionLocalProvider(LocalPulseColors provides pulsePalette) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = MaterialPulseTypography,
            content = content
        )
    }
}

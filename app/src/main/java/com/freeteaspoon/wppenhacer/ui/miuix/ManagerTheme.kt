package com.freeteaspoon.wppenhacer.ui.miuix

import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeColorSpec
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle

internal val LocalManagerBlurEnabled = staticCompositionLocalOf { true }
internal val LocalManagerDarkMode = staticCompositionLocalOf { false }

@Composable
internal fun ManagerTheme(
    appearance: ManagerAppearanceSettings,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val dark = when (appearance.themeMode) {
        ManagerThemeMode.SYSTEM -> systemDark
        ManagerThemeMode.DARK -> true
        ManagerThemeMode.LIGHT -> false
    }
    // Pass keyColor = null for System color so Miuix reads Android's full Monet palette directly.
    val keyColor = when (appearance.accent) {
        ManagerAccent.SYSTEM -> null
        ManagerAccent.BLUE -> Color(0xFF3482FF)
        ManagerAccent.PURPLE -> Color(0xFF6750A4)
        ManagerAccent.PINK -> Color(0xFFB0006D)
        ManagerAccent.RED -> Color(0xFFBA1A1A)
        ManagerAccent.ORANGE -> Color(0xFFB65D00)
        ManagerAccent.YELLOW -> Color(0xFF7D5700)
        ManagerAccent.GREEN -> Color(0xFF4FAF50)
        ManagerAccent.TEAL -> Color(0xFF006A6A)
        ManagerAccent.CYAN -> Color(0xFF06A6B8)
    }
    val palette = when (appearance.paletteStyle) {
        ManagerPaletteStyle.TONAL_SPOT -> ThemePaletteStyle.TonalSpot
        ManagerPaletteStyle.NEUTRAL -> ThemePaletteStyle.Neutral
        ManagerPaletteStyle.VIBRANT -> ThemePaletteStyle.Vibrant
        ManagerPaletteStyle.EXPRESSIVE -> ThemePaletteStyle.Expressive
        ManagerPaletteStyle.RAINBOW -> ThemePaletteStyle.Rainbow
        ManagerPaletteStyle.FRUIT_SALAD -> ThemePaletteStyle.FruitSalad
        ManagerPaletteStyle.MONOCHROME -> ThemePaletteStyle.Monochrome
        ManagerPaletteStyle.FIDELITY -> ThemePaletteStyle.Fidelity
        ManagerPaletteStyle.CONTENT -> ThemePaletteStyle.Content
    }
    val mode = when {
        appearance.useMonet && appearance.themeMode == ManagerThemeMode.SYSTEM -> ColorSchemeMode.MonetSystem
        appearance.useMonet && appearance.themeMode == ManagerThemeMode.LIGHT -> ColorSchemeMode.MonetLight
        appearance.useMonet -> ColorSchemeMode.MonetDark
        appearance.themeMode == ManagerThemeMode.SYSTEM -> ColorSchemeMode.System
        appearance.themeMode == ManagerThemeMode.LIGHT -> ColorSchemeMode.Light
        else -> ColorSchemeMode.Dark
    }
    val controller = remember(mode, keyColor, palette, dark) {
        ThemeController(
            colorSchemeMode = mode,
            keyColor = keyColor.takeIf { appearance.useMonet },
            colorSpec = ThemeColorSpec.Spec2025,
            paletteStyle = palette,
            isDark = dark,
        )
    }
    val pureBlackActive = appearance.useMonet && dark && appearance.pureBlack

    val activity = LocalActivity.current
    DisposableEffect(activity, dark) {
        (activity as? ComponentActivity)?.let {
            val bars = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT) { dark }
            it.enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                it.window.isNavigationBarContrastEnforced = false
            }
        }
        onDispose { }
    }

    val provideContent: @Composable () -> Unit = {
        val platformDensity = LocalDensity.current
        val density = remember(platformDensity, appearance.interfaceScale) {
            Density(
                density = platformDensity.density * normalizeScale(appearance.interfaceScale),
                fontScale = platformDensity.fontScale,
            )
        }
        CompositionLocalProvider(
            LocalManagerBlurEnabled provides appearance.blurEnabled,
            LocalManagerDarkMode provides dark,
            LocalDensity provides density,
            content = { GlassOverlayHost(appearance.blurEnabled, content) },
        )
    }

    // Keep ThemeController in composition so Glass components read dynamic-color state accurately.
    // Pure Black overrides only surface so GlassDialog/GlassBottomSheet fallbacks retain contrast.
    MiuixTheme(controller = controller) {
        if (pureBlackActive) {
            val baseColors = MiuixTheme.colorScheme
            val pureBlackColors = remember(baseColors) { baseColors.copy(surface = Color.Black) }
            MiuixTheme(colors = pureBlackColors, content = provideContent)
        } else {
            provideContent()
        }
    }
}

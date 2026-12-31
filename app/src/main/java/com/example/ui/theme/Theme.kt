package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

val LocalScreenlistDarkTheme = staticCompositionLocalOf { true }
val LocalAccentPreset = staticCompositionLocalOf { AccentPreset.EMERALD }

private val ScreenlistShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ScreenlistTheme(
    themeMode: ThemeModePreference = ThemeModePreference.DARK,
    accentPreset: AccentPreset = AccentPreset.EMERALD,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeModePreference.DARK -> true
        ThemeModePreference.LIGHT -> false
        ThemeModePreference.SYSTEM -> isSystemInDarkTheme()
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = accentPreset.darkPrimary,
            onPrimary = accentPreset.darkOnPrimary,
            primaryContainer = accentPreset.darkContainer,
            onPrimaryContainer = AlabasterText,
            secondary = accentPreset.secondary,
            onSecondary = ObsidianBg,
            secondaryContainer = ObsidianSurfaceHigh,
            onSecondaryContainer = AlabasterText,
            tertiary = CrimsonBanned,
            onTertiary = AlabasterText,
            background = ObsidianBg,
            onBackground = AlabasterText,
            surface = ObsidianSurface,
            onSurface = AlabasterText,
            surfaceVariant = ObsidianSurfaceElevated,
            onSurfaceVariant = SlateMutedText,
            surfaceContainerLowest = ObsidianBg,
            surfaceContainerLow = ObsidianSurface,
            surfaceContainer = ObsidianSurfaceElevated,
            surfaceContainerHigh = ObsidianSurfaceHigh,
            outline = ObsidianOutline,
            outlineVariant = ObsidianOutlineSubtle
        )
    } else {
        lightColorScheme(
            primary = accentPreset.lightPrimary,
            onPrimary = accentPreset.lightOnPrimary,
            primaryContainer = accentPreset.lightContainer,
            onPrimaryContainer = InkText,
            secondary = accentPreset.secondary,
            onSecondary = InkText,
            secondaryContainer = MistSurfaceHigh,
            onSecondaryContainer = InkText,
            tertiary = CrimsonBanned,
            onTertiary = PureSurface,
            background = SnowBg,
            onBackground = InkText,
            surface = PureSurface,
            onSurface = InkText,
            surfaceVariant = MistSurfaceElevated,
            onSurfaceVariant = CharcoalMutedText,
            surfaceContainerLowest = PureSurface,
            surfaceContainerLow = SnowBg,
            surfaceContainer = MistSurfaceElevated,
            surfaceContainerHigh = MistSurfaceHigh,
            outline = LightOutline,
            outlineVariant = LightOutlineSubtle
        )
    }

    CompositionLocalProvider(
        LocalScreenlistDarkTheme provides isDark,
        LocalAccentPreset provides accentPreset
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ScreenlistTypography,
            shapes = ScreenlistShapes,
            content = content
        )
    }
}

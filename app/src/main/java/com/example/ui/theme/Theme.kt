package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class ThemeMode(val label: String) {
    AMOLED_BLACK("AMOLED Black"),
    DARK("Dark Charcoal"),
    LIGHT("Light")
}

enum class AccentPreset(
    val label: String,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color
) {
    VIOLET_BLUE("Violet & Electric Blue", VioletPrimary, ElectricBlue, SkyGlow),
    CYAN_PULSE("Cyan Pulse", CyanPrimary, CyanSecondary, VioletPrimary),
    ROSE_NEON("Rose Neon", RosePrimary, RoseSecondary, SkyGlow),
    EMERALD_GLOW("Emerald Glow", EmeraldPrimary, EmeraldSecondary, VioletPrimary)
}

@Immutable
data class VmExtendedColors(
    val primaryAccent: Color = VioletPrimary,
    val secondaryAccent: Color = ElectricBlue,
    val gradientStart: Color = VioletPrimary,
    val gradientEnd: Color = ElectricBlue,
    val cardSurface: Color = AmoledCard,
    val elevatedCard: Color = AmoledCardElevated,
    val isDark: Boolean = true
) {
    val accentBrush: Brush
        get() = Brush.linearGradient(listOf(gradientStart, gradientEnd))
}

val LocalVmColors = staticCompositionLocalOf { VmExtendedColors() }

val VmShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun VmPlayerTheme(
    themeMode: ThemeMode = ThemeMode.AMOLED_BLACK,
    accentPreset: AccentPreset = AccentPreset.VIOLET_BLUE,
    content: @Composable () -> Unit
) {
    val isDark = themeMode != ThemeMode.LIGHT

    val colorScheme = when (themeMode) {
        ThemeMode.AMOLED_BLACK -> darkColorScheme(
            primary = accentPreset.primary,
            onPrimary = Color.White,
            primaryContainer = accentPreset.primary.copy(alpha = 0.22f),
            onPrimaryContainer = Color.White,
            secondary = accentPreset.secondary,
            onSecondary = Color.White,
            secondaryContainer = accentPreset.secondary.copy(alpha = 0.22f),
            onSecondaryContainer = Color.White,
            tertiary = accentPreset.tertiary,
            background = AmoledBlack,
            onBackground = TextPrimaryDark,
            surface = AmoledCharcoal,
            onSurface = TextPrimaryDark,
            surfaceVariant = AmoledCard,
            onSurfaceVariant = TextSecondaryDark,
            surfaceContainerLowest = AmoledBlack,
            surfaceContainerLow = AmoledCharcoal,
            surfaceContainer = AmoledCard,
            surfaceContainerHigh = AmoledCardElevated,
            outline = OutlineDark,
            error = ErrorCrimson,
            onError = Color.White
        )

        ThemeMode.DARK -> darkColorScheme(
            primary = accentPreset.primary,
            onPrimary = Color.White,
            primaryContainer = accentPreset.primary.copy(alpha = 0.22f),
            onPrimaryContainer = Color.White,
            secondary = accentPreset.secondary,
            onSecondary = Color.White,
            secondaryContainer = accentPreset.secondary.copy(alpha = 0.22f),
            onSecondaryContainer = Color.White,
            tertiary = accentPreset.tertiary,
            background = DarkObsidian,
            onBackground = TextPrimaryDark,
            surface = DarkSurface,
            onSurface = TextPrimaryDark,
            surfaceVariant = DarkCard,
            onSurfaceVariant = TextSecondaryDark,
            surfaceContainerLowest = DarkObsidian,
            surfaceContainerLow = DarkSurface,
            surfaceContainer = DarkCard,
            surfaceContainerHigh = DarkCardElevated,
            outline = OutlineDark,
            error = ErrorCrimson,
            onError = Color.White
        )

        ThemeMode.LIGHT -> lightColorScheme(
            primary = accentPreset.primary,
            onPrimary = Color.White,
            primaryContainer = accentPreset.primary.copy(alpha = 0.14f),
            onPrimaryContainer = TextPrimaryLight,
            secondary = accentPreset.secondary,
            onSecondary = Color.White,
            secondaryContainer = accentPreset.secondary.copy(alpha = 0.14f),
            onSecondaryContainer = TextPrimaryLight,
            tertiary = accentPreset.tertiary,
            background = LightBackground,
            onBackground = TextPrimaryLight,
            surface = LightSurface,
            onSurface = TextPrimaryLight,
            surfaceVariant = LightCard,
            onSurfaceVariant = TextSecondaryLight,
            surfaceContainerLowest = LightSurface,
            surfaceContainerLow = LightBackground,
            surfaceContainer = LightCard,
            surfaceContainerHigh = LightCardElevated,
            outline = OutlineLight,
            error = ErrorCrimson,
            onError = Color.White
        )
    }

    val extendedColors = VmExtendedColors(
        primaryAccent = accentPreset.primary,
        secondaryAccent = accentPreset.secondary,
        gradientStart = accentPreset.primary,
        gradientEnd = accentPreset.secondary,
        cardSurface = when (themeMode) {
            ThemeMode.AMOLED_BLACK -> AmoledCard
            ThemeMode.DARK -> DarkCard
            ThemeMode.LIGHT -> LightSurface
        },
        elevatedCard = when (themeMode) {
            ThemeMode.AMOLED_BLACK -> AmoledCardElevated
            ThemeMode.DARK -> DarkCardElevated
            ThemeMode.LIGHT -> LightCard
        },
        isDark = isDark
    )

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

    CompositionLocalProvider(LocalVmColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = VmTypography,
            shapes = VmShapes,
            content = content
        )
    }
}

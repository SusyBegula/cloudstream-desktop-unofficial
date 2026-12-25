package com.lagradost.cloudstream3.desktop.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.lagradost.cloudstream3.desktop.ui.components.DesktopThemeColors
import com.lagradost.cloudstream3.desktop.ui.components.darkDesktopColors
import com.lagradost.cloudstream3.desktop.ui.components.lightDesktopColors

internal fun televisionColors(): DesktopThemeColors = DesktopThemeColors(
    Accent = Color(0xFFACBEFF),
    AccentSoft = Color(0x242F66F8),
    Background = Color(0xFF090B12),
    SurfaceCard = Color(0xFF141722),
    SurfaceElevated = Color(0xFF202535),
    TextPrimary = Color(0xFFF6F7FC),
    TextMuted = Color(0xFFA5ABBF),
    Divider = Color(0xFF2A3041),
)

internal fun televisionScheme(colors: DesktopThemeColors): ColorScheme =
    buildColorScheme(colors.Accent, colors, isLightMode = false).copy(
        onPrimary = Color(0xFF101735),
        secondary = colors.Accent,
        secondaryContainer = Color(0xFF354270),
        outline = Color(0xFF495064),
        outlineVariant = colors.Divider,
        surfaceTint = Color.Transparent,
        onSecondaryContainer = colors.TextPrimary,
        primaryContainer = Color(0xFF273268),
        onPrimaryContainer = colors.TextPrimary,
        surfaceContainer = colors.SurfaceCard,
        surfaceContainerHighest = colors.SurfaceElevated,
        surfaceContainerLow = colors.SurfaceCard,
        surfaceContainerLowest = colors.Background,
        surfaceContainerHigh = colors.SurfaceElevated,
    )

fun accentColorFromName(name: String): Color = when (name) {
    "Blue" -> Color(0xFF3B82F6)
    "Green" -> Color(0xFF10B981)
    "Red" -> Color(0xFFEF4444)
    "Orange" -> Color(0xFFF59E0B)
    else -> Color(0xFF7C6BFF) // Purple
}

fun buildDesktopColors(primaryColor: Color, isLightMode: Boolean, amoledMode: Boolean): DesktopThemeColors {
    return if (isLightMode) {
        lightDesktopColors(primaryColor)
    } else {
        darkDesktopColors(primaryColor, amoledMode)
    }
}

fun buildColorScheme(primaryColor: Color, desktopColors: DesktopThemeColors, isLightMode: Boolean): ColorScheme {
    return if (isLightMode) {
        lightColorScheme(
            primary = primaryColor,
            onPrimary = Color.White,
            surface = desktopColors.SurfaceCard,
            onSurface = desktopColors.TextPrimary,
            surfaceVariant = desktopColors.SurfaceElevated,
            onSurfaceVariant = desktopColors.TextMuted,
            background = desktopColors.Background,
            onBackground = desktopColors.TextPrimary,
            error = Color(0xFFEF4444),
            onError = Color.White,
        )
    } else {
        darkColorScheme(
            primary = primaryColor,
            onPrimary = Color.White,
            surface = desktopColors.SurfaceCard,
            onSurface = desktopColors.TextPrimary,
            surfaceVariant = desktopColors.SurfaceElevated,
            onSurfaceVariant = desktopColors.TextMuted,
            background = desktopColors.Background,
            onBackground = desktopColors.TextPrimary,
            error = Color(0xFFEF4444),
            onError = Color.White,
        )
    }
}

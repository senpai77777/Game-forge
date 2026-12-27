package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class StudioThemeMode(val id: String, val label: String) {
    CHARCOAL("charcoal", "Charcoal Studio"),
    MIDNIGHT("midnight", "Deep Navy"),
    SLATE_LIGHT("light", "Daylight Slate");

    companion object {
        fun fromId(id: String): StudioThemeMode = entries.firstOrNull { it.id == id } ?: CHARCOAL
    }
}

private val CharcoalColorScheme = darkColorScheme(
    primary = ElectricPurple,
    onPrimary = Color.White,
    primaryContainer = ElectricPurpleDeep,
    onPrimaryContainer = Color(0xFFEDE9FE),
    secondary = ElectricBlue,
    onSecondary = Color(0xFF041C2C),
    secondaryContainer = ElectricBlueDeep,
    onSecondaryContainer = Color(0xFFE0F2FE),
    tertiary = NeonMint,
    onTertiary = Color(0xFF022C22),
    background = CharcoalObsidian,
    onBackground = TextPrimary,
    surface = DeepNavy,
    onSurface = TextPrimary,
    surfaceVariant = NavySurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = CharcoalObsidian,
    surfaceContainerLow = DeepNavy,
    surfaceContainer = NavySurface,
    surfaceContainerHigh = NavySurfaceHigh,
    surfaceContainerHighest = Color(0xFF283352),
    outline = NavyBorder,
    outlineVariant = Color(0xFF1E263D),
    error = CoralError,
    onError = Color(0xFF450A0A),
)

private val MidnightColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = Color(0xFF041C2C),
    primaryContainer = ElectricBlueDeep,
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = ElectricPurpleBright,
    onSecondary = Color(0xFF1E1038),
    secondaryContainer = ElectricPurpleDeep,
    onSecondaryContainer = Color(0xFFEDE9FE),
    tertiary = NeonMint,
    onTertiary = Color(0xFF022C22),
    background = MidnightBg,
    onBackground = TextPrimary,
    surface = MidnightSurface,
    onSurface = TextPrimary,
    surfaceVariant = MidnightSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = MidnightBg,
    surfaceContainerLow = MidnightSurface,
    surfaceContainer = Color(0xFF131D33),
    surfaceContainerHigh = MidnightSurfaceHigh,
    surfaceContainerHighest = Color(0xFF26354D),
    outline = Color(0xFF334155),
    outlineVariant = Color(0xFF1E293B),
    error = CoralError,
    onError = Color(0xFF450A0A),
)

private val SlateLightColorScheme = lightColorScheme(
    primary = Color(0xFF6D28D9),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE9FE),
    onPrimaryContainer = Color(0xFF2E1065),
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF082F49),
    tertiary = Color(0xFF059669),
    onTertiary = Color.White,
    background = SlateLightBg,
    onBackground = SlateLightText,
    surface = SlateLightSurface,
    onSurface = SlateLightText,
    surfaceVariant = SlateLightSurfaceHigh,
    onSurfaceVariant = SlateLightTextSecondary,
    surfaceContainerLowest = SlateLightSurface,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = Color(0xFFEDF2F7),
    surfaceContainerHigh = SlateLightSurfaceHigh,
    surfaceContainerHighest = Color(0xFFD5DDE8),
    outline = SlateLightBorder,
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFDC2626),
    onError = Color.White,
)

val StudioShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun GameForgeTheme(
    themeMode: StudioThemeMode = StudioThemeMode.CHARCOAL,
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeMode) {
        StudioThemeMode.CHARCOAL -> CharcoalColorScheme
        StudioThemeMode.MIDNIGHT -> MidnightColorScheme
        StudioThemeMode.SLATE_LIGHT -> SlateLightColorScheme
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = StudioShapes,
        content = content
    )
}

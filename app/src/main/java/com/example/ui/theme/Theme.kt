package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val KeyCraftDarkColorScheme = darkColorScheme(
    primary = ElectricCoral,
    onPrimary = Color(0xFF1A0904),
    primaryContainer = ElectricCoralContainer,
    onPrimaryContainer = Color(0xFFFFDAD2),
    secondary = ElectricCyan,
    onSecondary = Color(0xFF00201D),
    secondaryContainer = ElectricCyanContainer,
    onSecondaryContainer = Color(0xFFA7F7EE),
    tertiary = SoftAmber,
    onTertiary = Color(0xFF261A00),
    background = ObsidianBg,
    onBackground = Color(0xFFF1F4FF),
    surface = ObsidianSurface,
    onSurface = Color(0xFFF1F4FF),
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = Color(0xFFA9B4D0),
    outline = ObsidianOutline,
    outlineVariant = Color(0xFF242C45)
)

private val KeyCraftLightColorScheme = lightColorScheme(
    primary = CoralPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDFD8),
    onPrimaryContainer = Color(0xFF410D02),
    secondary = CyanSecondaryLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCBF7F2),
    onSecondaryContainer = Color(0xFF002B27),
    tertiary = Color(0xFFB37600),
    onTertiary = Color.White,
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightOutline,
    outlineVariant = Color(0xFFE3E7F2)
)

val KeyCraftShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KeyCraftTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) KeyCraftDarkColorScheme else KeyCraftLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = KeyCraftShapes,
        content = content
    )
}

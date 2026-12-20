package com.example.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import com.example.ui.theme.FredokaFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily

enum class KeyboardFontStyle(val id: String, val label: String) {
    SYSTEM("system", "Clean Sans"),
    SPACE_GROTESK("space_grotesk", "Space Grotesk"),
    PLUS_JAKARTA("plus_jakarta", "Plus Jakarta"),
    JETBRAINS_MONO("jetbrains_mono", "JetBrains Mono"),
    FREDOKA("fredoka", "Fredoka Round"),
    PLAYFAIR("playfair", "Playfair Serif");

    fun toFontFamily(): FontFamily = when (this) {
        SYSTEM -> FontFamily.SansSerif
        SPACE_GROTESK -> SpaceGroteskFamily
        PLUS_JAKARTA -> PlusJakartaSansFamily
        JETBRAINS_MONO -> JetBrainsMonoFamily
        FREDOKA -> FredokaFamily
        PLAYFAIR -> PlayfairDisplayFamily
    }

    companion object {
        fun fromId(id: String?): KeyboardFontStyle =
            entries.firstOrNull { it.id == id } ?: SPACE_GROTESK
    }
}

enum class KeyboardBackdropType(val id: String) {
    SOLID("solid"),
    GRADIENT("gradient"),
    AURORA_ART("aurora_art"),
    TERRAZZO_ART("terrazzo_art"),
    CUSTOM_PHOTO("custom_photo");

    companion object {
        fun fromId(id: String?): KeyboardBackdropType =
            entries.firstOrNull { it.id == id } ?: GRADIENT
    }
}

enum class KeyboardHeightScale(
    val id: String,
    val label: String,
    val rowHeightDp: Float
) {
    COMPACT("compact", "Compact", 40f),
    STANDARD("standard", "Standard", 46f),
    TALL("tall", "Tall", 52f);

    companion object {
        fun fromId(id: String?): KeyboardHeightScale =
            entries.firstOrNull { it.id == id } ?: STANDARD
    }
}

data class KeyboardThemePreset(
    val id: String,
    val name: String,
    val tagline: String,
    val backdropType: KeyboardBackdropType,
    val bgColorHex: Long,
    val bgSecondaryHex: Long,
    val keyColorHex: Long,
    val specialKeyColorHex: Long,
    val accentColorHex: Long,
    val keyTextColorHex: Long,
    val accentTextColorHex: Long,
    val borderColorHex: Long,
    val defaultFont: KeyboardFontStyle,
    val defaultShowBorders: Boolean,
    val defaultKeyOpacity: Float
)

val PresetKeyboardThemes = listOf(
    KeyboardThemePreset(
        id = "midnight_neon",
        name = "Midnight Neon",
        tagline = "Obsidian deck with coral & cyan edges",
        backdropType = KeyboardBackdropType.GRADIENT,
        bgColorHex = 0xFF0F1322,
        bgSecondaryHex = 0xFF191F36,
        keyColorHex = 0xFF212842,
        specialKeyColorHex = 0xFF171C30,
        accentColorHex = 0xFFFF6B4A,
        keyTextColorHex = 0xFFF4F6FF,
        accentTextColorHex = 0xFF180804,
        borderColorHex = 0xFF2EE6D6,
        defaultFont = KeyboardFontStyle.SPACE_GROTESK,
        defaultShowBorders = true,
        defaultKeyOpacity = 0.94f
    ),
    KeyboardThemePreset(
        id = "cosmic_aurora",
        name = "Cosmic Aurora",
        tagline = "Deep aurora mist with frosted glass keys",
        backdropType = KeyboardBackdropType.AURORA_ART,
        bgColorHex = 0xFF0C1020,
        bgSecondaryHex = 0xFF152038,
        keyColorHex = 0xFF1E2B48,
        specialKeyColorHex = 0xFF141C33,
        accentColorHex = 0xFF2EE6D6,
        keyTextColorHex = 0xFFF2FBFF,
        accentTextColorHex = 0xFF002421,
        borderColorHex = 0xFF63D2FF,
        defaultFont = KeyboardFontStyle.PLUS_JAKARTA,
        defaultShowBorders = true,
        defaultKeyOpacity = 0.68f
    ),
    KeyboardThemePreset(
        id = "sage_terrazzo",
        name = "Sage Paper",
        tagline = "Warm artisanal cream & soft sage",
        backdropType = KeyboardBackdropType.TERRAZZO_ART,
        bgColorHex = 0xFFECE6D8,
        bgSecondaryHex = 0xFFD9DFD0,
        keyColorHex = 0xFFFFFDF9,
        specialKeyColorHex = 0xFFD8DFD2,
        accentColorHex = 0xFF2F6E5D,
        keyTextColorHex = 0xFF1E2A25,
        accentTextColorHex = 0xFFFFFFFF,
        borderColorHex = 0xFFB8C4B2,
        defaultFont = KeyboardFontStyle.FREDOKA,
        defaultShowBorders = false,
        defaultKeyOpacity = 0.86f
    ),
    KeyboardThemePreset(
        id = "cyber_sunset",
        name = "Cyber Sunset",
        tagline = "Plum synthwave & electric amber",
        backdropType = KeyboardBackdropType.GRADIENT,
        bgColorHex = 0xFF1B102B,
        bgSecondaryHex = 0xFF34143D,
        keyColorHex = 0xFF2B1C42,
        specialKeyColorHex = 0xFF211436,
        accentColorHex = 0xFFFFB703,
        keyTextColorHex = 0xFFFFF3E0,
        accentTextColorHex = 0xFF2B1700,
        borderColorHex = 0xFFFF4D8D,
        defaultFont = KeyboardFontStyle.JETBRAINS_MONO,
        defaultShowBorders = true,
        defaultKeyOpacity = 0.92f
    ),
    KeyboardThemePreset(
        id = "nordic_frost",
        name = "Nordic Frost",
        tagline = "Crisp alabaster & cobalt keycaps",
        backdropType = KeyboardBackdropType.SOLID,
        bgColorHex = 0xFFE6ECF5,
        bgSecondaryHex = 0xFFDCE4F0,
        keyColorHex = 0xFFFFFFFF,
        specialKeyColorHex = 0xFFD0D9E8,
        accentColorHex = 0xFF2563EB,
        keyTextColorHex = 0xFF111827,
        accentTextColorHex = 0xFFFFFFFF,
        borderColorHex = 0xFFC5D0E3,
        defaultFont = KeyboardFontStyle.SYSTEM,
        defaultShowBorders = false,
        defaultKeyOpacity = 0.98f
    ),
    KeyboardThemePreset(
        id = "matcha_slate",
        name = "Matcha Slate",
        tagline = "Botanical forest with warm lime accent",
        backdropType = KeyboardBackdropType.GRADIENT,
        bgColorHex = 0xFF111C18,
        bgSecondaryHex = 0xFF1B2E26,
        keyColorHex = 0xFF21362D,
        specialKeyColorHex = 0xFF182821,
        accentColorHex = 0xFFA7E86B,
        keyTextColorHex = 0xFFEEF7F1,
        accentTextColorHex = 0xFF142407,
        borderColorHex = 0xFF5FB487,
        defaultFont = KeyboardFontStyle.PLAYFAIR,
        defaultShowBorders = false,
        defaultKeyOpacity = 0.95f
    )
)

data class KeyboardSettings(
    val presetId: String = PresetKeyboardThemes.first().id,
    val bgColorHex: Long = PresetKeyboardThemes.first().bgColorHex,
    val bgSecondaryHex: Long = PresetKeyboardThemes.first().bgSecondaryHex,
    val keyColorHex: Long = PresetKeyboardThemes.first().keyColorHex,
    val specialKeyColorHex: Long = PresetKeyboardThemes.first().specialKeyColorHex,
    val accentColorHex: Long = PresetKeyboardThemes.first().accentColorHex,
    val keyTextColorHex: Long = PresetKeyboardThemes.first().keyTextColorHex,
    val accentTextColorHex: Long = PresetKeyboardThemes.first().accentTextColorHex,
    val borderColorHex: Long = PresetKeyboardThemes.first().borderColorHex,
    val backdropType: KeyboardBackdropType = PresetKeyboardThemes.first().backdropType,
    val customPhotoPath: String? = null,
    val fontStyle: KeyboardFontStyle = PresetKeyboardThemes.first().defaultFont,
    val cornerRadiusDp: Float = 10f,
    val keyOpacity: Float = PresetKeyboardThemes.first().defaultKeyOpacity,
    val heightScale: KeyboardHeightScale = KeyboardHeightScale.STANDARD,
    val showNumberRow: Boolean = true,
    val showKeyBorders: Boolean = PresetKeyboardThemes.first().defaultShowBorders,
    val showKeyShadow: Boolean = true,
    val hapticEnabled: Boolean = true,
    val soundEnabled: Boolean = false,
    val keyPopupEnabled: Boolean = true,
    val autoCapsEnabled: Boolean = true,
    val doubleSpacePeriodEnabled: Boolean = true,
    val recentEmojis: List<String> = listOf("😂", "❤️", "🔥", "🙌", "✨", "🥳", "👍", "🚀"),
    val customGifFiles: List<String> = emptyList()
) {
    val bgColor: Color get() = Color(bgColorHex)
    val bgSecondary: Color get() = Color(bgSecondaryHex)
    val keyColor: Color get() = Color(keyColorHex)
    val specialKeyColor: Color get() = Color(specialKeyColorHex)
    val accentColor: Color get() = Color(accentColorHex)
    val keyTextColor: Color get() = Color(keyTextColorHex)
    val accentTextColor: Color get() = Color(accentTextColorHex)
    val borderColor: Color get() = Color(borderColorHex)
}

data class SwatchColor(val name: String, val hex: Long)

val KeyboardSwatchPalette = listOf(
    SwatchColor("Obsidian", 0xFF0F1322),
    SwatchColor("Slate", 0xFF212842),
    SwatchColor("Midnight", 0xFF191F36),
    SwatchColor("Coral", 0xFFFF6B4A),
    SwatchColor("Cyan", 0xFF2EE6D6),
    SwatchColor("Amber", 0xFFFFB703),
    SwatchColor("Rose", 0xFFFF4D8D),
    SwatchColor("Emerald", 0xFF10B981),
    SwatchColor("Cobalt", 0xFF3B82F6),
    SwatchColor("Violet", 0xFF8B5CF6),
    SwatchColor("Cream", 0xFFFFFDF9),
    SwatchColor("Alabaster", 0xFFE6ECF5),
    SwatchColor("Ink", 0xFF111827),
    SwatchColor("Snow", 0xFFF8FAFC)
)

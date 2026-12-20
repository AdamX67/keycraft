package com.example.data

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.KeyboardBackdropType
import com.example.model.KeyboardFontStyle
import com.example.model.KeyboardHeightScale
import com.example.model.KeyboardSettings
import com.example.model.KeyboardThemePreset
import com.example.model.PresetKeyboardThemes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

private val Context.keycraftDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "keycraft_settings"
)

class KeyboardSettingsRepository private constructor(private val appContext: Context) {

    private object Keys {
        val PRESET_ID = stringPreferencesKey("preset_id")
        val BG_COLOR = longPreferencesKey("bg_color")
        val BG_SECONDARY = longPreferencesKey("bg_secondary")
        val KEY_COLOR = longPreferencesKey("key_color")
        val SPECIAL_KEY_COLOR = longPreferencesKey("special_key_color")
        val ACCENT_COLOR = longPreferencesKey("accent_color")
        val KEY_TEXT_COLOR = longPreferencesKey("key_text_color")
        val ACCENT_TEXT_COLOR = longPreferencesKey("accent_text_color")
        val BORDER_COLOR = longPreferencesKey("border_color")
        val BACKDROP_TYPE = stringPreferencesKey("backdrop_type")
        val CUSTOM_PHOTO_PATH = stringPreferencesKey("custom_photo_path")
        val FONT_STYLE = stringPreferencesKey("font_style")
        val CORNER_RADIUS = floatPreferencesKey("corner_radius")
        val KEY_OPACITY = floatPreferencesKey("key_opacity")
        val HEIGHT_SCALE = stringPreferencesKey("height_scale")
        val SHOW_NUMBER_ROW = booleanPreferencesKey("show_number_row")
        val SHOW_KEY_BORDERS = booleanPreferencesKey("show_key_borders")
        val SHOW_KEY_SHADOW = booleanPreferencesKey("show_key_shadow")
        val HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val KEY_POPUP_ENABLED = booleanPreferencesKey("key_popup_enabled")
        val AUTO_CAPS_ENABLED = booleanPreferencesKey("auto_caps_enabled")
        val DOUBLE_SPACE_PERIOD = booleanPreferencesKey("double_space_period")
        val RECENT_EMOJIS = stringPreferencesKey("recent_emojis")
        val CUSTOM_GIF_FILES = stringPreferencesKey("custom_gif_files")
    }

    val settingsFlow: Flow<KeyboardSettings> = appContext.keycraftDataStore.data.map { prefs ->
        val default = KeyboardSettings()
        val recentRaw = prefs[Keys.RECENT_EMOJIS]
        val recentList = if (recentRaw.isNullOrBlank()) {
            default.recentEmojis
        } else {
            recentRaw.split("|").filter { it.isNotBlank() }
        }
        val customGifRaw = prefs[Keys.CUSTOM_GIF_FILES]
        val customGifList = if (customGifRaw.isNullOrBlank()) {
            emptyList()
        } else {
            customGifRaw.split("|").filter { it.isNotBlank() }
        }
        KeyboardSettings(
            presetId = prefs[Keys.PRESET_ID] ?: default.presetId,
            bgColorHex = prefs[Keys.BG_COLOR] ?: default.bgColorHex,
            bgSecondaryHex = prefs[Keys.BG_SECONDARY] ?: default.bgSecondaryHex,
            keyColorHex = prefs[Keys.KEY_COLOR] ?: default.keyColorHex,
            specialKeyColorHex = prefs[Keys.SPECIAL_KEY_COLOR] ?: default.specialKeyColorHex,
            accentColorHex = prefs[Keys.ACCENT_COLOR] ?: default.accentColorHex,
            keyTextColorHex = prefs[Keys.KEY_TEXT_COLOR] ?: default.keyTextColorHex,
            accentTextColorHex = prefs[Keys.ACCENT_TEXT_COLOR] ?: default.accentTextColorHex,
            borderColorHex = prefs[Keys.BORDER_COLOR] ?: default.borderColorHex,
            backdropType = KeyboardBackdropType.fromId(prefs[Keys.BACKDROP_TYPE]),
            customPhotoPath = prefs[Keys.CUSTOM_PHOTO_PATH]?.takeIf { it.isNotBlank() && File(it).exists() },
            fontStyle = KeyboardFontStyle.fromId(prefs[Keys.FONT_STYLE]),
            cornerRadiusDp = prefs[Keys.CORNER_RADIUS] ?: default.cornerRadiusDp,
            keyOpacity = prefs[Keys.KEY_OPACITY] ?: default.keyOpacity,
            heightScale = KeyboardHeightScale.fromId(prefs[Keys.HEIGHT_SCALE]),
            showNumberRow = prefs[Keys.SHOW_NUMBER_ROW] ?: default.showNumberRow,
            showKeyBorders = prefs[Keys.SHOW_KEY_BORDERS] ?: default.showKeyBorders,
            showKeyShadow = prefs[Keys.SHOW_KEY_SHADOW] ?: default.showKeyShadow,
            hapticEnabled = prefs[Keys.HAPTIC_ENABLED] ?: default.hapticEnabled,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: default.soundEnabled,
            keyPopupEnabled = prefs[Keys.KEY_POPUP_ENABLED] ?: default.keyPopupEnabled,
            autoCapsEnabled = prefs[Keys.AUTO_CAPS_ENABLED] ?: default.autoCapsEnabled,
            doubleSpacePeriodEnabled = prefs[Keys.DOUBLE_SPACE_PERIOD] ?: default.doubleSpacePeriodEnabled,
            recentEmojis = recentList,
            customGifFiles = customGifList
        )
    }

    suspend fun applyPreset(preset: KeyboardThemePreset) {
        appContext.keycraftDataStore.edit { prefs ->
            prefs[Keys.PRESET_ID] = preset.id
            prefs[Keys.BG_COLOR] = preset.bgColorHex
            prefs[Keys.BG_SECONDARY] = preset.bgSecondaryHex
            prefs[Keys.KEY_COLOR] = preset.keyColorHex
            prefs[Keys.SPECIAL_KEY_COLOR] = preset.specialKeyColorHex
            prefs[Keys.ACCENT_COLOR] = preset.accentColorHex
            prefs[Keys.KEY_TEXT_COLOR] = preset.keyTextColorHex
            prefs[Keys.ACCENT_TEXT_COLOR] = preset.accentTextColorHex
            prefs[Keys.BORDER_COLOR] = preset.borderColorHex
            prefs[Keys.BACKDROP_TYPE] = preset.backdropType.id
            prefs[Keys.FONT_STYLE] = preset.defaultFont.id
            prefs[Keys.SHOW_KEY_BORDERS] = preset.defaultShowBorders
            prefs[Keys.KEY_OPACITY] = preset.defaultKeyOpacity
            prefs.remove(Keys.CUSTOM_PHOTO_PATH)
        }
    }

    suspend fun updateColors(
        bgColorHex: Long? = null,
        keyColorHex: Long? = null,
        accentColorHex: Long? = null,
        keyTextColorHex: Long? = null,
        borderColorHex: Long? = null
    ) {
        appContext.keycraftDataStore.edit { prefs ->
            prefs[Keys.PRESET_ID] = "custom"
            bgColorHex?.let {
                prefs[Keys.BG_COLOR] = it
                prefs[Keys.BG_SECONDARY] = it
                if (prefs[Keys.BACKDROP_TYPE] != KeyboardBackdropType.CUSTOM_PHOTO.id) {
                    prefs[Keys.BACKDROP_TYPE] = KeyboardBackdropType.SOLID.id
                }
            }
            keyColorHex?.let { prefs[Keys.KEY_COLOR] = it }
            accentColorHex?.let {
                prefs[Keys.ACCENT_COLOR] = it
                // Pick readable accent text automatically based on luminance
                val r = ((it shr 16) and 0xFF) / 255.0
                val g = ((it shr 8) and 0xFF) / 255.0
                val b = (it and 0xFF) / 255.0
                val luma = 0.299 * r + 0.587 * g + 0.114 * b
                prefs[Keys.ACCENT_TEXT_COLOR] = if (luma > 0.55) 0xFF121626 else 0xFFFFFFFF
            }
            keyTextColorHex?.let { prefs[Keys.KEY_TEXT_COLOR] = it }
            borderColorHex?.let { prefs[Keys.BORDER_COLOR] = it }
        }
    }

    suspend fun updateFontStyle(style: KeyboardFontStyle) {
        appContext.keycraftDataStore.edit { it[Keys.FONT_STYLE] = style.id }
    }

    suspend fun updateCornerRadius(radiusDp: Float) {
        appContext.keycraftDataStore.edit { it[Keys.CORNER_RADIUS] = radiusDp.coerceIn(2f, 22f) }
    }

    suspend fun updateKeyOpacity(opacity: Float) {
        appContext.keycraftDataStore.edit { it[Keys.KEY_OPACITY] = opacity.coerceIn(0.35f, 1.0f) }
    }

    suspend fun updateHeightScale(scale: KeyboardHeightScale) {
        appContext.keycraftDataStore.edit { it[Keys.HEIGHT_SCALE] = scale.id }
    }

    suspend fun updateBooleanSetting(
        showNumberRow: Boolean? = null,
        showKeyBorders: Boolean? = null,
        showKeyShadow: Boolean? = null,
        hapticEnabled: Boolean? = null,
        soundEnabled: Boolean? = null,
        keyPopupEnabled: Boolean? = null,
        autoCapsEnabled: Boolean? = null,
        doubleSpacePeriodEnabled: Boolean? = null
    ) {
        appContext.keycraftDataStore.edit { prefs ->
            showNumberRow?.let { prefs[Keys.SHOW_NUMBER_ROW] = it }
            showKeyBorders?.let { prefs[Keys.SHOW_KEY_BORDERS] = it }
            showKeyShadow?.let { prefs[Keys.SHOW_KEY_SHADOW] = it }
            hapticEnabled?.let { prefs[Keys.HAPTIC_ENABLED] = it }
            soundEnabled?.let { prefs[Keys.SOUND_ENABLED] = it }
            keyPopupEnabled?.let { prefs[Keys.KEY_POPUP_ENABLED] = it }
            autoCapsEnabled?.let { prefs[Keys.AUTO_CAPS_ENABLED] = it }
            doubleSpacePeriodEnabled?.let { prefs[Keys.DOUBLE_SPACE_PERIOD] = it }
        }
    }

    suspend fun saveCustomBackdropPhoto(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val destFile = File(appContext.filesDir, "custom_kb_backdrop_${System.currentTimeMillis()}.jpg")
            // Clean previous custom backdrops
            appContext.filesDir.listFiles { f -> f.name.startsWith("custom_kb_backdrop_") }
                ?.forEach { it.delete() }
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext false

            appContext.keycraftDataStore.edit { prefs ->
                prefs[Keys.CUSTOM_PHOTO_PATH] = destFile.absolutePath
                prefs[Keys.BACKDROP_TYPE] = KeyboardBackdropType.CUSTOM_PHOTO.id
                prefs[Keys.KEY_OPACITY] = 0.72f
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun clearCustomBackdropPhoto() {
        appContext.keycraftDataStore.edit { prefs ->
            val currentPreset = PresetKeyboardThemes.firstOrNull { it.id == prefs[Keys.PRESET_ID] }
                ?: PresetKeyboardThemes.first()
            prefs.remove(Keys.CUSTOM_PHOTO_PATH)
            prefs[Keys.BACKDROP_TYPE] = currentPreset.backdropType.id
            prefs[Keys.KEY_OPACITY] = currentPreset.defaultKeyOpacity
        }
    }

    suspend fun recordRecentEmoji(emoji: String) {
        appContext.keycraftDataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_EMOJIS]?.split("|")?.filter { it.isNotBlank() }
                ?: KeyboardSettings().recentEmojis
            val updated = (listOf(emoji) + current.filter { it != emoji }).take(24)
            prefs[Keys.RECENT_EMOJIS] = updated.joinToString("|")
        }
    }

    suspend fun addCustomGifFile(fileName: String) {
        appContext.keycraftDataStore.edit { prefs ->
            val current = prefs[Keys.CUSTOM_GIF_FILES]?.split("|")?.filter { it.isNotBlank() }
                ?: emptyList()
            val updated = (listOf(fileName) + current.filter { it != fileName }).take(20)
            prefs[Keys.CUSTOM_GIF_FILES] = updated.joinToString("|")
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: KeyboardSettingsRepository? = null

        fun getInstance(context: Context): KeyboardSettingsRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: KeyboardSettingsRepository(context.applicationContext).also {
                    INSTANCE = it
                }
            }
        }
    }
}

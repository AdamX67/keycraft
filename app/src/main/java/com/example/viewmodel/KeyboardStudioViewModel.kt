package com.example.viewmodel

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GifItem
import com.example.data.GifRepository
import com.example.data.KeyboardSettingsRepository
import com.example.ime.KeyCraftImeService
import com.example.model.KeyboardFontStyle
import com.example.model.KeyboardHeightScale
import com.example.model.KeyboardSettings
import com.example.model.KeyboardThemePreset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ImeActivationStatus(
    val isEnabledInSettings: Boolean = false,
    val isSelectedAsDefault: Boolean = false,
    val hasMicPermission: Boolean = false
) {
    val allReady: Boolean
        get() = isEnabledInSettings && isSelectedAsDefault && hasMicPermission
}

enum class ColorTarget(val label: String) {
    BACKGROUND("Deck Bg"),
    KEY("Keycaps"),
    ACCENT("Accent"),
    TEXT("Text"),
    BORDER("Border")
}

class KeyboardStudioViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = KeyboardSettingsRepository.getInstance(application)

    val settings: StateFlow<KeyboardSettings> = repo.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = KeyboardSettings()
    )

    private val _gifs = MutableStateFlow<List<GifItem>>(emptyList())
    val gifs: StateFlow<List<GifItem>> = _gifs.asStateFlow()

    private val _imeStatus = MutableStateFlow(ImeActivationStatus())
    val imeStatus: StateFlow<ImeActivationStatus> = _imeStatus.asStateFlow()

    private val _uiMessage = MutableStateFlow<String?>(null)
    val uiMessage: StateFlow<String?> = _uiMessage.asStateFlow()

    init {
        viewModelScope.launch {
            settings.collect { current ->
                _gifs.value = GifRepository.loadGifs(getApplication(), current.customGifFiles)
            }
        }
        refreshSystemStatus()
    }

    fun refreshSystemStatus() {
        val ctx = getApplication<Application>()
        val imm = ctx.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val pkg = ctx.packageName
        val serviceName = KeyCraftImeService::class.java.name

        val enabled = imm?.enabledInputMethodList?.any {
            it.packageName == pkg || it.serviceName == serviceName
        } == true

        val defaultIme = try {
            Settings.Secure.getString(ctx.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        } catch (_: Exception) {
            null
        }
        val selected = defaultIme?.contains(pkg) == true || defaultIme?.contains("KeyCraftImeService") == true

        val micGranted = ContextCompat.checkSelfPermission(
            ctx,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        _imeStatus.value = ImeActivationStatus(
            isEnabledInSettings = enabled,
            isSelectedAsDefault = selected,
            hasMicPermission = micGranted
        )
    }

    fun clearUiMessage() {
        _uiMessage.value = null
    }

    fun applyPreset(preset: KeyboardThemePreset) {
        viewModelScope.launch {
            repo.applyPreset(preset)
        }
    }

    fun updateColor(target: ColorTarget, hex: Long) {
        viewModelScope.launch {
            when (target) {
                ColorTarget.BACKGROUND -> repo.updateColors(bgColorHex = hex)
                ColorTarget.KEY -> repo.updateColors(keyColorHex = hex)
                ColorTarget.ACCENT -> repo.updateColors(accentColorHex = hex)
                ColorTarget.TEXT -> repo.updateColors(keyTextColorHex = hex)
                ColorTarget.BORDER -> repo.updateColors(borderColorHex = hex)
            }
        }
    }

    fun updateFont(style: KeyboardFontStyle) {
        viewModelScope.launch { repo.updateFontStyle(style) }
    }

    fun updateCornerRadius(radiusDp: Float) {
        viewModelScope.launch { repo.updateCornerRadius(radiusDp) }
    }

    fun updateKeyOpacity(opacity: Float) {
        viewModelScope.launch { repo.updateKeyOpacity(opacity) }
    }

    fun updateHeightScale(scale: KeyboardHeightScale) {
        viewModelScope.launch { repo.updateHeightScale(scale) }
    }

    fun updateShowNumberRow(enabled: Boolean) {
        viewModelScope.launch { repo.updateBooleanSetting(showNumberRow = enabled) }
    }

    fun updateShowKeyBorders(enabled: Boolean) {
        viewModelScope.launch { repo.updateBooleanSetting(showKeyBorders = enabled) }
    }

    fun updateShowKeyShadow(enabled: Boolean) {
        viewModelScope.launch { repo.updateBooleanSetting(showKeyShadow = enabled) }
    }

    fun updateHapticEnabled(enabled: Boolean) {
        viewModelScope.launch { repo.updateBooleanSetting(hapticEnabled = enabled) }
    }

    fun updateSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { repo.updateBooleanSetting(soundEnabled = enabled) }
    }

    fun updateKeyPopupEnabled(enabled: Boolean) {
        viewModelScope.launch { repo.updateBooleanSetting(keyPopupEnabled = enabled) }
    }

    fun updateAutoCapsEnabled(enabled: Boolean) {
        viewModelScope.launch { repo.updateBooleanSetting(autoCapsEnabled = enabled) }
    }

    fun updateDoubleSpacePeriod(enabled: Boolean) {
        viewModelScope.launch { repo.updateBooleanSetting(doubleSpacePeriodEnabled = enabled) }
    }

    fun saveBackdropPhoto(uri: Uri) {
        viewModelScope.launch {
            val ok = repo.saveCustomBackdropPhoto(uri)
            _uiMessage.value = if (ok) "Custom photo backdrop applied!" else "Couldn't load photo"
        }
    }

    fun clearBackdropPhoto() {
        viewModelScope.launch {
            repo.clearCustomBackdropPhoto()
        }
    }

    fun importCustomGif(uri: Uri) {
        viewModelScope.launch {
            val name = GifRepository.importCustomGif(getApplication(), uri)
            if (name != null) {
                repo.addCustomGifFile(name)
                _uiMessage.value = "GIF added to your keyboard!"
            } else {
                _uiMessage.value = "Failed to import GIF"
            }
        }
    }

    fun recordEmoji(emoji: String) {
        viewModelScope.launch {
            repo.recordRecentEmoji(emoji)
        }
    }

    fun openSystemImeSettings() {
        val ctx = getApplication<Application>()
        val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        ctx.startActivity(intent)
    }

    fun showSystemImePicker() {
        val ctx = getApplication<Application>()
        val imm = ctx.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showInputMethodPicker()
    }
}

package com.example.ime

import android.content.ClipDescription
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.R
import com.example.data.GifItem
import com.example.data.GifRepository
import com.example.data.KeyboardSettingsRepository
import com.example.model.KeyboardSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.BreakIterator

class KeyCraftImeService :
    InputMethodService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    override val viewModelStore = ViewModelStore()

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var settingsRepo: KeyboardSettingsRepository
    private lateinit var voiceManager: VoiceDictationManager

    private var activePanel by mutableStateOf(KeyboardPanel.KEYS)
    private var currentImeAction by mutableIntStateOf(EditorInfo.IME_ACTION_UNSPECIFIED)
    private var autoCapSuggested by mutableStateOf(false)
    private var gifSupportedByTarget by mutableStateOf(false)
    private var statusBanner by mutableStateOf<String?>(null)
    private var availableGifs by mutableStateOf<List<GifItem>>(emptyList())

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)

        settingsRepo = KeyboardSettingsRepository.getInstance(applicationContext)
        voiceManager = VoiceDictationManager(
            context = this,
            onPartialResult = { partial ->
                currentInputConnection?.setComposingText(partial, 1)
            },
            onFinalResult = { finalText ->
                currentInputConnection?.let { ic ->
                    ic.commitText("$finalText ", 1)
                    refreshAutoCaps()
                }
            }
        )
    }

    override fun onCreateInputView(): View {
        val decorView = window?.window?.decorView
        decorView?.setViewTreeLifecycleOwner(this)
        decorView?.setViewTreeViewModelStoreOwner(this)
        decorView?.setViewTreeSavedStateRegistryOwner(this)

        return ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val settings by settingsRepo.settingsFlow.collectAsState(initial = KeyboardSettings())
                val voiceState by voiceManager.state.collectAsState()

                LaunchedEffect(settings.customGifFiles) {
                    availableGifs = GifRepository.loadGifs(applicationContext, settings.customGifFiles)
                }

                LaunchedEffect(statusBanner) {
                    if (statusBanner != null) {
                        delay(2600L)
                        statusBanner = null
                    }
                }

                KeyboardDeck(
                    settings = settings,
                    gifs = availableGifs,
                    voiceState = voiceState,
                    activePanel = activePanel,
                    onPanelChange = { activePanel = it },
                    imeAction = currentImeAction,
                    autoCapSuggested = autoCapSuggested,
                    showImeSwitcher = shouldOfferSwitchingToNextInputMethodCompat(),
                    statusBanner = statusBanner,
                    isPreviewMode = false,
                    applyBottomNavPadding = true,
                    onCommitText = { text ->
                        currentInputConnection?.let { ic ->
                            ic.commitText(text, 1)
                            refreshAutoCaps()
                        }
                    },
                    onBackspace = {
                        currentInputConnection?.let { ic ->
                            deleteLastGrapheme(ic)
                            refreshAutoCaps()
                        }
                    },
                    onEnter = {
                        handleEnterKey()
                    },
                    onEmojiClick = { emoji ->
                        currentInputConnection?.commitText(emoji, 1)
                        serviceScope.launch {
                            settingsRepo.recordRecentEmoji(emoji)
                        }
                    },
                    onGifClick = { gif ->
                        commitGifToTarget(gif)
                    },
                    onStartVoice = {
                        voiceManager.startListening()
                    },
                    onStopVoice = {
                        voiceManager.stopListening()
                    },
                    onRequestMicPermission = {
                        val intent = Intent(this@KeyCraftImeService, MainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            putExtra(MainActivity.EXTRA_REQUEST_MIC_PERMISSION, true)
                        }
                        startActivity(intent)
                    },
                    onSwitchIme = {
                        val switched = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            switchToNextInputMethod(false)
                        } else {
                            false
                        }
                        if (!switched) {
                            val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
                            imm?.showInputMethodPicker()
                        }
                    },
                    onOpenStudio = {
                        val intent = Intent(this@KeyCraftImeService, MainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        startActivity(intent)
                    }
                )
            }
        }
    }

    override fun onStartInputView(editorInfo: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(editorInfo, restarting)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        currentImeAction = (editorInfo?.imeOptions ?: 0) and EditorInfo.IME_MASK_ACTION
        val mimeTypes = editorInfo?.let { EditorInfoCompat.getContentMimeTypes(it) } ?: emptyArray()
        gifSupportedByTarget = mimeTypes.any {
            ClipDescription.compareMimeTypes(it, "image/gif") ||
                ClipDescription.compareMimeTypes(it, "image/*")
        }
        voiceManager.refreshPermissionState()
        refreshAutoCaps(editorInfo)
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int
    ) {
        super.onUpdateSelection(
            oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd
        )
        refreshAutoCaps()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        voiceManager.cancelAndReset()
        activePanel = KeyboardPanel.KEYS
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
    }

    override fun onDestroy() {
        voiceManager.cancelAndReset()
        serviceScope.cancel()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        viewModelStore.clear()
        super.onDestroy()
    }

    private fun shouldOfferSwitchingToNextInputMethodCompat(): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                shouldOfferSwitchingToNextInputMethod()
            } else {
                true
            }
        } catch (_: Exception) {
            true
        }
    }

    private fun refreshAutoCaps(editorInfo: EditorInfo? = currentInputEditorInfo) {
        val ic = currentInputConnection ?: return
        val info = editorInfo ?: return
        if (info.inputType == InputType.TYPE_NULL) {
            autoCapSuggested = false
            return
        }
        val capsMode = ic.getCursorCapsMode(info.inputType)
        autoCapSuggested = capsMode != 0
    }

    private fun deleteLastGrapheme(ic: InputConnection) {
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
            return
        }
        val before = ic.getTextBeforeCursor(16, 0)?.toString()
        if (before.isNullOrEmpty()) {
            ic.deleteSurroundingText(1, 0)
            return
        }
        val iterator = BreakIterator.getCharacterInstance()
        iterator.setText(before)
        val end = iterator.last()
        val start = iterator.previous()
        val deleteCount = if (start != BreakIterator.DONE && end > start) end - start else 1
        ic.deleteSurroundingText(deleteCount, 0)
    }

    private fun handleEnterKey() {
        val ic = currentInputConnection ?: return
        val info = currentInputEditorInfo
        val action = currentImeAction
        val isMultiLine = info != null && (info.inputType and InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0

        if (!isMultiLine && action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
            ic.performEditorAction(action)
        } else if (isMultiLine && action == EditorInfo.IME_ACTION_SEND) {
            ic.performEditorAction(action)
        } else {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        }
        refreshAutoCaps()
    }

    private fun commitGifToTarget(gifItem: GifItem) {
        val ic = currentInputConnection ?: return
        val editorInfo = currentInputEditorInfo ?: return

        if (!gifSupportedByTarget) {
            statusBanner = getString(R.string.gif_unsupported_toast)
            return
        }

        ic.finishComposingText()
        val contentUri = GifRepository.getContentUri(this, gifItem)
        val inputContentInfo = InputContentInfoCompat(
            contentUri,
            ClipDescription(gifItem.title, arrayOf("image/gif")),
            null
        )
        var flags = 0
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
            flags = flags or InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION
        }
        val ok = InputConnectionCompat.commitContent(ic, editorInfo, inputContentInfo, flags, null)
        statusBanner = if (ok) {
            getString(R.string.gif_sent_toast)
        } else {
            getString(R.string.gif_unsupported_toast)
        }
    }
}

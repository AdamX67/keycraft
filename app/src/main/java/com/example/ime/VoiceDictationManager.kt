package com.example.ime

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

sealed interface VoiceDictationState {
    data object Idle : VoiceDictationState
    data object PermissionRequired : VoiceDictationState
    data object Unavailable : VoiceDictationState
    data class Listening(
        val partialText: String = "",
        val rmsDb: Float = 0f
    ) : VoiceDictationState
    data class Error(val message: String) : VoiceDictationState
}

class VoiceDictationManager(
    private val context: Context,
    private val onPartialResult: (String) -> Unit,
    private val onFinalResult: (String) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null

    private val _state = MutableStateFlow<VoiceDictationState>(VoiceDictationState.Idle)
    val state: StateFlow<VoiceDictationState> = _state.asStateFlow()

    fun hasRecordAudioPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun startListening() {
        mainHandler.post {
            if (!hasRecordAudioPermission()) {
                _state.value = VoiceDictationState.PermissionRequired
                return@post
            }
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                _state.value = VoiceDictationState.Unavailable
                return@post
            }

            try {
                speechRecognizer?.destroy()
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                    setRecognitionListener(createListener())
                }
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                    )
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                _state.value = VoiceDictationState.Listening(partialText = "", rmsDb = 0f)
                speechRecognizer?.startListening(intent)
            } catch (e: Exception) {
                _state.value = VoiceDictationState.Error(
                    e.localizedMessage ?: "Unable to start speech recognizer"
                )
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
            } catch (_: Exception) {
            }
            if (_state.value is VoiceDictationState.Listening) {
                _state.value = VoiceDictationState.Idle
            }
        }
    }

    fun cancelAndReset() {
        mainHandler.post {
            try {
                speechRecognizer?.cancel()
                speechRecognizer?.destroy()
            } catch (_: Exception) {
            }
            speechRecognizer = null
            _state.value = VoiceDictationState.Idle
        }
    }

    fun refreshPermissionState() {
        if (!hasRecordAudioPermission()) {
            _state.value = VoiceDictationState.PermissionRequired
        } else if (_state.value is VoiceDictationState.PermissionRequired) {
            _state.value = VoiceDictationState.Idle
        }
    }

    private fun createListener() = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _state.value = VoiceDictationState.Listening(partialText = "", rmsDb = 0f)
        }

        override fun onBeginningOfSpeech() = Unit

        override fun onRmsChanged(rmsdB: Float) {
            val current = _state.value
            if (current is VoiceDictationState.Listening) {
                _state.value = current.copy(rmsDb = rmsdB)
            }
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() = Unit

        override fun onError(error: Int) {
            val message = when (error) {
                SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                SpeechRecognizer.ERROR_CLIENT -> "Speech client error"
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                    _state.value = VoiceDictationState.PermissionRequired
                    return
                }
                SpeechRecognizer.ERROR_NETWORK,
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network unavailable for voice"
                SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected — tap mic to retry"
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognizer busy — try again"
                SpeechRecognizer.ERROR_SERVER -> "Speech service error"
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Timed out waiting for speech"
                else -> "Voice recognition unavailable ($error)"
            }
            _state.value = VoiceDictationState.Error(message)
        }

        override fun onResults(results: Bundle?) {
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val text = matches?.firstOrNull()?.trim().orEmpty()
            if (text.isNotEmpty()) {
                onFinalResult(text)
            }
            _state.value = VoiceDictationState.Idle
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val text = matches?.firstOrNull()?.trim().orEmpty()
            if (text.isNotEmpty()) {
                val current = _state.value
                if (current is VoiceDictationState.Listening) {
                    _state.value = current.copy(partialText = text)
                }
                onPartialResult(text)
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }
}

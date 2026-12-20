package com.example.ui.screens

import android.content.Context
import android.net.Uri
import android.text.Editable
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.ViewCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ime.KeyboardDeck
import com.example.ime.KeyboardPanel
import com.example.ime.VoiceDictationManager
import com.example.ui.components.AnimatedGifImage
import com.example.viewmodel.KeyboardStudioViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

sealed interface PlaygroundMessage {
    val id: Long
    val isUser: Boolean

    data class TextMessage(
        override val id: Long,
        override val isUser: Boolean,
        val text: String
    ) : PlaygroundMessage

    data class GifMessage(
        override val id: Long,
        override val isUser: Boolean,
        val model: Any,
        val caption: String
    ) : PlaygroundMessage
}

@Composable
fun PlaygroundScreen(
    viewModel: KeyboardStudioViewModel,
    onRequestMicPermission: () -> Unit,
    onImportCustomGif: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val gifs by viewModel.gifs.collectAsStateWithLifecycle()

    var useSystemIme by remember { mutableStateOf(false) }
    var activePanel by remember { mutableStateOf(KeyboardPanel.KEYS) }
    var composerText by remember { mutableStateOf("") }
    var composingVoice by remember { mutableStateOf("") }
    var editTextRef by remember { mutableStateOf<EditText?>(null) }

    val messages = remember {
        mutableStateListOf<PlaygroundMessage>(
            PlaygroundMessage.TextMessage(
                id = 1L,
                isUser = false,
                text = "Welcome to the KeyCraft Sandbox! Type below, send emojis, tap GIFs, or test live voice typing."
            )
        )
    }

    val listState = rememberLazyListState()

    val voiceManager = remember(context) {
        VoiceDictationManager(
            context = context,
            onPartialResult = { partial -> composingVoice = partial },
            onFinalResult = { finalText ->
                composingVoice = ""
                composerText = "$composerText$finalText "
            }
        )
    }

    DisposableEffect(voiceManager) {
        onDispose { voiceManager.cancelAndReset() }
    }

    val voiceState by voiceManager.state.collectAsStateWithLifecycle()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    fun sendCurrentText() {
        val trimmed = composerText.trim()
        if (trimmed.isEmpty()) return
        messages.add(
            PlaygroundMessage.TextMessage(
                id = System.nanoTime(),
                isUser = true,
                text = trimmed
            )
        )
        composerText = ""
        composingVoice = ""
        if (useSystemIme) {
            editTextRef?.setText("")
        }
    }

    fun sendReceivedGifUri(uri: Uri) {
        scope.launch {
            val cachedFile = withContext(Dispatchers.IO) {
                try {
                    val dir = File(context.cacheDir, "received_gifs").apply { mkdirs() }
                    val out = File(dir, "recv_${System.currentTimeMillis()}.gif")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        out.outputStream().use { output -> input.copyTo(output) }
                    }
                    if (out.exists() && out.length() > 0) out else uri
                } catch (_: Exception) {
                    uri
                }
            }
            messages.add(
                PlaygroundMessage.GifMessage(
                    id = System.nanoTime(),
                    isUser = true,
                    model = cachedFile,
                    caption = "GIF via System Keyboard"
                )
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header + Mode Switcher
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.playground_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.playground_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = {
                        messages.clear()
                        messages.add(
                            PlaygroundMessage.TextMessage(
                                id = System.nanoTime(),
                                isUser = false,
                                text = "Chat cleared. Try typing, emojis, GIFs, or voice!"
                            )
                        )
                    },
                    modifier = Modifier.testTag("playground_clear_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = stringResource(R.string.playground_clear),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Built-in Deck vs System IME Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = {
                        useSystemIme = false
                        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                        editTextRef?.let { imm?.hideSoftInputFromWindow(it.windowToken, 0) }
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (!useSystemIme) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("mode_builtin_deck")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Keyboard,
                            contentDescription = null,
                            tint = if (!useSystemIme) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.playground_use_preview_kb),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (!useSystemIme) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    onClick = {
                        useSystemIme = true
                        voiceManager.cancelAndReset()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (useSystemIme) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("mode_system_ime")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            tint = if (useSystemIme) {
                                MaterialTheme.colorScheme.onSecondary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.playground_use_system_kb),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (useSystemIme) {
                                MaterialTheme.colorScheme.onSecondary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Chat Stream
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = if (msg.isUser) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    when (msg) {
                        is PlaygroundMessage.TextMessage -> {
                            Surface(
                                shape = RoundedCornerShape(
                                    topStart = 18.dp,
                                    topEnd = 18.dp,
                                    bottomStart = if (msg.isUser) 18.dp else 4.dp,
                                    bottomEnd = if (msg.isUser) 4.dp else 18.dp
                                ),
                                color = if (msg.isUser) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                modifier = Modifier.widthIn(max = 290.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (!msg.isUser) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (msg.isUser) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                            }
                        }

                        is PlaygroundMessage.GifMessage -> {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.widthIn(max = 220.dp)
                            ) {
                                Column {
                                    AnimatedGifImage(
                                        model = msg.model,
                                        contentDescription = msg.caption,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(145.dp),
                                        contentScale = ContentScale.Crop
                                    )
                                    Text(
                                        text = msg.caption,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Composer Strip
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (useSystemIme) {
                    val textColor = MaterialTheme.colorScheme.onSurface.toArgb()
                    val hintColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
                    val hintText = stringResource(R.string.playground_input_hint)
                    AndroidView(
                        factory = { ctx ->
                            EditText(ctx).apply {
                                hint = hintText
                                setTextColor(textColor)
                                setHintTextColor(hintColor)
                                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                                background = null
                                gravity = Gravity.CENTER_VERTICAL
                                imeOptions = EditorInfo.IME_ACTION_SEND
                                setOnEditorActionListener { _, actionId, _ ->
                                    if (actionId == EditorInfo.IME_ACTION_SEND) {
                                        sendCurrentText()
                                        true
                                    } else {
                                        false
                                    }
                                }
                                addTextChangedListener(object : TextWatcher {
                                    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                                    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                                        val next = s?.toString().orEmpty()
                                        if (next != composerText) {
                                            composerText = next
                                        }
                                    }
                                    override fun afterTextChanged(s: Editable?) = Unit
                                })
                                ViewCompat.setOnReceiveContentListener(
                                    this,
                                    arrayOf("image/*", "image/gif")
                                ) { _, payload ->
                                    val split = payload.partition { item -> item.uri != null }
                                    val uriContent = split.first
                                    val remaining = split.second
                                    if (uriContent != null) {
                                        for (i in 0 until uriContent.clip.itemCount) {
                                            val uri = uriContent.clip.getItemAt(i).uri
                                            if (uri != null) {
                                                sendReceivedGifUri(uri)
                                            }
                                        }
                                    }
                                    remaining
                                }
                                editTextRef = this
                            }
                        },
                        update = { et ->
                            if (et.text.toString() != composerText) {
                                et.setText(composerText)
                                et.setSelection(composerText.length)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp)
                            .testTag("playground_system_edittext")
                    )
                } else {
                    val displayed = if (composingVoice.isNotEmpty()) {
                        "$composerText$composingVoice"
                    } else {
                        composerText
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = displayed.ifEmpty { stringResource(R.string.playground_input_hint) },
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (displayed.isEmpty()) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }

                IconButton(
                    onClick = { sendCurrentText() },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (composerText.isNotBlank()) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        )
                        .testTag("playground_send_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(R.string.playground_send),
                        tint = if (composerText.isNotBlank()) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Built-in KeyCraft Deck when not using System IME
        if (!useSystemIme) {
            KeyboardDeck(
                settings = settings,
                gifs = gifs,
                voiceState = voiceState,
                activePanel = activePanel,
                onPanelChange = { activePanel = it },
                imeAction = EditorInfo.IME_ACTION_SEND,
                autoCapSuggested = composerText.isEmpty() || composerText.endsWith(". "),
                showImeSwitcher = false,
                isPreviewMode = true,
                applyBottomNavPadding = false,
                onCommitText = { text -> composerText += text },
                onBackspace = {
                    if (composerText.isNotEmpty()) {
                        val cp = Character.codePointBefore(composerText, composerText.length)
                        composerText = composerText.dropLast(Character.charCount(cp))
                    }
                },
                onEnter = { sendCurrentText() },
                onEmojiClick = { emoji ->
                    composerText += emoji
                    viewModel.recordEmoji(emoji)
                },
                onGifClick = { gif ->
                    messages.add(
                        PlaygroundMessage.GifMessage(
                            id = System.nanoTime(),
                            isUser = true,
                            model = gif.file,
                            caption = gif.title
                        )
                    )
                },
                onStartVoice = { voiceManager.startListening() },
                onStopVoice = { voiceManager.stopListening() },
                onRequestMicPermission = onRequestMicPermission,
                onImportGifClick = onImportCustomGif
            )
        }
    }
}

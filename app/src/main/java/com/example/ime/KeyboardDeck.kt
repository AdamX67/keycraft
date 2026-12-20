package com.example.ime

import android.content.Context
import android.media.AudioManager
import android.view.HapticFeedbackConstants
import android.view.inputmethod.EditorInfo
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.GifBox
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.KeyboardCapslock
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SpaceBar
import androidx.compose.material.icons.rounded.TrendingFlat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.EmojiCatalog
import com.example.data.GifItem
import com.example.model.KeyboardBackdropType
import com.example.model.KeyboardSettings
import com.example.ui.components.AnimatedGifImage
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.abs

enum class KeyboardPanel {
    KEYS,
    EMOJI,
    GIF,
    VOICE
}

enum class ShiftMode {
    OFF,
    ONCE,
    CAPS_LOCK
}

enum class SymbolPage {
    LETTERS,
    SYMBOLS_1,
    SYMBOLS_2
}

private val NumberRow = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
private val QwertyRow1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
private val QwertyRow2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
private val QwertyRow3 = listOf("z", "x", "c", "v", "b", "n", "m")

private val Sym1Row1 = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
private val Sym1Row2 = listOf("@", "#", "$", "_", "&", "-", "+", "(", ")", "/")
private val Sym1Row3 = listOf("*", "\"", "'", ":", ";", "!", "?")

private val Sym2Row1 = listOf("~", "`", "|", "•", "√", "π", "÷", "×", "§", "Δ")
private val Sym2Row2 = listOf("£", "€", "¥", "^", "°", "=", "{", "}", "\\", "%")
private val Sym2Row3 = listOf("©", "®", "™", "✓", "[", "]", "<", ">")

@Composable
fun KeyboardDeck(
    settings: KeyboardSettings,
    gifs: List<GifItem>,
    voiceState: VoiceDictationState,
    activePanel: KeyboardPanel,
    onPanelChange: (KeyboardPanel) -> Unit,
    imeAction: Int = EditorInfo.IME_ACTION_UNSPECIFIED,
    autoCapSuggested: Boolean = false,
    showImeSwitcher: Boolean = false,
    statusBanner: String? = null,
    isPreviewMode: Boolean = false,
    applyBottomNavPadding: Boolean = true,
    onCommitText: (String) -> Unit,
    onBackspace: () -> Unit,
    onEnter: () -> Unit,
    onEmojiClick: (String) -> Unit,
    onGifClick: (GifItem) -> Unit,
    onStartVoice: () -> Unit,
    onStopVoice: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onSwitchIme: () -> Unit = {},
    onOpenStudio: (() -> Unit)? = null,
    onImportGifClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    var symbolPage by remember { mutableStateOf(SymbolPage.LETTERS) }
    var shiftMode by remember { mutableStateOf(if (settings.autoCapsEnabled && autoCapSuggested) ShiftMode.ONCE else ShiftMode.OFF) }
    var lastShiftTapMs by remember { mutableLongStateOf(0L) }
    var lastSpaceTapMs by remember { mutableLongStateOf(0L) }
    var activePopupLabel by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(autoCapSuggested, settings.autoCapsEnabled) {
        if (settings.autoCapsEnabled && autoCapSuggested && shiftMode == ShiftMode.OFF) {
            shiftMode = ShiftMode.ONCE
        }
    }

    fun triggerFeedback(isSpecial: Boolean = false) {
        if (settings.hapticEnabled) {
            val flag = if (isSpecial) HapticFeedbackConstants.VIRTUAL_KEY else HapticFeedbackConstants.KEYBOARD_TAP
            view.performHapticFeedback(flag)
        }
        if (settings.soundEnabled) {
            val effect = if (isSpecial) AudioManager.FX_KEYPRESS_STANDARD else AudioManager.FX_KEY_CLICK
            audioManager?.playSoundEffect(effect, 0.45f)
        }
    }

    fun handleCharCommit(raw: String) {
        triggerFeedback()
        val output = if (symbolPage == SymbolPage.LETTERS && shiftMode != ShiftMode.OFF) {
            raw.uppercase()
        } else {
            raw
        }
        onCommitText(output)
        if (symbolPage == SymbolPage.LETTERS && shiftMode == ShiftMode.ONCE) {
            shiftMode = ShiftMode.OFF
        }
    }

    val fontFamily = remember(settings.fontStyle) { settings.fontStyle.toFontFamily() }
    val keyCorner = settings.cornerRadiusDp.dp
    val rowHeight = settings.heightScale.rowHeightDp.dp

    val containerModifier = modifier
        .fillMaxWidth()
        .then(if (applyBottomNavPadding) Modifier.navigationBarsPadding() else Modifier)

    Box(modifier = containerModifier) {
        // Backdrop Layer
        KeyboardBackdropLayer(
            settings = settings,
            modifier = Modifier.matchParentSize()
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp)
        ) {
            // Top Utility & Mode Strip
            KeyboardUtilityBar(
                settings = settings,
                activePanel = activePanel,
                showImeSwitcher = showImeSwitcher,
                onPanelChange = { target ->
                    triggerFeedback(isSpecial = true)
                    if (target == KeyboardPanel.VOICE) {
                        onPanelChange(KeyboardPanel.VOICE)
                        onStartVoice()
                    } else {
                        if (activePanel == KeyboardPanel.VOICE) {
                            onStopVoice()
                        }
                        onPanelChange(target)
                    }
                },
                onQuickEmoji = { emoji ->
                    triggerFeedback()
                    onEmojiClick(emoji)
                },
                onSwitchIme = {
                    triggerFeedback(isSpecial = true)
                    onSwitchIme()
                },
                onOpenStudio = onOpenStudio?.let { open ->
                    {
                        triggerFeedback(isSpecial = true)
                        open()
                    }
                }
            )

            AnimatedVisibility(
                visible = !statusBanner.isNullOrBlank(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(settings.accentColor.copy(alpha = 0.9f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = statusBanner.orEmpty(),
                        color = settings.accentTextColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            when (activePanel) {
                KeyboardPanel.KEYS -> {
                    KeysPanel(
                        settings = settings,
                        fontFamily = fontFamily,
                        keyCorner = keyCorner,
                        rowHeight = rowHeight,
                        symbolPage = symbolPage,
                        shiftMode = shiftMode,
                        imeAction = imeAction,
                        activePopupLabel = activePopupLabel,
                        onPopupChange = { activePopupLabel = it },
                        onKeyCommit = { handleCharCommit(it) },
                        onShiftTap = {
                            triggerFeedback(isSpecial = true)
                            val now = System.currentTimeMillis()
                            shiftMode = when {
                                shiftMode == ShiftMode.CAPS_LOCK -> ShiftMode.OFF
                                shiftMode == ShiftMode.ONCE && (now - lastShiftTapMs) < 350L -> ShiftMode.CAPS_LOCK
                                shiftMode == ShiftMode.ONCE -> ShiftMode.OFF
                                else -> ShiftMode.ONCE
                            }
                            lastShiftTapMs = now
                        },
                        onSymbolToggle = {
                            triggerFeedback(isSpecial = true)
                            symbolPage = when (symbolPage) {
                                SymbolPage.LETTERS -> SymbolPage.SYMBOLS_1
                                SymbolPage.SYMBOLS_1, SymbolPage.SYMBOLS_2 -> SymbolPage.LETTERS
                            }
                        },
                        onSymbolSecondaryToggle = {
                            triggerFeedback(isSpecial = true)
                            symbolPage = if (symbolPage == SymbolPage.SYMBOLS_1) {
                                SymbolPage.SYMBOLS_2
                            } else {
                                SymbolPage.SYMBOLS_1
                            }
                        },
                        onBackspacePress = {
                            triggerFeedback(isSpecial = true)
                            onBackspace()
                        },
                        onSpaceTap = {
                            triggerFeedback()
                            val now = System.currentTimeMillis()
                            if (settings.doubleSpacePeriodEnabled && (now - lastSpaceTapMs) < 320L) {
                                onBackspace()
                                onCommitText(". ")
                                lastSpaceTapMs = 0L
                            } else {
                                onCommitText(" ")
                                lastSpaceTapMs = now
                            }
                        },
                        onSpaceLongPress = {
                            if (showImeSwitcher) {
                                triggerFeedback(isSpecial = true)
                                onSwitchIme()
                            }
                        },
                        onEnterTap = {
                            triggerFeedback(isSpecial = true)
                            onEnter()
                        },
                        onEmojiButtonTap = {
                            triggerFeedback(isSpecial = true)
                            onPanelChange(KeyboardPanel.EMOJI)
                        }
                    )
                }

                KeyboardPanel.EMOJI -> {
                    val panelHeight = if (settings.showNumberRow) {
                        rowHeight * 5 + 24.dp
                    } else {
                        rowHeight * 4 + 18.dp
                    }
                    EmojiDrawerPanel(
                        settings = settings,
                        panelHeight = panelHeight,
                        onEmojiSelected = { emoji ->
                            triggerFeedback()
                            onEmojiClick(emoji)
                        },
                        onBackspace = {
                            triggerFeedback(isSpecial = true)
                            onBackspace()
                        },
                        onBackToKeys = {
                            triggerFeedback(isSpecial = true)
                            onPanelChange(KeyboardPanel.KEYS)
                        }
                    )
                }

                KeyboardPanel.GIF -> {
                    val panelHeight = if (settings.showNumberRow) {
                        rowHeight * 5 + 24.dp
                    } else {
                        rowHeight * 4 + 18.dp
                    }
                    GifDrawerPanel(
                        settings = settings,
                        gifs = gifs,
                        panelHeight = panelHeight,
                        isPreviewMode = isPreviewMode,
                        onGifSelected = { gif ->
                            triggerFeedback(isSpecial = true)
                            onGifClick(gif)
                        },
                        onImportGifClick = onImportGifClick,
                        onBackToKeys = {
                            triggerFeedback(isSpecial = true)
                            onPanelChange(KeyboardPanel.KEYS)
                        }
                    )
                }

                KeyboardPanel.VOICE -> {
                    val panelHeight = if (settings.showNumberRow) {
                        rowHeight * 5 + 24.dp
                    } else {
                        rowHeight * 4 + 18.dp
                    }
                    VoiceDrawerPanel(
                        settings = settings,
                        voiceState = voiceState,
                        panelHeight = panelHeight,
                        onStartVoice = {
                            triggerFeedback(isSpecial = true)
                            onStartVoice()
                        },
                        onStopVoice = {
                            triggerFeedback(isSpecial = true)
                            onStopVoice()
                        },
                        onRequestMicPermission = onRequestMicPermission,
                        onCommitPunctuation = { p ->
                            triggerFeedback()
                            onCommitText(p)
                        },
                        onBackspace = {
                            triggerFeedback(isSpecial = true)
                            onBackspace()
                        },
                        onBackToKeys = {
                            triggerFeedback(isSpecial = true)
                            onStopVoice()
                            onPanelChange(KeyboardPanel.KEYS)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun KeyboardBackdropLayer(
    settings: KeyboardSettings,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.background(settings.bgColor)) {
        when (settings.backdropType) {
            KeyboardBackdropType.SOLID -> Unit
            KeyboardBackdropType.GRADIENT -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(settings.bgColor, settings.bgSecondary)
                            )
                        )
                )
            }
            KeyboardBackdropType.AURORA_ART -> {
                Image(
                    painter = painterResource(id = R.drawable.img_kb_aurora_1797752793682),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            KeyboardBackdropType.TERRAZZO_ART -> {
                Image(
                    painter = painterResource(id = R.drawable.img_kb_terrazzo_1797752798658),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            KeyboardBackdropType.CUSTOM_PHOTO -> {
                val photoFile = settings.customPhotoPath?.let { File(it) }
                if (photoFile != null && photoFile.exists()) {
                    AsyncImage(
                        model = photoFile,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    // Subtle scrim for legibility
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(settings.bgColor.copy(alpha = 0.25f))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(settings.bgColor, settings.bgSecondary)
                                )
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun KeyboardUtilityBar(
    settings: KeyboardSettings,
    activePanel: KeyboardPanel,
    showImeSwitcher: Boolean,
    onPanelChange: (KeyboardPanel) -> Unit,
    onQuickEmoji: (String) -> Unit,
    onSwitchIme: () -> Unit,
    onOpenStudio: (() -> Unit)?
) {
    val barBg = settings.specialKeyColor.copy(alpha = (settings.keyOpacity * 0.85f).coerceIn(0.4f, 0.95f))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(barBg)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ToolbarModeButton(
            selected = activePanel == KeyboardPanel.KEYS,
            settings = settings,
            icon = Icons.Rounded.Keyboard,
            contentDescription = stringResource(R.string.cd_keyboard),
            testTag = "kb_tab_keys",
            onClick = { onPanelChange(KeyboardPanel.KEYS) }
        )
        ToolbarModeButton(
            selected = activePanel == KeyboardPanel.EMOJI,
            settings = settings,
            icon = Icons.Rounded.EmojiEmotions,
            contentDescription = stringResource(R.string.cd_emoji),
            testTag = "kb_tab_emoji",
            onClick = { onPanelChange(KeyboardPanel.EMOJI) }
        )
        ToolbarModeButton(
            selected = activePanel == KeyboardPanel.GIF,
            settings = settings,
            icon = Icons.Rounded.GifBox,
            contentDescription = stringResource(R.string.cd_gif),
            testTag = "kb_tab_gif",
            onClick = { onPanelChange(KeyboardPanel.GIF) }
        )

        // Quick recent emoji strip in the middle when in KEYS mode
        if (activePanel == KeyboardPanel.KEYS) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                settings.recentEmojis.take(5).forEach { emoji ->
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onQuickEmoji(emoji) }
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = emoji, fontSize = 18.sp)
                    }
                }
            }
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }

        if (onOpenStudio != null) {
            IconButton(
                onClick = onOpenStudio,
                modifier = Modifier.testTag("kb_open_studio")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Palette,
                    contentDescription = stringResource(R.string.cd_settings),
                    tint = settings.keyTextColor.copy(alpha = 0.85f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (showImeSwitcher) {
            IconButton(
                onClick = onSwitchIme,
                modifier = Modifier.testTag("kb_switch_ime")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Language,
                    contentDescription = stringResource(R.string.cd_globe),
                    tint = settings.keyTextColor.copy(alpha = 0.85f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Voice Mic button highlighted with accent when active
        ToolbarModeButton(
            selected = activePanel == KeyboardPanel.VOICE,
            settings = settings,
            icon = Icons.Rounded.Mic,
            contentDescription = stringResource(R.string.cd_voice),
            testTag = "kb_tab_voice",
            onClick = { onPanelChange(KeyboardPanel.VOICE) }
        )
    }
}

@Composable
private fun ToolbarModeButton(
    selected: Boolean,
    settings: KeyboardSettings,
    icon: ImageVector,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (selected) settings.accentColor else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (selected) settings.accentTextColor else settings.keyTextColor.copy(alpha = 0.85f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun KeysPanel(
    settings: KeyboardSettings,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    keyCorner: Dp,
    rowHeight: Dp,
    symbolPage: SymbolPage,
    shiftMode: ShiftMode,
    imeAction: Int,
    activePopupLabel: String?,
    onPopupChange: (String?) -> Unit,
    onKeyCommit: (String) -> Unit,
    onShiftTap: () -> Unit,
    onSymbolToggle: () -> Unit,
    onSymbolSecondaryToggle: () -> Unit,
    onBackspacePress: () -> Unit,
    onSpaceTap: () -> Unit,
    onSpaceLongPress: () -> Unit,
    onEnterTap: () -> Unit,
    onEmojiButtonTap: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Optional Number Row
        if (symbolPage == SymbolPage.LETTERS && settings.showNumberRow) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                NumberRow.forEach { digit ->
                    CharacterKey(
                        label = digit,
                        settings = settings,
                        fontFamily = fontFamily,
                        keyCorner = keyCorner,
                        height = (rowHeight.value * 0.82f).dp,
                        isPopupActive = activePopupLabel == digit,
                        onPopupChange = onPopupChange,
                        onCommit = { onKeyCommit(digit) }
                    )
                }
            }
        }

        // Row 1
        val row1 = when (symbolPage) {
            SymbolPage.LETTERS -> QwertyRow1
            SymbolPage.SYMBOLS_1 -> Sym1Row1
            SymbolPage.SYMBOLS_2 -> Sym2Row1
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            row1.forEach { key ->
                val display = if (symbolPage == SymbolPage.LETTERS && shiftMode != ShiftMode.OFF) {
                    key.uppercase()
                } else {
                    key
                }
                CharacterKey(
                    label = display,
                    settings = settings,
                    fontFamily = fontFamily,
                    keyCorner = keyCorner,
                    height = rowHeight,
                    isPopupActive = activePopupLabel == display,
                    onPopupChange = onPopupChange,
                    onCommit = { onKeyCommit(key) }
                )
            }
        }

        // Row 2
        val row2 = when (symbolPage) {
            SymbolPage.LETTERS -> QwertyRow2
            SymbolPage.SYMBOLS_1 -> Sym1Row2
            SymbolPage.SYMBOLS_2 -> Sym2Row2
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (symbolPage == SymbolPage.LETTERS) 14.dp else 0.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            row2.forEach { key ->
                val display = if (symbolPage == SymbolPage.LETTERS && shiftMode != ShiftMode.OFF) {
                    key.uppercase()
                } else {
                    key
                }
                CharacterKey(
                    label = display,
                    settings = settings,
                    fontFamily = fontFamily,
                    keyCorner = keyCorner,
                    height = rowHeight,
                    isPopupActive = activePopupLabel == display,
                    onPopupChange = onPopupChange,
                    onCommit = { onKeyCommit(key) }
                )
            }
        }

        // Row 3 (Shift / Sym2 + chars + Backspace)
        val row3 = when (symbolPage) {
            SymbolPage.LETTERS -> QwertyRow3
            SymbolPage.SYMBOLS_1 -> Sym1Row3
            SymbolPage.SYMBOLS_2 -> Sym2Row3
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (symbolPage == SymbolPage.LETTERS) {
                SpecialIconKey(
                    weight = 1.45f,
                    height = rowHeight,
                    settings = settings,
                    keyCorner = keyCorner,
                    isHighlighted = shiftMode != ShiftMode.OFF,
                    icon = Icons.Rounded.KeyboardCapslock,
                    contentDescription = stringResource(R.string.cd_shift),
                    testTag = "key_shift",
                    onClick = onShiftTap
                )
            } else {
                SpecialLabelKey(
                    weight = 1.45f,
                    height = rowHeight,
                    settings = settings,
                    fontFamily = fontFamily,
                    keyCorner = keyCorner,
                    label = if (symbolPage == SymbolPage.SYMBOLS_1) "=\\<" else "?123",
                    testTag = "key_sym_page",
                    onClick = onSymbolSecondaryToggle
                )
            }

            row3.forEach { key ->
                val display = if (symbolPage == SymbolPage.LETTERS && shiftMode != ShiftMode.OFF) {
                    key.uppercase()
                } else {
                    key
                }
                CharacterKey(
                    label = display,
                    settings = settings,
                    fontFamily = fontFamily,
                    keyCorner = keyCorner,
                    height = rowHeight,
                    isPopupActive = activePopupLabel == display,
                    onPopupChange = onPopupChange,
                    onCommit = { onKeyCommit(key) }
                )
            }

            BackspaceRepeatKey(
                weight = 1.45f,
                height = rowHeight,
                settings = settings,
                keyCorner = keyCorner,
                onBackspace = onBackspacePress
            )
        }

        // Row 4 (?123, Comma, Emoji, Space, Period, Enter)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SpecialLabelKey(
                weight = 1.4f,
                height = rowHeight,
                settings = settings,
                fontFamily = fontFamily,
                keyCorner = keyCorner,
                label = if (symbolPage == SymbolPage.LETTERS) "?123" else "ABC",
                testTag = "key_mode_symbols",
                onClick = onSymbolToggle
            )

            CharacterKey(
                label = ",",
                settings = settings,
                fontFamily = fontFamily,
                keyCorner = keyCorner,
                height = rowHeight,
                weight = 0.85f,
                isSpecialStyle = true,
                isPopupActive = false,
                onPopupChange = {},
                onCommit = { onKeyCommit(",") }
            )

            SpecialIconKey(
                weight = 1.0f,
                height = rowHeight,
                settings = settings,
                keyCorner = keyCorner,
                isHighlighted = false,
                icon = Icons.Rounded.EmojiEmotions,
                contentDescription = stringResource(R.string.cd_emoji),
                testTag = "key_bottom_emoji",
                onClick = onEmojiButtonTap
            )

            SpaceBarKey(
                weight = 3.8f,
                height = rowHeight,
                settings = settings,
                fontFamily = fontFamily,
                keyCorner = keyCorner,
                onTap = onSpaceTap,
                onLongPress = onSpaceLongPress
            )

            CharacterKey(
                label = ".",
                settings = settings,
                fontFamily = fontFamily,
                keyCorner = keyCorner,
                height = rowHeight,
                weight = 0.85f,
                isSpecialStyle = true,
                isPopupActive = false,
                onPopupChange = {},
                onCommit = { onKeyCommit(".") }
            )

            EnterActionKey(
                weight = 1.6f,
                height = rowHeight,
                settings = settings,
                keyCorner = keyCorner,
                imeAction = imeAction,
                onClick = onEnterTap
            )
        }
    }
}

@Composable
private fun RowScope.CharacterKey(
    label: String,
    settings: KeyboardSettings,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    keyCorner: Dp,
    height: Dp,
    weight: Float = 1f,
    isSpecialStyle: Boolean = false,
    isPopupActive: Boolean,
    onPopupChange: (String?) -> Unit,
    onCommit: () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val currentOnCommit by rememberUpdatedState(onCommit)
    val currentLabel by rememberUpdatedState(label)

    val baseColor = if (isSpecialStyle) settings.specialKeyColor else settings.keyColor
    val bgColor = if (pressed) {
        settings.accentColor.copy(alpha = 0.35f)
    } else {
        baseColor.copy(alpha = settings.keyOpacity)
    }

    val shape = RoundedCornerShape(keyCorner)
    val shadowMod = if (settings.showKeyShadow && !pressed) {
        Modifier.shadow(2.dp, shape, ambientColor = Color.Black.copy(alpha = 0.35f))
    } else {
        Modifier
    }
    val borderMod = if (settings.showKeyBorders) {
        Modifier.border(
            width = 1.dp,
            color = settings.borderColor.copy(alpha = 0.45f),
            shape = shape
        )
    } else {
        Modifier
    }

    Box(
        modifier = Modifier
            .weight(weight)
            .minimumInteractiveComponentSize()
            .height(height)
            .then(shadowMod)
            .clip(shape)
            .background(bgColor)
            .then(borderMod)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        if (settings.keyPopupEnabled) {
                            onPopupChange(currentLabel)
                        }
                        val released = tryAwaitRelease()
                        pressed = false
                        onPopupChange(null)
                        if (released) {
                            currentOnCommit()
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = settings.keyTextColor,
            fontFamily = fontFamily,
            fontSize = 19.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )

        if (isPopupActive && settings.keyPopupEnabled) {
            Box(
                modifier = Modifier
                    .offset(y = (-44).dp)
                    .size(width = 40.dp, height = 44.dp)
                    .shadow(6.dp, RoundedCornerShape(10.dp))
                    .clip(RoundedCornerShape(10.dp))
                    .background(settings.accentColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = settings.accentTextColor,
                    fontFamily = fontFamily,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun RowScope.SpecialIconKey(
    weight: Float,
    height: Dp,
    settings: KeyboardSettings,
    keyCorner: Dp,
    isHighlighted: Boolean,
    icon: ImageVector,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(keyCorner)
    val bgColor = if (isHighlighted) {
        settings.accentColor
    } else {
        settings.specialKeyColor.copy(alpha = settings.keyOpacity)
    }
    val tint = if (isHighlighted) settings.accentTextColor else settings.keyTextColor

    Box(
        modifier = Modifier
            .weight(weight)
            .minimumInteractiveComponentSize()
            .height(height)
            .clip(shape)
            .background(bgColor)
            .then(
                if (settings.showKeyBorders) {
                    Modifier.border(1.dp, settings.borderColor.copy(alpha = 0.35f), shape)
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun RowScope.SpecialLabelKey(
    weight: Float,
    height: Dp,
    settings: KeyboardSettings,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    keyCorner: Dp,
    label: String,
    testTag: String,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(keyCorner)
    Box(
        modifier = Modifier
            .weight(weight)
            .minimumInteractiveComponentSize()
            .height(height)
            .clip(shape)
            .background(settings.specialKeyColor.copy(alpha = settings.keyOpacity))
            .then(
                if (settings.showKeyBorders) {
                    Modifier.border(1.dp, settings.borderColor.copy(alpha = 0.35f), shape)
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = settings.keyTextColor,
            fontFamily = fontFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun RowScope.BackspaceRepeatKey(
    weight: Float,
    height: Dp,
    settings: KeyboardSettings,
    keyCorner: Dp,
    onBackspace: () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val currentOnBackspace by rememberUpdatedState(onBackspace)

    LaunchedEffect(pressed) {
        if (pressed) {
            currentOnBackspace()
            delay(340L)
            while (pressed) {
                currentOnBackspace()
                delay(65L)
            }
        }
    }

    val shape = RoundedCornerShape(keyCorner)
    val bgColor = if (pressed) {
        settings.accentColor.copy(alpha = 0.45f)
    } else {
        settings.specialKeyColor.copy(alpha = settings.keyOpacity)
    }

    Box(
        modifier = Modifier
            .weight(weight)
            .minimumInteractiveComponentSize()
            .height(height)
            .clip(shape)
            .background(bgColor)
            .then(
                if (settings.showKeyBorders) {
                    Modifier.border(1.dp, settings.borderColor.copy(alpha = 0.35f), shape)
                } else {
                    Modifier
                }
            )
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        tryAwaitRelease()
                        pressed = false
                    }
                )
            }
            .testTag("key_backspace"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.Backspace,
            contentDescription = stringResource(R.string.cd_backspace),
            tint = settings.keyTextColor,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun RowScope.SpaceBarKey(
    weight: Float,
    height: Dp,
    settings: KeyboardSettings,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    keyCorner: Dp,
    onTap: () -> Unit,
    onLongPress: () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnLongPress by rememberUpdatedState(onLongPress)

    val shape = RoundedCornerShape(keyCorner)
    val bgColor = if (pressed) {
        settings.accentColor.copy(alpha = 0.35f)
    } else {
        settings.keyColor.copy(alpha = settings.keyOpacity)
    }

    Box(
        modifier = Modifier
            .weight(weight)
            .minimumInteractiveComponentSize()
            .height(height)
            .clip(shape)
            .background(bgColor)
            .then(
                if (settings.showKeyBorders) {
                    Modifier.border(1.dp, settings.borderColor.copy(alpha = 0.35f), shape)
                } else {
                    Modifier
                }
            )
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        tryAwaitRelease()
                        pressed = false
                    },
                    onTap = { currentOnTap() },
                    onLongPress = { currentOnLongPress() }
                )
            }
            .testTag("key_space"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.SpaceBar,
                contentDescription = null,
                tint = settings.keyTextColor.copy(alpha = 0.45f),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "KeyCraft",
                color = settings.keyTextColor.copy(alpha = 0.5f),
                fontFamily = fontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun RowScope.EnterActionKey(
    weight: Float,
    height: Dp,
    settings: KeyboardSettings,
    keyCorner: Dp,
    imeAction: Int,
    onClick: () -> Unit
) {
    val icon = when (imeAction) {
        EditorInfo.IME_ACTION_SEARCH -> Icons.Rounded.Search
        EditorInfo.IME_ACTION_SEND -> Icons.AutoMirrored.Rounded.Send
        EditorInfo.IME_ACTION_DONE -> Icons.Rounded.Check
        EditorInfo.IME_ACTION_NEXT,
        EditorInfo.IME_ACTION_GO -> Icons.Rounded.TrendingFlat
        else -> Icons.AutoMirrored.Rounded.KeyboardReturn
    }

    val shape = RoundedCornerShape(keyCorner)
    Box(
        modifier = Modifier
            .weight(weight)
            .minimumInteractiveComponentSize()
            .height(height)
            .clip(shape)
            .background(settings.accentColor)
            .clickable(onClick = onClick)
            .testTag("key_enter"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = stringResource(R.string.cd_enter),
            tint = settings.accentTextColor,
            modifier = Modifier.size(21.dp)
        )
    }
}

@Composable
private fun EmojiDrawerPanel(
    settings: KeyboardSettings,
    panelHeight: Dp,
    onEmojiSelected: (String) -> Unit,
    onBackspace: () -> Unit,
    onBackToKeys: () -> Unit
) {
    var selectedCategoryId by remember { mutableStateOf("recent") }
    val emojisToShow = remember(selectedCategoryId, settings.recentEmojis) {
        if (selectedCategoryId == "recent") {
            settings.recentEmojis.ifEmpty { EmojiCatalog.categories.first().emojis.take(16) }
        } else {
            EmojiCatalog.categories.firstOrNull { it.id == selectedCategoryId }?.emojis
                ?: EmojiCatalog.categories.first().emojis
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(panelHeight)
    ) {
        // Category Tabs Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                item {
                    EmojiCategoryPill(
                        label = "Recent",
                        emoji = "🕒",
                        selected = selectedCategoryId == "recent",
                        settings = settings,
                        onClick = { selectedCategoryId = "recent" }
                    )
                }
                items(EmojiCatalog.categories) { cat ->
                    EmojiCategoryPill(
                        label = cat.label,
                        emoji = cat.iconEmoji,
                        selected = selectedCategoryId == cat.id,
                        settings = settings,
                        onClick = { selectedCategoryId = cat.id }
                    )
                }
            }
            IconButton(onClick = onBackspace) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                    contentDescription = stringResource(R.string.cd_backspace),
                    tint = settings.keyTextColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = onBackToKeys) {
                Icon(
                    imageVector = Icons.Rounded.Keyboard,
                    contentDescription = stringResource(R.string.cd_keyboard),
                    tint = settings.accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(7),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 4.dp),
            contentPadding = PaddingValues(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            items(emojisToShow) { emoji ->
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onEmojiSelected(emoji) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = emoji, fontSize = 25.sp)
                }
            }
        }
    }
}

@Composable
private fun EmojiCategoryPill(
    label: String,
    emoji: String,
    selected: Boolean,
    settings: KeyboardSettings,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) settings.accentColor else settings.specialKeyColor.copy(alpha = 0.75f),
        modifier = Modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = emoji, fontSize = 15.sp)
            Text(
                text = label,
                color = if (selected) settings.accentTextColor else settings.keyTextColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun GifDrawerPanel(
    settings: KeyboardSettings,
    gifs: List<GifItem>,
    panelHeight: Dp,
    isPreviewMode: Boolean,
    onGifSelected: (GifItem) -> Unit,
    onImportGifClick: (() -> Unit)?,
    onBackToKeys: () -> Unit
) {
    val categories = remember(gifs) {
        val base = mutableListOf("All", "Reactions", "Celebrate", "Love", "Vibes")
        if (gifs.any { it.isCustom }) base.add(1, "Custom")
        base
    }
    var selectedCategory by remember { mutableStateOf("All") }
    val filtered = remember(gifs, selectedCategory) {
        if (selectedCategory == "All") gifs else gifs.filter { it.category == selectedCategory }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(panelHeight)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(categories) { cat ->
                    val selected = selectedCategory == cat
                    Surface(
                        onClick = { selectedCategory = cat },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) settings.accentColor else settings.specialKeyColor.copy(alpha = 0.78f)
                    ) {
                        Text(
                            text = cat,
                            color = if (selected) settings.accentTextColor else settings.keyTextColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            if (onImportGifClick != null && isPreviewMode) {
                IconButton(onClick = onImportGifClick) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = stringResource(R.string.action_import_gif),
                        tint = settings.keyTextColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            IconButton(onClick = onBackToKeys) {
                Icon(
                    imageVector = Icons.Rounded.Keyboard,
                    contentDescription = stringResource(R.string.cd_keyboard),
                    tint = settings.accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 6.dp),
            contentPadding = PaddingValues(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(filtered, key = { it.id }) { gif ->
                Box(
                    modifier = Modifier
                        .height(84.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(
                            width = 1.dp,
                            color = settings.borderColor.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { onGifSelected(gif) }
                        .testTag("gif_item_${gif.id}")
                ) {
                    AnimatedGifImage(
                        model = gif.file,
                        contentDescription = gif.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(4.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.Black.copy(alpha = 0.65f))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = gif.title,
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceDrawerPanel(
    settings: KeyboardSettings,
    voiceState: VoiceDictationState,
    panelHeight: Dp,
    onStartVoice: () -> Unit,
    onStopVoice: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onCommitPunctuation: (String) -> Unit,
    onBackspace: () -> Unit,
    onBackToKeys: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(panelHeight)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top status + Back to Keys
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = when (voiceState) {
                    is VoiceDictationState.Listening -> stringResource(R.string.voice_listening)
                    VoiceDictationState.PermissionRequired -> "Microphone Required"
                    VoiceDictationState.Unavailable -> "Speech Service Unavailable"
                    is VoiceDictationState.Error -> voiceState.message
                    VoiceDictationState.Idle -> stringResource(R.string.voice_ready)
                },
                color = settings.keyTextColor.copy(alpha = 0.9f),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onBackToKeys) {
                Icon(
                    imageVector = Icons.Rounded.Keyboard,
                    contentDescription = stringResource(R.string.cd_keyboard),
                    tint = settings.accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Center Live Waveform / Action
        when (voiceState) {
            VoiceDictationState.PermissionRequired -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.voice_perm_needed),
                        color = settings.keyTextColor.copy(alpha = 0.8f),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onRequestMicPermission,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = settings.accentColor,
                            contentColor = settings.accentTextColor
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("voice_grant_mic_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.setup_step_mic_btn))
                    }
                }
            }

            VoiceDictationState.Unavailable -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MicOff,
                        contentDescription = null,
                        tint = settings.keyTextColor.copy(alpha = 0.6f),
                        modifier = Modifier.size(32.dp)
                    )
                    Text(
                        text = "On-device or Google Speech Recognition is not installed on this device.",
                        color = settings.keyTextColor.copy(alpha = 0.78f),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }

            is VoiceDictationState.Listening -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Live RMS Audio Waveform Bars
                    val normLevel = ((voiceState.rmsDb + 2f) / 12f).coerceIn(0.15f, 1f)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.height(44.dp)
                    ) {
                        val weights = listOf(0.45f, 0.75f, 1.0f, 0.65f, 0.9f, 1.0f, 0.7f, 0.5f, 0.85f, 0.55f)
                        weights.forEachIndexed { idx, w ->
                            val target = (normLevel * w * (0.75f + (idx % 3) * 0.12f)).coerceIn(0.18f, 1f)
                            val anim by animateFloatAsState(
                                targetValue = target,
                                animationSpec = spring(),
                                label = "rms_bar_$idx"
                            )
                            Box(
                                modifier = Modifier
                                    .width(6.dp)
                                    .height((40 * anim).dp)
                                    .clip(CircleShape)
                                    .background(settings.accentColor)
                            )
                        }
                    }

                    if (voiceState.partialText.isNotBlank()) {
                        Text(
                            text = "“${voiceState.partialText}”",
                            color = settings.keyTextColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }

                    Surface(
                        onClick = onStopVoice,
                        shape = CircleShape,
                        color = settings.accentColor,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(
                            text = "Stop Listening",
                            color = settings.accentTextColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            is VoiceDictationState.Error,
            VoiceDictationState.Idle -> {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(settings.accentColor)
                        .clickable(onClick = onStartVoice)
                        .testTag("voice_start_mic_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (voiceState is VoiceDictationState.Error) Icons.Rounded.Refresh else Icons.Rounded.Mic,
                        contentDescription = stringResource(R.string.cd_voice),
                        tint = settings.accentTextColor,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        }

        // Quick Punctuation & Backspace Bar during Dictation
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(",", ".", "?", "!", " ").forEach { punct ->
                val label = if (punct == " ") "Space" else punct
                Surface(
                    onClick = { onCommitPunctuation(punct) },
                    shape = RoundedCornerShape(10.dp),
                    color = settings.keyColor.copy(alpha = settings.keyOpacity),
                    border = if (settings.showKeyBorders) {
                        BorderStroke(1.dp, settings.borderColor.copy(alpha = 0.35f))
                    } else null,
                    modifier = Modifier
                        .weight(if (punct == " ") 1.8f else 1f)
                        .minimumInteractiveComponentSize()
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = settings.keyTextColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            Surface(
                onClick = onBackspace,
                shape = RoundedCornerShape(10.dp),
                color = settings.specialKeyColor.copy(alpha = settings.keyOpacity),
                modifier = Modifier
                    .weight(1.2f)
                    .minimumInteractiveComponentSize()
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                        contentDescription = stringResource(R.string.cd_backspace),
                        tint = settings.keyTextColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

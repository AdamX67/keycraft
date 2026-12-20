package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.GifBox
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.GifItem
import com.example.ime.KeyboardDeck
import com.example.ime.KeyboardPanel
import com.example.ime.VoiceDictationManager
import com.example.model.KeyboardBackdropType
import com.example.model.KeyboardFontStyle
import com.example.model.KeyboardHeightScale
import com.example.model.KeyboardSettings
import com.example.model.KeyboardSwatchPalette
import com.example.model.KeyboardThemePreset
import com.example.model.PresetKeyboardThemes
import com.example.viewmodel.ColorTarget
import com.example.viewmodel.ImeActivationStatus
import com.example.viewmodel.KeyboardStudioViewModel
import kotlin.math.roundToInt

private enum class StudioSection(val label: String, val icon: ImageVector) {
    THEMES("Themes", Icons.Rounded.Palette),
    COLORS("Colors", Icons.Rounded.ColorLens),
    FONTS("Fonts", Icons.Rounded.FontDownload),
    SHAPE("Shape", Icons.Rounded.RoundedCorner),
    FEEL("Feel", Icons.Rounded.Tune)
}

@Composable
fun StudioScreen(
    viewModel: KeyboardStudioViewModel,
    onPickBackdropPhoto: () -> Unit,
    onImportCustomGif: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onNavigateToSetup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val gifs by viewModel.gifs.collectAsStateWithLifecycle()
    val imeStatus by viewModel.imeStatus.collectAsStateWithLifecycle()

    var selectedSection by remember { mutableStateOf(StudioSection.THEMES) }
    var activePanel by remember { mutableStateOf(KeyboardPanel.KEYS) }
    var previewBuffer by remember { mutableStateOf("Tap keys, emojis, GIFs or mic!") }
    var previewPartial by remember { mutableStateOf("") }
    var previewBanner by remember { mutableStateOf<String?>(null) }

    val voiceManager = remember(context) {
        VoiceDictationManager(
            context = context,
            onPartialResult = { partial -> previewPartial = partial },
            onFinalResult = { finalText ->
                previewPartial = ""
                previewBuffer = if (previewBuffer == "Tap keys, emojis, GIFs or mic!") {
                    "$finalText "
                } else {
                    "$previewBuffer$finalText "
                }
            }
        )
    }

    DisposableEffect(voiceManager) {
        onDispose { voiceManager.cancelAndReset() }
    }

    val voiceState by voiceManager.state.collectAsStateWithLifecycle()

    fun commitPreviewText(text: String) {
        if (previewBuffer == "Tap keys, emojis, GIFs or mic!") {
            previewBuffer = text
        } else {
            previewBuffer += text
        }
    }

    fun backspacePreview() {
        if (previewBuffer.isNotEmpty()) {
            val cpBefore = Character.codePointBefore(previewBuffer, previewBuffer.length)
            val charCount = Character.charCount(cpBefore)
            previewBuffer = previewBuffer.dropLast(charCount)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isWide = maxWidth >= 720.dp

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    StudioHeader(
                        imeStatus = imeStatus,
                        onNavigateToSetup = onNavigateToSetup
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    LivePreviewCard(
                        settings = settings,
                        gifs = gifs,
                        voiceState = voiceState,
                        activePanel = activePanel,
                        previewText = if (previewPartial.isNotEmpty()) "$previewBuffer$previewPartial" else previewBuffer,
                        previewBanner = previewBanner,
                        onPanelChange = { activePanel = it },
                        onClearPreview = { previewBuffer = "" },
                        onCommitText = ::commitPreviewText,
                        onBackspace = ::backspacePreview,
                        onEnter = { commitPreviewText("\n") },
                        onEmojiClick = { emoji ->
                            commitPreviewText(emoji)
                            viewModel.recordEmoji(emoji)
                        },
                        onGifClick = { gif ->
                            previewBanner = "GIF ready: ${gif.title} (commits in Playground & apps)"
                        },
                        onStartVoice = { voiceManager.startListening() },
                        onStopVoice = { voiceManager.stopListening() },
                        onRequestMicPermission = onRequestMicPermission,
                        onImportCustomGif = onImportCustomGif
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    StudioControlsPanel(
                        settings = settings,
                        selectedSection = selectedSection,
                        onSectionChange = { selectedSection = it },
                        viewModel = viewModel,
                        onPickBackdropPhoto = onPickBackdropPhoto,
                        onImportCustomGif = onImportCustomGif,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    StudioHeader(
                        imeStatus = imeStatus,
                        onNavigateToSetup = onNavigateToSetup
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LivePreviewCard(
                        settings = settings,
                        gifs = gifs,
                        voiceState = voiceState,
                        activePanel = activePanel,
                        previewText = if (previewPartial.isNotEmpty()) "$previewBuffer$previewPartial" else previewBuffer,
                        previewBanner = previewBanner,
                        onPanelChange = { activePanel = it },
                        onClearPreview = { previewBuffer = "" },
                        onCommitText = ::commitPreviewText,
                        onBackspace = ::backspacePreview,
                        onEnter = { commitPreviewText("\n") },
                        onEmojiClick = { emoji ->
                            commitPreviewText(emoji)
                            viewModel.recordEmoji(emoji)
                        },
                        onGifClick = { gif ->
                            previewBanner = "GIF selected: ${gif.title}"
                        },
                        onStartVoice = { voiceManager.startListening() },
                        onStopVoice = { voiceManager.stopListening() },
                        onRequestMicPermission = onRequestMicPermission,
                        onImportCustomGif = onImportCustomGif
                    )
                }

                StudioControlsPanel(
                    settings = settings,
                    selectedSection = selectedSection,
                    onSectionChange = { selectedSection = it },
                    viewModel = viewModel,
                    onPickBackdropPhoto = onPickBackdropPhoto,
                    onImportCustomGif = onImportCustomGif,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        }
    }
}

@Composable
private fun StudioHeader(
    imeStatus: ImeActivationStatus,
    onNavigateToSetup: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.studio_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = stringResource(R.string.studio_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Surface(
            onClick = onNavigateToSetup,
            shape = RoundedCornerShape(14.dp),
            color = if (imeStatus.isSelectedAsDefault) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.primaryContainer
            },
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("studio_ime_status_chip")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (imeStatus.isSelectedAsDefault) {
                        Icons.Rounded.CheckCircle
                    } else {
                        Icons.Rounded.WarningAmber
                    },
                    contentDescription = null,
                    tint = if (imeStatus.isSelectedAsDefault) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    },
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (imeStatus.isSelectedAsDefault) "IME Active" else "Activate IME",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (imeStatus.isSelectedAsDefault) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    }
                )
            }
        }
    }
}

@Composable
private fun LivePreviewCard(
    settings: KeyboardSettings,
    gifs: List<GifItem>,
    voiceState: com.example.ime.VoiceDictationState,
    activePanel: KeyboardPanel,
    previewText: String,
    previewBanner: String?,
    onPanelChange: (KeyboardPanel) -> Unit,
    onClearPreview: () -> Unit,
    onCommitText: (String) -> Unit,
    onBackspace: () -> Unit,
    onEnter: () -> Unit,
    onEmojiClick: (String) -> Unit,
    onGifClick: (GifItem) -> Unit,
    onStartVoice: () -> Unit,
    onStopVoice: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onImportCustomGif: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Keyboard,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = previewText.ifEmpty { "Live keyboard output…" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (previewText.isEmpty()) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (previewText.isNotEmpty()) {
                    IconButton(onClick = onClearPreview) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.playground_clear),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            KeyboardDeck(
                settings = settings,
                gifs = gifs,
                voiceState = voiceState,
                activePanel = activePanel,
                onPanelChange = onPanelChange,
                statusBanner = previewBanner,
                isPreviewMode = true,
                applyBottomNavPadding = false,
                onCommitText = onCommitText,
                onBackspace = onBackspace,
                onEnter = onEnter,
                onEmojiClick = onEmojiClick,
                onGifClick = onGifClick,
                onStartVoice = onStartVoice,
                onStopVoice = onStopVoice,
                onRequestMicPermission = onRequestMicPermission,
                onImportGifClick = onImportCustomGif
            )
        }
    }
}

@Composable
private fun StudioControlsPanel(
    settings: KeyboardSettings,
    selectedSection: StudioSection,
    onSectionChange: (StudioSection) -> Unit,
    viewModel: KeyboardStudioViewModel,
    onPickBackdropPhoto: () -> Unit,
    onImportCustomGif: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(StudioSection.entries) { section ->
                val selected = selectedSection == section
                Surface(
                    onClick = { onSectionChange(section) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("studio_tab_${section.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = section.icon,
                            contentDescription = null,
                            tint = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = section.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }

        AnimatedContent(
            targetState = selectedSection,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            label = "studio_section"
        ) { section ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (section) {
                    StudioSection.THEMES -> ThemesSection(
                        currentPresetId = settings.presetId,
                        onSelectPreset = { viewModel.applyPreset(it) }
                    )

                    StudioSection.COLORS -> ColorsAndBackdropSection(
                        settings = settings,
                        onColorSelected = { target, hex -> viewModel.updateColor(target, hex) },
                        onPickBackdropPhoto = onPickBackdropPhoto,
                        onClearBackdropPhoto = { viewModel.clearBackdropPhoto() }
                    )

                    StudioSection.FONTS -> FontsSection(
                        selectedFont = settings.fontStyle,
                        onSelectFont = { viewModel.updateFont(it) }
                    )

                    StudioSection.SHAPE -> ShapeSection(
                        settings = settings,
                        onCornerRadiusChange = { viewModel.updateCornerRadius(it) },
                        onOpacityChange = { viewModel.updateKeyOpacity(it) },
                        onHeightScaleChange = { viewModel.updateHeightScale(it) },
                        onNumberRowToggle = { viewModel.updateShowNumberRow(it) },
                        onBordersToggle = { viewModel.updateShowKeyBorders(it) },
                        onShadowToggle = { viewModel.updateShowKeyShadow(it) }
                    )

                    StudioSection.FEEL -> FeelAndMediaSection(
                        settings = settings,
                        onHapticToggle = { viewModel.updateHapticEnabled(it) },
                        onSoundToggle = { viewModel.updateSoundEnabled(it) },
                        onPopupToggle = { viewModel.updateKeyPopupEnabled(it) },
                        onAutoCapsToggle = { viewModel.updateAutoCapsEnabled(it) },
                        onDoubleSpaceToggle = { viewModel.updateDoubleSpacePeriod(it) },
                        onImportCustomGif = onImportCustomGif,
                        onResetDefault = { viewModel.applyPreset(PresetKeyboardThemes.first()) }
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun ThemesSection(
    currentPresetId: String,
    onSelectPreset: (KeyboardThemePreset) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PresetKeyboardThemes.chunked(2).forEach { rowPresets ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowPresets.forEach { preset ->
                    val isSelected = currentPresetId == preset.id
                    Card(
                        onClick = { onSelectPreset(preset) },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("theme_preset_${preset.id}")
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            // Mini visual swatch preview
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(preset.bgColorHex), Color(preset.bgSecondaryHex))
                                        )
                                    )
                            ) {
                                if (preset.backdropType == KeyboardBackdropType.AURORA_ART) {
                                    Image(
                                        painter = painterResource(R.drawable.img_kb_aurora_1797752793682),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else if (preset.backdropType == KeyboardBackdropType.TERRAZZO_ART) {
                                    Image(
                                        painter = painterResource(R.drawable.img_kb_terrazzo_1797752798658),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .padding(horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    repeat(3) {
                                        Box(
                                            modifier = Modifier
                                                .size(width = 22.dp, height = 20.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(Color(preset.keyColorHex).copy(alpha = preset.defaultKeyOpacity))
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(width = 28.dp, height = 20.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(preset.accentColorHex))
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = preset.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = preset.tagline,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorsAndBackdropSection(
    settings: KeyboardSettings,
    onColorSelected: (ColorTarget, Long) -> Unit,
    onPickBackdropPhoto: () -> Unit,
    onClearBackdropPhoto: () -> Unit
) {
    var target by remember { mutableStateOf(ColorTarget.ACCENT) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.section_backdrop),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ColorTarget.entries.forEach { item ->
                    val selected = target == item
                    Surface(
                        onClick = { target = item },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }
            }

            val activeHex = when (target) {
                ColorTarget.BACKGROUND -> settings.bgColorHex
                ColorTarget.KEY -> settings.keyColorHex
                ColorTarget.ACCENT -> settings.accentColorHex
                ColorTarget.TEXT -> settings.keyTextColorHex
                ColorTarget.BORDER -> settings.borderColorHex
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(KeyboardSwatchPalette) { swatch ->
                    val isSelected = activeHex == swatch.hex
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(swatch.hex))
                            .border(
                                width = if (isSelected) 3.dp else 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outline
                                },
                                shape = CircleShape
                            )
                            .clickable { onColorSelected(target, swatch.hex) }
                            .testTag("swatch_${swatch.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (swatch.hex == 0xFFFFFFFF || swatch.hex == 0xFFFFFDF9 || swatch.hex == 0xFFE6ECF5) {
                                            Color.Black
                                        } else {
                                            Color.White
                                        }
                                    )
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onPickBackdropPhoto,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pick_photo_backdrop_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_pick_photo),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (settings.backdropType == KeyboardBackdropType.CUSTOM_PHOTO) {
                    OutlinedButton(
                        onClick = onClearBackdropPhoto,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(text = stringResource(R.string.action_clear_photo))
                    }
                }
            }
        }
    }
}

@Composable
private fun FontsSection(
    selectedFont: KeyboardFontStyle,
    onSelectFont: (KeyboardFontStyle) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        KeyboardFontStyle.entries.forEach { font ->
            val selected = selectedFont == font
            Card(
                onClick = { onSelectFont(font) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                ),
                border = BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("font_option_${font.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = font.label,
                            fontFamily = font.toFontFamily(),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Q W E R T Y · 1 2 3 · ? !",
                            fontFamily = font.toFontFamily(),
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Selected",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShapeSection(
    settings: KeyboardSettings,
    onCornerRadiusChange: (Float) -> Unit,
    onOpacityChange: (Float) -> Unit,
    onHeightScaleChange: (KeyboardHeightScale) -> Unit,
    onNumberRowToggle: (Boolean) -> Unit,
    onBordersToggle: (Boolean) -> Unit,
    onShadowToggle: (Boolean) -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SliderControlRow(
                label = stringResource(R.string.label_corner_radius),
                valueText = "${settings.cornerRadiusDp.roundToInt()} dp",
                value = settings.cornerRadiusDp,
                range = 2f..22f,
                onValueChange = onCornerRadiusChange
            )

            SliderControlRow(
                label = stringResource(R.string.label_key_opacity),
                valueText = "${(settings.keyOpacity * 100).roundToInt()}%",
                value = settings.keyOpacity,
                range = 0.35f..1.0f,
                onValueChange = onOpacityChange
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.label_key_height),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KeyboardHeightScale.entries.forEach { scale ->
                        val selected = settings.heightScale == scale
                        Surface(
                            onClick = { onHeightScaleChange(scale) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = scale.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }
            }

            ToggleSettingRow(
                title = stringResource(R.string.label_number_row),
                subtitle = "Dedicated 1–0 row above letters",
                checked = settings.showNumberRow,
                onCheckedChange = onNumberRowToggle
            )
            ToggleSettingRow(
                title = stringResource(R.string.label_key_borders),
                subtitle = "Accent outline glow around keycaps",
                checked = settings.showKeyBorders,
                onCheckedChange = onBordersToggle
            )
            ToggleSettingRow(
                title = stringResource(R.string.label_key_shadow),
                subtitle = "Subtle tactile elevation beneath keys",
                checked = settings.showKeyShadow,
                onCheckedChange = onShadowToggle
            )
        }
    }
}

@Composable
private fun FeelAndMediaSection(
    settings: KeyboardSettings,
    onHapticToggle: (Boolean) -> Unit,
    onSoundToggle: (Boolean) -> Unit,
    onPopupToggle: (Boolean) -> Unit,
    onAutoCapsToggle: (Boolean) -> Unit,
    onDoubleSpaceToggle: (Boolean) -> Unit,
    onImportCustomGif: () -> Unit,
    onResetDefault: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ToggleSettingRow(
                title = stringResource(R.string.label_haptics),
                subtitle = "Crisp tactile pulse on every keycap tap",
                checked = settings.hapticEnabled,
                onCheckedChange = onHapticToggle
            )
            ToggleSettingRow(
                title = stringResource(R.string.label_sound),
                subtitle = "System key press click audio",
                checked = settings.soundEnabled,
                onCheckedChange = onSoundToggle
            )
            ToggleSettingRow(
                title = stringResource(R.string.label_popup),
                subtitle = "Floating character preview above pressed key",
                checked = settings.keyPopupEnabled,
                onCheckedChange = onPopupToggle
            )
            ToggleSettingRow(
                title = stringResource(R.string.label_autocaps),
                subtitle = "Capitalize first letter of sentences",
                checked = settings.autoCapsEnabled,
                onCheckedChange = onAutoCapsToggle
            )
            ToggleSettingRow(
                title = stringResource(R.string.label_double_space),
                subtitle = "Double-tap Space to insert period",
                checked = settings.doubleSpacePeriodEnabled,
                onCheckedChange = onDoubleSpaceToggle
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onImportCustomGif,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GifBox,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_import_gif),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = onResetDefault,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = stringResource(R.string.action_reset_theme))
                }
            }
        }
    }
}

@Composable
private fun SliderControlRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

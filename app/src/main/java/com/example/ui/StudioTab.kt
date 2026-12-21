package com.example.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.InputMethodMode
import com.example.data.LanguageMode
import com.example.ui.theme.EcoAmber
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LiquidGlassPill
import com.example.ui.theme.ShieldEmerald
import com.example.viewmodel.DataUiState
import com.example.viewmodel.LuminaViewModel
import com.example.voice.VoiceInputController
import com.example.voice.VoiceInputState

@Composable
fun StudioTab(
    viewModel: LuminaViewModel,
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val settings by viewModel.activeSettings.collectAsStateWithLifecycle()
    val featurePrefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()
    val playground by viewModel.playground.collectAsStateWithLifecycle()
    val aiAssistState by viewModel.aiAssistState.collectAsStateWithLifecycle()
    val inlineTranslateState by viewModel.inlineTranslateState.collectAsStateWithLifecycle()
    val recentEmojis by viewModel.recentEmojis.collectAsStateWithLifecycle()
    val clipboardItems by viewModel.clipboardItems.collectAsStateWithLifecycle()
    val freshClipboardChip by viewModel.freshClipboardChip.collectAsStateWithLifecycle()
    val shortcutsState by viewModel.activeShortcutsState.collectAsStateWithLifecycle()
    val imeStatus by viewModel.imeStatus.collectAsStateWithLifecycle()

    val shortcutList = (shortcutsState as? DataUiState.Success)?.data.orEmpty()
    val inputMode = InputMethodMode.fromRaw(settings.inputMethod)
    val langMode = LanguageMode.fromRaw(settings.languageMode)

    // Native Android Voice Typing Controller (SpeechRecognizer)
    val voiceController = remember(context) {
        VoiceInputController(
            context = context,
            onFinalText = { spoken -> viewModel.onVoiceFinalResult(spoken) }
        )
    }
    val voiceState by voiceController.state.collectAsStateWithLifecycle()
    var permissionDeniedNote by remember { mutableStateOf<String?>(null) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedNote = null
            voiceController.startListening(langMode)
        } else {
            permissionDeniedNote = "Cần cấp quyền Micro để nhập liệu bằng giọng nói."
        }
    }

    DisposableEffect(lifecycleOwner, context, voiceController) {
        viewModel.refreshImeStatus(context)
        viewModel.syncSystemClipboard(context)
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.refreshImeStatus(context)
                    viewModel.syncSystemClipboard(context)
                }
                Lifecycle.Event.ON_PAUSE -> {
                    voiceController.stopListening()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            voiceController.release()
        }
    }

    val handleVoiceToggle = {
        if (voiceState is VoiceInputState.Listening) {
            voiceController.stopListening()
        } else {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                permissionDeniedNote = null
                voiceController.startListening(langMode)
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Scrollable Area: Compact Header + Optional IME Banner + Voice Feedback + Live Editor
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "LuminaKey",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Gboard Full • ${inputMode.label} • ${langMode.displayLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (settings.ecoBatteryMode) {
                            LiquidGlassPill(selected = true) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.BatterySaver,
                                        contentDescription = "Tiết kiệm pin",
                                        tint = EcoAmber,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Eco",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EcoAmber
                                    )
                                }
                            }
                        }
                        LiquidGlassPill(selected = imeStatus.isSelectedDefault) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (imeStatus.isSelectedDefault) {
                                        Icons.Rounded.CheckCircle
                                    } else {
                                        Icons.Rounded.Keyboard
                                    },
                                    contentDescription = "Trạng thái bàn phím hệ thống",
                                    tint = if (imeStatus.isSelectedDefault) ShieldEmerald else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (imeStatus.isSelectedDefault) "IME Bật" else "IME",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("studio_open_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Mở cài đặt bàn phím",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Voice Error / Permission Banner
                val voiceErrorText = permissionDeniedNote ?: (voiceState as? VoiceInputState.Error)?.message
                AnimatedVisibility(visible = voiceErrorText != null) {
                    if (voiceErrorText != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.9f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MicOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = voiceErrorText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        permissionDeniedNote = null
                                        voiceController.clearError()
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Đóng thông báo giọng nói",
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Compact System Keyboard Activation Banner
                if (!imeStatus.isSelectedDefault) {
                    LiquidGlassCard(
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Kích hoạt bàn phím hệ thống LuminaKey",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        context.startActivity(
                                            Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                        )
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("ime_enable_settings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (imeStatus.isEnabledInSystem) "1. Đã bật ✓" else "1. Bật IME",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                                Button(
                                    onClick = {
                                        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                                        imm?.showInputMethodPicker()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("ime_select_picker_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SwapHoriz,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "2. Chọn mặc định",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                }

                // Live Interactive Editor Card with Movable Cursor & Selection Highlight
                LiquidGlassCard(
                    shape = RoundedCornerShape(22.dp),
                    elevated = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 140.dp)
                        .testTag("live_editor_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (playground.isSensitivePreviewMode) {
                                        Icons.Rounded.Lock
                                    } else {
                                        Icons.Rounded.Keyboard
                                    },
                                    contentDescription = null,
                                    tint = if (playground.isSensitivePreviewMode) ShieldEmerald else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (playground.isSensitivePreviewMode) {
                                        "Ô Mật Khẩu (Bảo mật)"
                                    } else {
                                        "Khung gõ thử trực tiếp"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (playground.isSensitivePreviewMode) ShieldEmerald else MaterialTheme.colorScheme.primary
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    onClick = { viewModel.toggleSensitivePreviewMode() },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (playground.isSensitivePreviewMode) {
                                        ShieldEmerald.copy(alpha = 0.16f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (playground.isSensitivePreviewMode) ShieldEmerald else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.testTag("toggle_sensitive_demo_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Password,
                                            contentDescription = "Thử ô mật khẩu",
                                            tint = if (playground.isSensitivePreviewMode) ShieldEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Mật khẩu",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (playground.isSensitivePreviewMode) ShieldEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = { viewModel.loadSampleVietnameseText() },
                                    modifier = Modifier.testTag("load_sample_text_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = "Nạp câu mẫu thử AI",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { viewModel.clearPlaygroundText() },
                                    modifier = Modifier.testTag("clear_editor_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteSweep,
                                        contentDescription = "Xóa văn bản",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // Composing & Committed Text with Live Cursor + Text Selection Highlight
                        val selectionHighlight = MaterialTheme.colorScheme.primaryContainer
                        val onSelectionHighlight = MaterialTheme.colorScheme.onPrimaryContainer
                        val displayAnnotated = buildAnnotatedString {
                            if (playground.fullDisplayText.isEmpty()) {
                                withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) {
                                    append("Gõ Telex/VNI, lướt ngón tay để Glide Typing, kéo trái phím Xóa để xóa từ, hoặc mở Dịch, Bảng nhớ tạm, Micro ngay trên thanh công cụ...")
                                }
                            } else if (playground.isSensitivePreviewMode) {
                                withStyle(
                                    SpanStyle(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                ) {
                                    append("•".repeat(playground.beforeCursorText.length + playground.composingWord.length))
                                }
                                withStyle(SpanStyle(color = ShieldEmerald, fontWeight = FontWeight.Bold)) {
                                    append("│")
                                }
                                withStyle(
                                    SpanStyle(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                ) {
                                    append("•".repeat(playground.afterCursorText.length))
                                }
                            } else {
                                val selRange = playground.selectionRange
                                if (selRange != null && playground.composingWord.isEmpty()) {
                                    val committed = playground.committedText
                                    val start = selRange.first.coerceIn(0, committed.length)
                                    val endExclusive = (selRange.last + 1).coerceIn(start, committed.length)
                                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurface)) {
                                        append(committed.substring(0, start))
                                    }
                                    withStyle(
                                        SpanStyle(
                                            background = selectionHighlight,
                                            color = onSelectionHighlight,
                                            fontWeight = FontWeight.Medium
                                        )
                                    ) {
                                        append(committed.substring(start, endExclusive))
                                    }
                                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)) {
                                        append("│")
                                    }
                                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurface)) {
                                        append(committed.substring(endExclusive))
                                    }
                                } else {
                                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurface)) {
                                        append(playground.beforeCursorText)
                                    }
                                    if (playground.composingWord.isNotEmpty()) {
                                        withStyle(
                                            SpanStyle(
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.SemiBold,
                                                textDecoration = TextDecoration.Underline
                                            )
                                        ) {
                                            append(playground.composingWord)
                                        }
                                    }
                                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)) {
                                        append("│")
                                    }
                                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurface)) {
                                        append(playground.afterCursorText)
                                    }
                                }
                            }
                        }

                        Text(
                            text = displayAnnotated,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 60.dp)
                                .testTag("live_editor_text")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val wordCount = playground.fullDisplayText
                                .trim()
                                .split(Regex("\\s+"))
                                .count { it.isNotEmpty() }
                            Text(
                                text = "$wordCount từ • ${playground.fullDisplayText.length} ký tự",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (playground.selectionAnchor != null) {
                                    "Đang chọn văn bản • Dùng D-pad"
                                } else {
                                    "Lướt gõ · Kéo ⌫ xóa từ · Giọng nói"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Docked or Floating Gboard-Full Liquid Glass Keyboard
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.BottomCenter
            ) {
                LiquidGlassKeyboard(
                    settings = settings,
                    featurePrefs = featurePrefs,
                    isShifted = playground.isShifted,
                    isCapsLock = playground.isCapsLock,
                    isSymbolsLayer = playground.isSymbolsLayer,
                    panelMode = playground.panelMode,
                    isToolbarPinned = playground.isToolbarPinned,
                    isSensitiveField = playground.isSensitivePreviewMode,
                    isSelectionActive = playground.selectionAnchor != null,
                    suggestions = playground.localSuggestions,
                    aiSuggestions = playground.aiSuggestions,
                    spellFix = playground.spellFixSuggestion,
                    matchingShortcutExpansion = playground.matchingShortcutExpansion,
                    freshClipboardChip = freshClipboardChip,
                    lastDeletedWordUndo = playground.lastDeletedWordUndo,
                    isFetchingAiSuggestions = playground.isFetchingAiSuggestions,
                    aiAssistState = aiAssistState,
                    inlineTranslateState = inlineTranslateState,
                    voiceState = voiceState,
                    recentEmojis = recentEmojis,
                    shortcuts = shortcutList,
                    clipboardItems = clipboardItems,
                    showAiControls = true,
                    onCharKey = viewModel::onKeyCharacter,
                    onPunctuationKey = viewModel::onPunctuationPressed,
                    onGlideWord = viewModel::onGlideWordDecoded,
                    onBackspace = viewModel::onBackspacePressed,
                    onDeleteWord = viewModel::onDeleteWord,
                    onUndoDeletedWord = viewModel::onUndoDeletedWord,
                    onSpace = viewModel::onSpacePressed,
                    onCursorMove = { delta -> viewModel.moveCursor(delta, extendSelection = false) },
                    onEnter = viewModel::onEnterPressed,
                    onShift = viewModel::onShiftPressed,
                    onToggleToolbar = viewModel::toggleToolbarPinned,
                    onSelectPanel = viewModel::setPanelMode,
                    onToggleSymbols = viewModel::toggleSymbolsLayer,
                    onToggleInputMethod = viewModel::toggleInputMethod,
                    onCycleLanguage = viewModel::cycleLanguageMode,
                    onSetOneHanded = viewModel::setOneHandedMode,
                    onToggleIncognito = viewModel::toggleIncognitoMode,
                    onToggleFloating = viewModel::toggleFloatingMode,
                    onHeightScaleChange = viewModel::setKeyboardHeightDirect,
                    onVoiceToggle = handleVoiceToggle,
                    onSuggestionClick = viewModel::onSuggestionPicked,
                    onEmojiClick = viewModel::onEmojiSelected,
                    onQuickShortcutInsert = viewModel::onQuickShortcutInsert,
                    onClipboardPaste = viewModel::pasteClipboardText,
                    onClipboardTogglePin = viewModel::togglePinClipboardItem,
                    onClipboardDelete = viewModel::deleteClipboardItem,
                    onClipboardAddManual = { text -> viewModel.addManualClipboardItem(text, pinned = true) },
                    onClipboardClearUnpinned = viewModel::clearUnpinnedClipboardItems,
                    onClipboardToggleEnabled = { enabled ->
                        viewModel.updateGboardFeaturePrefs { it.copy(clipboardHistoryEnabled = enabled) }
                    },
                    onTextEditAction = { action -> viewModel.onTextEditAction(action, context) },
                    onTranslateSourceSelect = viewModel::setTranslateSourceLang,
                    onTranslateTargetSelect = viewModel::setTranslateTargetLang,
                    onTranslateSwap = viewModel::swapTranslateLanguages,
                    onTranslateInsert = viewModel::insertTranslatedText,
                    onTranslateClear = viewModel::clearInlineTranslate,
                    onRunAiAction = viewModel::runDeepAiAssist,
                    onApplyAiResult = viewModel::applyAiAssistResult,
                    onDismissAiResult = viewModel::dismissAiAssistResult,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }
}

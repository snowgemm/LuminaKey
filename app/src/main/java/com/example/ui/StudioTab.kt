package com.example.ui

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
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
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Lock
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
import com.example.viewmodel.LuminaViewModel

@Composable
fun StudioTab(
    viewModel: LuminaViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val settings by viewModel.activeSettings.collectAsStateWithLifecycle()
    val playground by viewModel.playground.collectAsStateWithLifecycle()
    val aiAssistState by viewModel.aiAssistState.collectAsStateWithLifecycle()
    val recentEmojis by viewModel.recentEmojis.collectAsStateWithLifecycle()
    val imeStatus by viewModel.imeStatus.collectAsStateWithLifecycle()

    DisposableEffect(lifecycleOwner, context) {
        viewModel.refreshImeStatus(context)
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshImeStatus(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val inputMode = InputMethodMode.fromRaw(settings.inputMethod)
    val langMode = LanguageMode.fromRaw(settings.languageMode)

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
            // Top Scrollable Area: IME Setup Card + Live Liquid Glass Editor
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "LuminaKey Studio",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Gõ thử trực tiếp • ${inputMode.label} • ${langMode.displayLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (settings.ecoBatteryMode) {
                            LiquidGlassPill(selected = true) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.BatterySaver,
                                        contentDescription = "Tiết kiệm pin",
                                        tint = EcoAmber,
                                        modifier = Modifier.size(14.dp)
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
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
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
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (imeStatus.isSelectedDefault) "IME Bật" else "IME",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // System Keyboard Activation Banner (shown whenever not yet selected as default IME)
                if (!imeStatus.isSelectedDefault) {
                    LiquidGlassCard(
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Kích hoạt LuminaKey cho toàn hệ thống Android",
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
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("ime_enable_settings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (imeStatus.isEnabledInSystem) "1. Đã bật ✓" else "1. Bật bàn phím",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                                Button(
                                    onClick = {
                                        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                                        imm?.showInputMethodPicker()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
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
                                        modifier = Modifier.size(16.dp)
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

                // Live Interactive Liquid Glass Editor Card
                LiquidGlassCard(
                    shape = RoundedCornerShape(24.dp),
                    elevated = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 148.dp)
                        .testTag("live_editor_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                        Icons.Rounded.AutoAwesome
                                    },
                                    contentDescription = null,
                                    tint = if (playground.isSensitivePreviewMode) ShieldEmerald else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (playground.isSensitivePreviewMode) {
                                        "Ô Mật Khẩu Mô Phỏng (Bảo mật)"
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
                                            text = "Ô mật khẩu",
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

                        // Composing & Committed Text Display
                        val displayAnnotated = buildAnnotatedString {
                            if (playground.fullDisplayText.isEmpty()) {
                                withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) {
                                    append("Thử gõ Telex (vd: tiengs Vieetj, dc + Space) hoặc VNI (vd: tie6ng1 Vie6t5), rồi chạm AI Viết...")
                                }
                            } else if (playground.isSensitivePreviewMode) {
                                withStyle(
                                    SpanStyle(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                ) {
                                    append("•".repeat(playground.fullDisplayText.length))
                                }
                            } else {
                                withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurface)) {
                                    append(playground.committedText)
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
                            }
                        }

                        Text(
                            text = displayAnnotated,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 64.dp)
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
                                text = if (inputMode == InputMethodMode.TELEX) {
                                    "Telex: s f r x j · aa ee oo w dd"
                                } else {
                                    "VNI: 1 2 3 4 5 · 6 7 8 9"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Docked Tactile Liquid Glass Keyboard
            LiquidGlassKeyboard(
                settings = settings,
                isShifted = playground.isShifted,
                isCapsLock = playground.isCapsLock,
                isSymbolsLayer = playground.isSymbolsLayer,
                isEmojiDrawerOpen = playground.isEmojiDrawerOpen,
                isAiPanelOpen = playground.isAiPanelOpen,
                isSensitiveField = playground.isSensitivePreviewMode,
                suggestions = playground.localSuggestions,
                aiSuggestions = playground.aiSuggestions,
                spellFix = playground.spellFixSuggestion,
                matchingShortcutExpansion = playground.matchingShortcutExpansion,
                isFetchingAiSuggestions = playground.isFetchingAiSuggestions,
                aiAssistState = aiAssistState,
                recentEmojis = recentEmojis,
                showAiControls = true,
                onCharKey = viewModel::onKeyCharacter,
                onPunctuationKey = viewModel::onPunctuationPressed,
                onBackspace = viewModel::onBackspacePressed,
                onSpace = viewModel::onSpacePressed,
                onEnter = viewModel::onEnterPressed,
                onShift = viewModel::onShiftPressed,
                onToggleSymbols = viewModel::toggleSymbolsLayer,
                onToggleEmoji = viewModel::toggleEmojiDrawer,
                onToggleAiPanel = viewModel::toggleAiPanel,
                onToggleInputMethod = viewModel::toggleInputMethod,
                onCycleLanguage = viewModel::cycleLanguageMode,
                onSetOneHanded = viewModel::setOneHandedMode,
                onToggleIncognito = viewModel::toggleIncognitoMode,
                onSuggestionClick = viewModel::onSuggestionPicked,
                onEmojiClick = viewModel::onEmojiSelected,
                onRunAiAction = viewModel::runDeepAiAssist,
                onApplyAiResult = viewModel::applyAiAssistResult,
                onDismissAiResult = viewModel::dismissAiAssistResult,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

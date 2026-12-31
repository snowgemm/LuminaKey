package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.GppGood
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.LegalClause
import com.example.data.LegalPolicyDocument
import com.example.data.LegalPolicyRepository
import com.example.ui.components.ChoiceChip
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.theme.LocalLumina
import java.util.Locale

@Composable
private fun rememberDeviceLegalLanguageCode(): String {
    val config = LocalConfiguration.current
    val localeTag = remember(config) {
        val locales = config.locales
        val primary = if (!locales.isEmpty) locales[0] else Locale.getDefault()
        primary?.toLanguageTag() ?: Locale.getDefault().toLanguageTag()
    }
    return remember(localeTag) { LegalPolicyRepository.resolveLanguageCode(localeTag) }
}

/**
 * Mandatory first-launch blocking consent gate shown inside MainActivity before the user can enter
 * onboarding or app settings. Automatically follows the device's system language (fallback English)
 * and exits the app if declined.
 */
@Composable
internal fun FirstLaunchLegalConsentDialog(
    onAgree: () -> Unit,
    onDeclineAndExit: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalLumina.current
    val deviceLang = rememberDeviceLegalLanguageCode()
    var readingFull by rememberSaveable { mutableStateOf(false) }
    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    val doc = remember(context, deviceLang) { LegalPolicyRepository.load(context, deviceLang) }

    // Full-screen solid backdrop so the app content never peeks through before consent.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.bed)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("legal_consent_gate_backdrop")
    ) {
        Dialog(
            onDismissRequest = {
                if (readingFull) readingFull = false else onDeclineAndExit()
            },
            properties = DialogProperties(
                dismissOnBackPress = false,
                dismissOnClickOutside = false,
                usePlatformDefaultWidth = false
            )
        ) {
            BackHandler {
                if (readingFull) {
                    readingFull = false
                } else {
                    onDeclineAndExit()
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = tokens.key,
                    border = BorderStroke(1.dp, tokens.hairline),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .fillMaxHeight(if (readingFull) 0.92f else 0.86f)
                        .testTag("legal_consent_dialog")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (readingFull) Icons.Outlined.Description else Icons.Outlined.GppGood,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = doc.popupTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.ink
                                )
                                Text(
                                    text = "${doc.version} (${doc.effectiveDate})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tokens.ink2
                                )
                            }
                        }

                        if (readingFull) {
                            LegalTwoTabSwitcher(
                                doc = doc,
                                activeTab = activeTab,
                                onSelectTab = { activeTab = it }
                            )
                            val clauses = if (activeTab == 0) doc.privacySections else doc.termsSections
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                clauses.forEach { clause ->
                                    LegalClauseCard(clause)
                                }
                                Spacer(Modifier.height(4.dp))
                            }
                            TextButton(
                                onClick = { readingFull = false },
                                modifier = Modifier
                                    .align(Alignment.Start)
                                    .heightIn(min = 48.dp)
                                    .testTag("legal_consent_back_summary")
                            ) {
                                Text(doc.backToSummaryButton, color = MaterialTheme.colorScheme.primary)
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = doc.popupSubtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.ink2
                                )
                                doc.popupSummaryBullets.forEachIndexed { index, bullet ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = tokens.fnKey,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .padding(top = 2.dp)
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "${index + 1}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            Text(
                                                text = bullet,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = tokens.ink,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                                TextButton(
                                    onClick = { readingFull = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("legal_consent_view_full")
                                ) {
                                    Text(
                                        text = doc.viewFullButton,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryButton(
                                text = doc.agreeButton,
                                onClick = onAgree,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("legal_consent_agree")
                            )
                            SecondaryButton(
                                text = doc.declineButton,
                                onClick = onDeclineAndExit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("legal_consent_decline")
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-screen offline Legal Policy & Terms reader reachable anytime from Settings -> Privacy.
 * Automatically renders only in the phone's active system language (fallback English).
 */
@Composable
internal fun LegalPolicyScreen(
    acceptedVersion: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tokens = LocalLumina.current
    val deviceLang = rememberDeviceLegalLanguageCode()
    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    val doc = remember(context, deviceLang) { LegalPolicyRepository.load(context, deviceLang) }
    val clauses = if (activeTab == 0) doc.privacySections else doc.termsSections

    ScrollScreen(modifier = modifier.testTag("legal_policy_screen")) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = tokens.key,
            border = BorderStroke(1.dp, tokens.hairline),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = doc.popupTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.ink
                )
                Text(
                    text = "${doc.version} (${doc.effectiveDate})",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.ink2
                )
                LegalTwoTabSwitcher(
                    doc = doc,
                    activeTab = activeTab,
                    onSelectTab = { activeTab = it }
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            clauses.forEach { clause ->
                LegalClauseCard(clause)
            }
        }
    }
}

@Composable
private fun LegalTwoTabSwitcher(
    doc: LegalPolicyDocument,
    activeTab: Int,
    onSelectTab: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ChoiceChip(
            text = "${doc.privacyTabTitle} (${doc.privacySections.size})",
            selected = activeTab == 0,
            onClick = { onSelectTab(0) }
        )
        ChoiceChip(
            text = "${doc.termsTabTitle} (${doc.termsSections.size})",
            selected = activeTab == 1,
            onClick = { onSelectTab(1) }
        )
    }
}

@Composable
private fun LegalClauseCard(clause: LegalClause) {
    val tokens = LocalLumina.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = tokens.fnKey,
        border = BorderStroke(1.dp, tokens.hairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = clause.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = tokens.ink
            )
            Text(
                text = clause.body,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.ink2
            )
        }
    }
}

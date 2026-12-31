package com.example.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.automirrored.outlined.ShortText
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.WebLookupUiState
import com.example.engine.WebReaderArticle
import com.example.engine.WebSearchResultItem
import com.example.ui.theme.LocalLumina

/**
 * Lightweight pure-HTTP in-keyboard Web Search & Reader panel (< 2 MB RAM, zero WebView,
 * zero browsing history saved). Renders inline above QWERTY while typing a query/URL, or
 * fills the panel area cleanly when reading an article.
 */
@Composable
internal fun WebBrowserPanel(
    query: String,
    isInputActive: Boolean,
    lookupState: WebLookupUiState,
    privacyBlocked: Boolean,
    compact: Boolean,
    onActivateInput: () -> Unit,
    onSubmitQuery: () -> Unit,
    onClearQuery: () -> Unit,
    onOpenArticle: (String) -> Unit,
    onBackToResults: () -> Unit,
    onInsertText: (String) -> Unit,
    onOpenExternal: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLumina.current
    val colors = MaterialTheme.colorScheme
    val cursorAlpha by rememberInfiniteTransition(label = "web_cursor").animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
        label = "web_cursor_alpha"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(tokens.bed)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .testTag("web_browser_panel"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Search / URL bar (internal buffer -> zero focus theft, full Telex/VNI typing)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(tokens.key)
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val isReaderWithBack = lookupState is WebLookupUiState.Reader && lookupState.previousResults != null
            IconButton(
                onClick = {
                    if (isReaderWithBack) onBackToResults() else onClose()
                },
                modifier = Modifier.testTag("web_browser_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = if (isReaderWithBack) "Quay lại kết quả" else "Đóng tìm web",
                    tint = tokens.ink,
                    modifier = Modifier.size(20.dp)
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onActivateInput)
                    .padding(horizontal = 4.dp)
                    .testTag("web_browser_query_field"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (query.isEmpty()) {
                    if (isInputActive) {
                        Box(
                            Modifier
                                .width(2.dp)
                                .height(16.dp)
                                .alpha(cursorAlpha)
                                .background(colors.primary)
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        text = "Nhập từ khóa hoặc địa chỉ web...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.ink2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = query,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = tokens.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isInputActive) {
                        Spacer(Modifier.width(2.dp))
                        Box(
                            Modifier
                                .width(2.dp)
                                .height(16.dp)
                                .alpha(cursorAlpha)
                                .background(colors.primary)
                        )
                    }
                }
            }

            if (query.isNotEmpty()) {
                IconButton(
                    onClick = onClearQuery,
                    modifier = Modifier.testTag("web_browser_clear_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Xóa từ khóa tìm kiếm",
                        tint = tokens.ink2,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            IconButton(
                onClick = onSubmitQuery,
                enabled = !privacyBlocked && query.isNotBlank(),
                modifier = Modifier.testTag("web_browser_search_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = "Tìm kiếm trên web",
                    tint = if (!privacyBlocked && query.isNotBlank()) colors.primary else tokens.ink2,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (privacyBlocked) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = tokens.key,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("web_browser_privacy_blocked")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Public,
                        contentDescription = null,
                        tint = tokens.ink2,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Chế độ ẩn danh, không dùng mạng hoặc chế độ thi đang tắt tìm web.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.ink2
                    )
                }
            }
            return
        }

        val bodyHeightModifier = if (isInputActive) {
            Modifier.height(if (compact) 86.dp else 148.dp)
        } else {
            Modifier.weight(1f)
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(bodyHeightModifier)
        ) {
            when (lookupState) {
                WebLookupUiState.Idle -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Gõ từ khóa hoặc dán liên kết, rồi bấm phím Tìm. Không lưu lịch sử duyệt.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.ink2,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }

                is WebLookupUiState.Loading -> {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = colors.primary
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = lookupState.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.ink
                        )
                    }
                }

                is WebLookupUiState.Results -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("web_browser_results_list"),
                        contentPadding = PaddingValues(bottom = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(lookupState.items, key = { it.url }) { item ->
                            WebResultRow(
                                item = item,
                                onOpen = { onOpenArticle(item.url) },
                                onInsertLink = { onInsertText(item.url) }
                            )
                        }
                    }
                }

                is WebLookupUiState.Reader -> {
                    WebReaderCard(
                        article = lookupState.article,
                        onInsertLink = { onInsertText(lookupState.article.url) },
                        onInsertSummary = {
                            val snippet = "${lookupState.article.title} — ${lookupState.article.summary}\n${lookupState.article.url}"
                            onInsertText(snippet)
                        },
                        onOpenExternal = { onOpenExternal(lookupState.article.url) }
                    )
                }

                is WebLookupUiState.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = lookupState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.error,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!lookupState.fallbackUrl.isNullOrBlank()) {
                            Spacer(Modifier.height(6.dp))
                            WebActionChip(
                                label = "Mở trình duyệt",
                                icon = Icons.AutoMirrored.Outlined.OpenInNew,
                                onClick = { onOpenExternal(lookupState.fallbackUrl) },
                                tag = "web_browser_error_open_external"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WebResultRow(
    item: WebSearchResultItem,
    onOpen: () -> Unit,
    onInsertLink: () -> Unit
) {
    val tokens = LocalLumina.current
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(14.dp),
        color = tokens.key,
        border = if (item.isWikipediaSummary) BorderStroke(1.dp, colors.primary.copy(alpha = 0.35f)) else null,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("web_result_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.displayDomain,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.snippet.isNotBlank()) {
                    Text(
                        text = item.snippet,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.ink2,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = onInsertLink,
                modifier = Modifier.testTag("web_result_insert_link")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Link,
                    contentDescription = "Chèn liên kết ${item.title}",
                    tint = tokens.ink,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun WebReaderCard(
    article: WebReaderArticle,
    onInsertLink: () -> Unit,
    onInsertSummary: () -> Unit,
    onOpenExternal: () -> Unit
) {
    val tokens = LocalLumina.current
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.key)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("web_reader_view"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = article.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = tokens.ink
            )
            Text(
                text = article.displayDomain,
                style = MaterialTheme.typography.labelSmall,
                color = colors.primary
            )
            if (!article.notice.isNullOrBlank()) {
                Text(
                    text = article.notice,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.secondary
                )
            }
            if (article.paragraphs.isEmpty()) {
                Text(
                    text = article.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.ink
                )
            } else {
                article.paragraphs.forEach { para ->
                    Text(
                        text = para,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.ink
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WebActionChip(
                label = "Chèn liên kết",
                icon = Icons.Outlined.Link,
                onClick = onInsertLink,
                tag = "web_reader_insert_link",
                modifier = Modifier.weight(1f)
            )
            WebActionChip(
                label = "Chèn tóm tắt",
                icon = Icons.AutoMirrored.Outlined.ShortText,
                onClick = onInsertSummary,
                tag = "web_reader_insert_summary",
                modifier = Modifier.weight(1f)
            )
            WebActionChip(
                label = "Mở trình duyệt",
                icon = Icons.AutoMirrored.Outlined.OpenInNew,
                onClick = onOpenExternal,
                tag = "web_reader_open_external",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun WebActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = colors.secondaryContainer,
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = colors.onSecondaryContainer,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSecondaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

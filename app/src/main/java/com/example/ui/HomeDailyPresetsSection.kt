package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.PanToolAlt
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.TextIncrease
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DailyPreset
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyboardSettings
import com.example.ui.theme.LocalLumina

private fun DailyPreset.icon(): ImageVector = when (this) {
    DailyPreset.DAILY_CHAT -> Icons.Outlined.Forum
    DailyPreset.FAST_COMPACT -> Icons.Outlined.Speed
    DailyPreset.LARGE_CLEAR -> Icons.Outlined.TextIncrease
    DailyPreset.ONE_HAND_LIGHT -> Icons.Outlined.PanToolAlt
}

/**
 * Lưới 2×2 cân đối tuyệt đối (cùng chiều cao, cùng bo góc 20.dp, cùng lề 16.dp)
 * giúp người dùng mới chọn nhanh bộ cài đặt phù hợp nhu cầu hằng ngày.
 */
@Composable
internal fun DailyPresetsSection(
    settings: KeyboardSettings,
    prefs: GboardFeaturePrefs,
    onApply: (DailyPreset) -> Unit,
    modifier: Modifier = Modifier
) {
    val lumina = LocalLumina.current
    val rows = DailyPreset.entries.chunked(2)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HomeSectionHeader(
            title = "Bộ cài đặt dùng hằng ngày",
            subtitle = "Chạm một ô để chỉnh nhanh kích thước và kiểu gõ, vẫn giữ nguyên chủ đề"
        )
        rows.forEach { pair ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { preset ->
                    val selected = preset.matches(settings, prefs)
                    DailyPresetCard(
                        preset = preset,
                        selected = selected,
                        onClick = { onApply(preset) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("daily_preset_${preset.name.lowercase()}")
                    )
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
internal fun HomeSectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    val lumina = LocalLumina.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = lumina.ink,
            modifier = Modifier.semantics { heading() }
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = lumina.ink2
            )
        }
    }
}

@Composable
private fun DailyPresetCard(
    preset: DailyPreset,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lumina = LocalLumina.current
    val bg = if (selected) MaterialTheme.colorScheme.primaryContainer else lumina.key
    val fg = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else lumina.ink
    val sub = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.84f) else lumina.ink2
    val border = if (selected) {
        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(1.dp, lumina.hairline)
    }

    Surface(
        color = bg,
        shape = RoundedCornerShape(20.dp),
        border = border,
        modifier = modifier
            .heightIn(min = 96.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = preset.icon(),
                    contentDescription = preset.title,
                    tint = if (selected) MaterialTheme.colorScheme.primary else lumina.ink,
                    modifier = Modifier.size(20.dp)
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = "Đang dùng bộ này",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = preset.title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = fg,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = preset.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = sub,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

package com.example.ui.components

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalLumina

/** Dòng cài đặt trơn, cao từ 64 dp: tên ở trên, một câu giải thích ở dưới. */
@Composable
fun SettingRow(
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    quiet: Boolean = false,
    changed: Boolean = false,
    trailing: @Composable (() -> Unit)? = null
) {
    val tokens = LocalLumina.current
    Row(
        modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = tokens.ink, modifier = Modifier.size(24.dp))
        // 3 dp để dấu chồng ở dòng dưới không chạm dấu nặng ở dòng trên.
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            RowTitle(title, changed, if (quiet) tokens.ink2 else tokens.ink)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.ink2)
            }
        }
        trailing?.invoke()
    }
}

/** Tên dòng, kèm chấm màu nhấn khi người dùng đã đổi khỏi mặc định. */
@Composable
fun RowTitle(title: String, changed: Boolean, color: Color = LocalLumina.current.ink, modifier: Modifier = Modifier) {
    val tokens = LocalLumina.current
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = color, modifier = Modifier.weight(1f, fill = false))
        if (changed) {
            Box(
                Modifier.size(8.dp).background(tokens.accent, CircleShape).border(1.dp, tokens.ink.copy(alpha = 0.35f), CircleShape)
                    .semantics { contentDescription = "Đã đổi" }
            )
        }
    }
}

/** Mở một màn hình hoặc tờ khác, dòng dưới là giá trị hiện tại. */
@Composable
fun ValueRow(
    title: String,
    value: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    showArrow: Boolean = icon == null,
    quiet: Boolean = false,
    changed: Boolean = false,
    trailingIcon: ImageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight
) {
    val tokens = LocalLumina.current
    SettingRow(
        title, value, modifier.clickable(role = Role.Button, onClick = onClick), icon, quiet, changed,
        trailing = if (showArrow) {
            { Icon(trailingIcon, contentDescription = null, tint = tokens.ink2, modifier = Modifier.size(22.dp)) }
        } else {
            null
        }
    )
}

@Composable
fun SwitchRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    changed: Boolean = false
) {
    SettingRow(
        title, subtitle,
        modifier.toggleable(checked, role = Role.Switch, onValueChange = onCheckedChange),
        icon, changed = changed,
        trailing = { LuminaSwitch(checked, onCheckedChange = null) }
    )
}

/** Tên của một màn hình. [onBack] chỉ có ở màn hình con. */
@Composable
fun ScreenTitle(
    text: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 72.dp).padding(start = if (onBack == null) 20.dp else 12.dp, end = 16.dp, top = 12.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) BackButton(onBack, Modifier.padding(end = 8.dp))
        Text(
            text, style = if (onBack == null) MaterialTheme.typography.displaySmall else MaterialTheme.typography.headlineMedium, color = LocalLumina.current.ink,
            modifier = Modifier.weight(1f).semantics { heading() }
        )
        actions()
    }
}

@Composable
private fun BackButton(onBack: () -> Unit, modifier: Modifier = Modifier) {
    RoundButton(Icons.AutoMirrored.Outlined.ArrowBack, "Quay lại", onBack, modifier)
}

/** Đầu một bảng trong bàn phím: mũi tên về và tên bảng. */
@Composable
fun PanelHeader(text: String, onBack: () -> Unit, modifier: Modifier = Modifier, actions: @Composable RowScope.() -> Unit = {}) {
    val tokens = LocalLumina.current
    Row(
        modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BackButton(onBack)
        Text(
            text, style = MaterialTheme.typography.titleLarge, color = tokens.ink,
            modifier = Modifier.weight(1f).padding(start = 8.dp).semantics { heading() }
        )
        actions()
    }
}

/** Dòng gọn: biểu tượng, tên, giá trị hiện tại ở bên phải. */
@Composable
fun CompactRow(title: String, value: String?, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val tokens = LocalLumina.current
    Row(
        modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = 52.dp).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tokens.ink, modifier = Modifier.size(24.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = tokens.ink, modifier = Modifier.weight(1f))
        if (!value.isNullOrBlank()) {
            Text(value, style = MaterialTheme.typography.bodySmall, color = tokens.ink2, textAlign = TextAlign.End, modifier = Modifier.widthIn(max = 128.dp))
        }
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = tokens.ink2, modifier = Modifier.size(20.dp))
    }
}

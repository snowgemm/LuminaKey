package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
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
    trailing: @Composable (() -> Unit)? = null
) {
    val tokens = LocalLumina.current
    Row(
        modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = tokens.ink, modifier = Modifier.size(24.dp))
        // 3 dp để dấu chồng ở dòng dưới không chạm dấu nặng ở dòng trên.
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = if (quiet) tokens.ink2 else tokens.ink)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.ink2)
            }
        }
        trailing?.invoke()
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
    trailingIcon: ImageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight
) {
    val tokens = LocalLumina.current
    SettingRow(
        title, value, modifier.clickable(role = Role.Button, onClick = onClick), icon, quiet,
        trailing = if (showArrow) {
            { Icon(trailingIcon, contentDescription = null, tint = if (quiet) tokens.ink2 else tokens.ink, modifier = Modifier.size(24.dp)) }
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
    icon: ImageVector? = null
) {
    SettingRow(
        title, subtitle,
        modifier.toggleable(checked, role = Role.Switch, onValueChange = onCheckedChange),
        icon,
        trailing = { LuminaSwitch(checked, onCheckedChange = null) }
    )
}

/** Tên của một tab. [onBack] chỉ có ở tab che mất thanh điều hướng. */
@Composable
fun ScreenTitle(
    text: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 72.dp).padding(start = if (onBack == null) 20.dp else 8.dp, end = 8.dp, top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) BackButton(onBack, Modifier.padding(end = 4.dp))
        Text(
            text, style = MaterialTheme.typography.displaySmall, color = LocalLumina.current.ink,
            modifier = Modifier.weight(1f).semantics { heading() }
        )
        actions()
    }
}

@Composable
private fun BackButton(onBack: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = onBack, modifier = modifier) {
        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Quay lại", tint = LocalLumina.current.ink)
    }
}

/** Đầu màn hình con: mũi tên về và tên màn hình. */
@Composable
fun PanelHeader(text: String, onBack: () -> Unit, modifier: Modifier = Modifier, actions: @Composable RowScope.() -> Unit = {}) {
    val tokens = LocalLumina.current
    Row(
        modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BackButton(onBack)
        Text(
            text, style = MaterialTheme.typography.titleMedium, color = tokens.ink,
            modifier = Modifier.weight(1f).padding(start = 4.dp).semantics { heading() }
        )
        actions()
    }
}

@Composable
fun RowDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier.padding(horizontal = 20.dp, vertical = 8.dp), color = LocalLumina.current.hairline)
}

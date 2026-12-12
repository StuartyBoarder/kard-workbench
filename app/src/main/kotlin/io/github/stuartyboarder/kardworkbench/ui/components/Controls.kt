package io.github.stuartyboarder.kardworkbench.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Card
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.stuartyboarder.kardworkbench.ui.AppTheme
import io.github.stuartyboarder.kardworkbench.ui.monoStyle

@Composable
internal fun cardSurface(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        backgroundColor = AppTheme.colors.surface,
        contentColor = AppTheme.colors.text,
        border = BorderStroke(1.dp, AppTheme.colors.borderSoft),
        elevation = 6.dp,
    ) {
        content()
    }
}

@Composable
internal fun sectionCard(
    title: String,
    subtitle: String,
    badge: String,
    accent: Color,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    cardSurface(modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                sectionBadge(badge, accent)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.subtitle1)
                    Text(subtitle, style = MaterialTheme.typography.overline)
                }
                action?.invoke()
            }
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
internal fun sectionBadge(
    badge: String,
    accent: Color,
) {
    Box(
        Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(badge, style = MaterialTheme.typography.button, color = accent)
    }
}

@Composable
internal fun primaryButton(
    text: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.height(32.dp),
        elevation = null, // Removes shadow so visual footprint matches outlineButton
        shape = RoundedCornerShape(10.dp),
        colors =
            ButtonDefaults.buttonColors(
                backgroundColor = AppTheme.colors.primary,
                contentColor = AppTheme.colors.background,
                disabledBackgroundColor = AppTheme.colors.borderSoft,
                disabledContentColor = AppTheme.colors.faint,
            ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
    ) {
        Text(text)
    }
}

@Composable
internal fun outlineButton(
    text: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.height(32.dp),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.5.dp, if (enabled) AppTheme.colors.border else AppTheme.colors.borderSoft),
        colors =
            ButtonDefaults.outlinedButtonColors(
                backgroundColor = Color.Transparent,
                contentColor = if (enabled) AppTheme.colors.text else AppTheme.colors.faint,
                disabledContentColor = AppTheme.colors.faint,
            ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
    ) {
        Text(text)
    }
}

@Composable
internal fun codeField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    height: Dp = 34.dp,
    fontSize: Int = 12,
    singleLine: Boolean = true,
    maxLines: Int = 1,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(8.dp)
    Column(modifier) {
        if (label.isNotBlank()) {
            Text(
                label,
                style = MaterialTheme.typography.overline,
                color = if (focused) AppTheme.colors.primary else AppTheme.colors.faint,
            )
            Spacer(Modifier.height(4.dp))
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(height)
                .clip(shape)
                .background(AppTheme.colors.sunken)
                .border(1.dp, if (focused) AppTheme.colors.primary else AppTheme.colors.borderSoft, shape)
                .padding(horizontal = if (singleLine) 8.dp else 10.dp, vertical = if (singleLine) 0.dp else 10.dp),
            contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart,
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier =
                    (if (singleLine) Modifier.fillMaxWidth() else Modifier.fillMaxSize())
                        .onFocusChanged { focused = it.isFocused },
                singleLine = singleLine,
                textStyle = monoStyle(fontSize, AppTheme.colors.text),
                cursorBrush = SolidColor(AppTheme.colors.secondary),
                maxLines = maxLines,
            )
            if (value.isEmpty() && placeholder.isNotEmpty()) {
                Text(placeholder, style = monoStyle(fontSize, AppTheme.colors.faint))
            }
        }
    }
}

@Composable
internal fun dropdownMenu(
    items: List<String>,
    itemLabel: (String) -> String,
    onSelect: (String) -> Unit,
    trigger: @Composable (expand: () -> Unit) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        trigger { expanded = true }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            items.forEach { item ->
                DropdownMenuItem(
                    onClick = {
                        onSelect(item)
                        expanded = false
                    },
                ) {
                    Text(itemLabel(item), style = MaterialTheme.typography.body2)
                }
            }
        }
    }
}

@Composable
internal fun detailRow(
    label: String,
    value: String,
    valueColor: Color,
    labelColor: Color = AppTheme.colors.faint,
    wrapValue: Boolean = false,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .testTag("detail-row-$label")
            .clip(RoundedCornerShape(10.dp))
            .background(AppTheme.colors.sunken)
            .padding(10.dp),
        verticalAlignment = if (wrapValue) Alignment.Top else Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.overline, color = labelColor)
        Spacer(Modifier.width(8.dp))
        Text(
            value,
            modifier = if (wrapValue) Modifier.weight(1f) else Modifier.Companion,
            style = monoStyle(11, valueColor),
            maxLines = if (wrapValue) Int.MAX_VALUE else 1,
            overflow = if (wrapValue) TextOverflow.Clip else TextOverflow.Ellipsis,
        )
    }
}

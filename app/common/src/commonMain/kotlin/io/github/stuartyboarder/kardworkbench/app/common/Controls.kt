package io.github.stuartyboarder.kardworkbench.app.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.maxLengthReject
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun SectionCard(
    title: String,
    badge: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionBadge(badge)
                Spacer(Modifier.width(10.dp))
                Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                action?.invoke()
            }
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
fun SectionBadge(
    badge: String,
    accent: Color = MaterialTheme.colorScheme.primary,
) {
    Box(
        Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(badge, style = MaterialTheme.typography.labelLarge, color = accent)
    }
}

@Composable
fun PrimaryButton(
    text: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val size = ButtonDefaults.ExtraSmallContainerHeight
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.heightIn(size),
        contentPadding = ButtonDefaults.contentPaddingFor(size),
    ) {
        Text(text)
    }
}

@Composable
fun OutlineButton(
    text: String,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val size = ButtonDefaults.ExtraSmallContainerHeight
    FilledTonalButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(size),
        contentPadding = ButtonDefaults.contentPaddingFor(size),
    ) {
        Text(
            text = text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun CodeField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    enabled: Boolean = true,
    height: Dp = 34.dp,
    singleLine: Boolean = true,
    maxLines: Int = 1,
    keypadMode: KeypadMode? = null,
    hexPadState: HexPadState? = null,
    maxLength: Int? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(8.dp)
    val usePad = keypadMode != null && hexPadState != null
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val textFieldState = rememberTextFieldState(value)

    LaunchedEffect(value) {
        if (textFieldState.text.toString() != value) {
            textFieldState.edit {
                replace(0, length, value)
            }
        }
    }

    LaunchedEffect(textFieldState) {
        snapshotFlow { textFieldState.text.toString() }.collect { text ->
            if (text != value) {
                latestOnValueChange(text)
            }
        }
    }

    Column(modifier) {
        if (label.isNotBlank()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (focused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
        }
        if (usePad && focused) {
            // Keep the pad bound to the latest value while this field is active.
            SideEffect {
                hexPadState.bind(
                    value = { value },
                    mode = keypadMode,
                    enabled = enabled,
                    onValueChange = onValueChange,
                )
            }
        }

        BasicTextField(
            state = textFieldState,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(height)
                    .onFocusChanged {
                        focused = it.isFocused
                        if (usePad) {
                            if (it.isFocused) {
                                hexPadState.bind(
                                    value = { value },
                                    mode = keypadMode,
                                    enabled = enabled,
                                    onValueChange = onValueChange,
                                )
                            } else {
                                hexPadState.clear()
                            }
                        }
                    },
            enabled = enabled,
            readOnly = usePad,
            // The reducer also caps the value, but an unchanged value would not resync the text shown here.
            inputTransformation = maxLength?.let { InputTransformation.maxLengthReject(it) },
            lineLimits =
                if (singleLine) {
                    TextFieldLineLimits.SingleLine
                } else {
                    TextFieldLineLimits.MultiLine(maxHeightInLines = maxLines)
                },
            textStyle =
                monoStyle(
                    color =
                        if (enabled) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        },
                ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            decorator = { innerTextField ->
                Box(
                    Modifier
                        .fillMaxSize()
                        .clip(shape)
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                        .border(
                            width = if (focused) 1.5.dp else 1.dp,
                            color =
                                if (focused) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                            shape = shape,
                        ).padding(
                            horizontal = if (singleLine) 8.dp else 10.dp,
                            vertical = if (singleLine) 0.dp else 10.dp,
                        ),
                    contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart,
                ) {
                    if (textFieldState.text.isEmpty() && placeholder.isNotEmpty()) {
                        Text(
                            text = placeholder,
                            style = monoStyle(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)),
                            maxLines = maxLines,
                        )
                    }
                    innerTextField()
                }
            },
        )
    }
}

@Composable
fun DropdownMenu(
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
                    text = { Text(text = itemLabel(item)) },
                    onClick = {
                        onSelect(item)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
fun DetailRow(
    label: String,
    value: String,
    wrapValue: Boolean = false,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(10.dp),
        verticalAlignment = if (wrapValue) Alignment.Top else Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(8.dp))
        Text(
            value,
            modifier = if (wrapValue) Modifier.weight(1f) else Modifier.Companion,
            style = MaterialTheme.typography.bodySmall,
            maxLines = if (wrapValue) Int.MAX_VALUE else 1,
            overflow = if (wrapValue) TextOverflow.Clip else TextOverflow.Ellipsis,
        )
    }
}

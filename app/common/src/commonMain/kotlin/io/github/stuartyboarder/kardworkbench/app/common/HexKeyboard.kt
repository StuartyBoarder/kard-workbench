package io.github.stuartyboarder.kardworkbench.app.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.Res
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.done
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.keyboard_clear
import org.jetbrains.compose.resources.stringResource

enum class KeypadMode {
    HEX,
    DECIMAL,
}

@Stable
class HexPadState {
    private var targetValue: () -> String by mutableStateOf({ "" })
    private var targetOnChange: (String) -> Unit by mutableStateOf({})
    var active: Boolean by mutableStateOf(false)
        private set
    var mode: KeypadMode by mutableStateOf(KeypadMode.HEX)
        private set

    fun bind(
        value: () -> String,
        mode: KeypadMode,
        enabled: Boolean,
        onValueChange: (String) -> Unit,
    ) {
        if (!enabled) return
        targetValue = value
        targetOnChange = onValueChange
        this.mode = mode
        active = true
    }

    fun clear() {
        active = false
    }

    fun type(text: String) {
        if (!active) return
        val current = targetValue()
        val filtered =
            when (mode) {
                KeypadMode.HEX -> text.uppercase().filter { it in HEX_CHARS }
                KeypadMode.DECIMAL -> text.filter { it.isDigit() }
            }
        if (filtered.isEmpty()) return
        targetOnChange(current + filtered)
    }

    fun backspace() {
        if (!active) return
        val current = targetValue()
        if (current.isNotEmpty()) {
            targetOnChange(current.dropLast(1))
        }
    }

    fun clearValue() {
        if (!active) return
        targetOnChange("")
    }

    private companion object {
        val HEX_CHARS = "0123456789ABCDEF".toSet()
    }
}

@Composable
fun HexKeyboard(
    state: HexPadState,
    modifier: Modifier = Modifier,
    onDone: (() -> Unit)? = null,
) {
    val enabled = state.active
    val container = MaterialTheme.colorScheme.surfaceContainer
    val keyColor = MaterialTheme.colorScheme.surfaceBright
    val actionKeyColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val accentKeyColor = MaterialTheme.colorScheme.primaryContainer
    val keyText = MaterialTheme.colorScheme.onSurface
    val accentText = MaterialTheme.colorScheme.onPrimaryContainer

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = container,
        tonalElevation = 0.dp,
        shadowElevation = 8.dp,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val rows =
                when (state.mode) {
                    KeypadMode.HEX -> {
                        listOf(
                            listOf("0", "1", "2", "3"),
                            listOf("4", "5", "6", "7"),
                            listOf("8", "9", "A", "B"),
                            listOf("C", "D", "E", "F"),
                        )
                    }
                    KeypadMode.DECIMAL -> {
                        listOf(
                            listOf("1", "2", "3"),
                            listOf("4", "5", "6"),
                            listOf("7", "8", "9"),
                        )
                    }
                }

            for (row in rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (key in row) {
                        KeyButton(
                            label = key,
                            enabled = enabled,
                            containerColor = keyColor,
                            contentColor = keyText,
                            onClick = { state.type(key) },
                        )
                    }
                }
            }

            // Bottom row with actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                KeyButton(
                    label = stringResource(Res.string.keyboard_clear),
                    enabled = enabled,
                    containerColor = actionKeyColor,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = { state.clearValue() },
                    weight = 1.5f,
                )
                if (state.mode == KeypadMode.DECIMAL) {
                    KeyButton(
                        label = "0",
                        enabled = enabled,
                        containerColor = keyColor,
                        contentColor = keyText,
                        onClick = { state.type("0") },
                    )
                }
                KeyButton(
                    label = "⌫",
                    enabled = enabled,
                    containerColor = accentKeyColor,
                    contentColor = accentText,
                    onClick = { state.backspace() },
                    weight = 1.5f,
                )
                KeyButton(
                    label = stringResource(Res.string.done),
                    enabled = enabled,
                    containerColor = accentKeyColor,
                    contentColor = accentText,
                    onClick = { onDone?.invoke() },
                    weight = 2f,
                )
            }
        }
    }
}

@Composable
private fun RowScope.KeyButton(
    label: String,
    enabled: Boolean,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    weight: Float = 1f,
) {
    val shape = RoundedCornerShape(8.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    Box(
        modifier =
            Modifier
                .weight(weight)
                .height(48.dp)
                .clip(shape)
                .background(if (enabled) containerColor else containerColor.copy(alpha = 0.5f))
                .focusProperties { canFocus = false }
                .semantics { role = Role.Button }
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = ripple(),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    },
                ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            textAlign = TextAlign.Center,
            color = if (enabled) contentColor else contentColor.copy(alpha = 0.5f),
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

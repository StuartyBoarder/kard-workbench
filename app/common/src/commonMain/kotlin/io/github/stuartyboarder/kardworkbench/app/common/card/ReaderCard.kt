package io.github.stuartyboarder.kardworkbench.app.common.card

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.stuartyboarder.kardworkbench.api.ReaderMode
import io.github.stuartyboarder.kardworkbench.app.common.AppTheme
import io.github.stuartyboarder.kardworkbench.app.common.KardReaderIntent
import io.github.stuartyboarder.kardworkbench.app.common.ReaderState
import io.github.stuartyboarder.kardworkbench.app.common.DropdownMenu
import io.github.stuartyboarder.kardworkbench.app.common.OutlineButton
import io.github.stuartyboarder.kardworkbench.app.common.PrimaryButton
import io.github.stuartyboarder.kardworkbench.app.common.SectionCard

@Composable
fun ReaderCard(
    state: ReaderState,
    enabled: Boolean,
    send: (KardReaderIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    SectionCard(
        title = "Reader",
        badge = "R",
        modifier = modifier,
        action = { ReaderModeToggle(state, enabled, send) },
    ) {
        val connected = state.selectedName.isNotBlank()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (connected) AppTheme.colors.success else AppTheme.colors.warning),
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (connected) "READER READY" else "NO READER DETECTED",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = state.selectedName.ifBlank { "Insert a card or connect a reader" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        SelectField(
            label = "AVAILABLE READERS",
            items = state.readers,
            selected = state.selectedName.takeIf { it.isNotBlank() },
            placeholder = "No readers detected",
            enabled = enabled && state.readers.isNotEmpty(),
            onSelect = { send(KardReaderIntent.SelectReader(it)) },
        )
        Spacer(Modifier.height(8.dp))
        PrimaryButton("CONNECT READER", enabled && connected) { send(KardReaderIntent.Connect) }
    }
}

@Composable
private fun ReaderModeToggle(
    state: ReaderState,
    enabled: Boolean,
    send: (KardReaderIntent) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        ReaderMode.entries.forEach { mode ->
            val active = state.mode == mode
            Button(
                onClick = { send(KardReaderIntent.SetReaderMode(mode)) },
                modifier = Modifier.height(26.dp),
                enabled = enabled,
                shape = RoundedCornerShape(8.dp),
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor =
                            if (active) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            },
                        contentColor =
                            if (active) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                    ),
                contentPadding = PaddingValues(horizontal = 8.dp),
            ) {
                Text(
                    text = if (mode == ReaderMode.SIMULATED) "SIM" else "REAL",
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}

@Composable
private fun SelectField(
    label: String,
    items: List<String>,
    selected: String?,
    placeholder: String,
    enabled: Boolean,
    onSelect: (String) -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        DropdownMenu(
            items = items,
            itemLabel = { it.ifBlank { placeholder } },
            onSelect = onSelect,
        ) { expand ->
            OutlineButton(
                text = selected ?: placeholder,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
            ) {
                expand()
            }
        }
    }
}

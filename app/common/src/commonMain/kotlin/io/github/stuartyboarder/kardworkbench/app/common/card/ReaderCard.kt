package io.github.stuartyboarder.kardworkbench.app.common.card

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.stuartyboarder.kardworkbench.app.common.AppTheme
import io.github.stuartyboarder.kardworkbench.app.common.DropdownMenu
import io.github.stuartyboarder.kardworkbench.app.common.KardReaderIntent
import io.github.stuartyboarder.kardworkbench.app.common.OutlineButton
import io.github.stuartyboarder.kardworkbench.app.common.PrimaryButton
import io.github.stuartyboarder.kardworkbench.app.common.ReaderState
import io.github.stuartyboarder.kardworkbench.app.common.SectionCard
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.Res
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.available_readers
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.connect_reader
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.insert_card_or_connect
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.no_reader_detected_caps
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.no_readers_detected
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.reader
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.reader_ready
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.simulator
import org.jetbrains.compose.resources.stringResource

@Composable
fun ReaderCard(
    state: ReaderState,
    enabled: Boolean,
    send: (KardReaderIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    SectionCard(
        title = stringResource(Res.string.reader),
        badge = "R",
        modifier = modifier,
        action = { SimulatorSwitch(state, enabled, send) },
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
                    text =
                        if (connected) {
                            stringResource(Res.string.reader_ready)
                        } else {
                            stringResource(Res.string.no_reader_detected_caps)
                        },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = state.selectedName.ifBlank { stringResource(Res.string.insert_card_or_connect) },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        SelectField(
            label = stringResource(Res.string.available_readers),
            items = state.readers,
            selected = state.selectedName.takeIf { it.isNotBlank() },
            placeholder = stringResource(Res.string.no_readers_detected),
            enabled = enabled && state.readers.isNotEmpty(),
            onSelect = { send(KardReaderIntent.SelectReader(it)) },
        )
        Spacer(Modifier.height(8.dp))
        PrimaryButton(stringResource(Res.string.connect_reader), enabled && connected) {
            send(KardReaderIntent.Connect)
        }
    }
}

@Composable
private fun SimulatorSwitch(
    state: ReaderState,
    enabled: Boolean,
    send: (KardReaderIntent) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text = stringResource(Res.string.simulator), style = MaterialTheme.typography.labelSmall)
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = state.isSimulator,
            onCheckedChange = { send(KardReaderIntent.SetSimulator(it)) },
            enabled = enabled,
        )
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

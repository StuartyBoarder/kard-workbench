package io.github.stuartyboarder.kardworkbench.app.android

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.stuartyboarder.kardworkbench.app.common.AppTheme
import io.github.stuartyboarder.kardworkbench.app.common.ReaderState
import io.github.stuartyboarder.kardworkbench.app.common.monoStyle

internal enum class Destination(
    val label: String,
    val icon: Int,
) {
    CARD("Card", R.drawable.ic_card),
    COMMANDS("Commands", R.drawable.ic_commands),
    LOG("Log", R.drawable.ic_log),
}

internal enum class CommandMode(
    val label: String,
) {
    APDU("APDU"),
    QUICK("Quick"),
    SCRIPT("Script"),
}

@Composable
internal fun DestinationBar(
    selected: Destination,
    onSelect: (Destination) -> Unit,
) {
    NavigationBar {
        Destination.entries.forEach { destination ->
            NavigationBarItem(
                selected = destination == selected,
                onClick = { onSelect(destination) },
                icon = { Icon(painterResource(destination.icon), contentDescription = null) },
                label = { Text(destination.label) },
            )
        }
    }
}

@Composable
internal fun ReaderStatusBar(
    state: ReaderState,
    onClick: () -> Unit,
) {
    val connected = state.selectedName.isNotBlank()
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (connected) AppTheme.colors.success else AppTheme.colors.warning),
            )
            Text(
                text = state.selectedName.ifBlank { "No reader detected" },
                modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text("Change", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CommandModePicker(
    selected: CommandMode,
    onSelect: (CommandMode) -> Unit,
) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        CommandMode.entries.forEach { mode ->
            SegmentedButton(
                selected = mode == selected,
                onClick = { onSelect(mode) },
                shape = SegmentedButtonDefaults.itemShape(mode.ordinal, CommandMode.entries.size),
            ) {
                Text(mode.label)
            }
        }
    }
}

@Composable
internal fun LastLogLine(
    line: String?,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.padding(12.dp)) {
            Row {
                Text("Latest log", Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                Text(
                    "Full log",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
            Text(
                text = line ?: "Log output will appear here",
                style = monoStyle(),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

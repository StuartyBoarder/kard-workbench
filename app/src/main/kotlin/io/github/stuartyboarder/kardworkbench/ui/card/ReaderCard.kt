package io.github.stuartyboarder.kardworkbench.ui.card

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.stuartyboarder.kardworkbench.api.ReaderMode
import io.github.stuartyboarder.kardworkbench.ui.KardReaderIntent
import io.github.stuartyboarder.kardworkbench.ui.Palette
import io.github.stuartyboarder.kardworkbench.ui.ReaderState
import io.github.stuartyboarder.kardworkbench.ui.components.primaryButton
import io.github.stuartyboarder.kardworkbench.ui.components.sectionCard
import io.github.stuartyboarder.kardworkbench.ui.monoStyle

@Composable
internal fun readerCard(
    state: ReaderState,
    enabled: Boolean,
    send: (KardReaderIntent) -> Unit,
    onReaderModeChange: (ReaderMode) -> Unit,
    modifier: Modifier = Modifier.Companion,
) {
    sectionCard(
        title = "Reader",
        subtitle = "PC/SC device",
        badge = "R",
        accent = Palette.Secondary,
        modifier = modifier,
        action = { readerModeToggle(state, enabled, onReaderModeChange) },
    ) {
        val connected = state.selectedName.isNotBlank()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(10.dp).clip(CircleShape).background(if (connected) Palette.Success else Palette.Warning),
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (connected) "READER READY" else "NO READER DETECTED",
                    style = MaterialTheme.typography.body1.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    state.selectedName.ifBlank { "Insert a card or connect a reader" },
                    style = MaterialTheme.typography.body2,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        selectField(
            label = "AVAILABLE READERS",
            items = state.readers,
            selected = state.selectedName.takeIf { it.isNotBlank() },
            placeholder = "No readers detected",
            onSelect = { send(KardReaderIntent.SelectReader(it)) },
        )
        Spacer(Modifier.height(8.dp))
        primaryButton("CONNECT READER", enabled) { send(KardReaderIntent.Connect) }
    }
}

@Composable
private fun readerModeToggle(
    state: ReaderState,
    enabled: Boolean,
    onReaderModeChange: (ReaderMode) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        ReaderMode.entries.forEach { mode ->
            val active = state.mode == mode
            Button(
                onClick = { onReaderModeChange(mode) },
                modifier = Modifier.height(26.dp),
                enabled = enabled,
                shape = RoundedCornerShape(8.dp),
                colors =
                    ButtonDefaults.buttonColors(
                        backgroundColor = if (active) Palette.Secondary.copy(alpha = 0.18f) else Palette.Sunken,
                        contentColor = if (active) Palette.Secondary else Palette.Faint,
                        disabledBackgroundColor = Palette.Sunken,
                        disabledContentColor = Palette.Faint,
                    ),
                contentPadding = PaddingValues(horizontal = 8.dp),
            ) {
                Text(
                    if (mode == ReaderMode.SIMULATED) "SIM" else "REAL",
                    style = MaterialTheme.typography.button.copy(fontSize = 9.sp),
                )
            }
        }
    }
}

@Composable
private fun selectField(
    label: String,
    items: List<String>,
    selected: String?,
    placeholder: String,
    onSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.overline)
        Spacer(Modifier.height(4.dp))
        Box {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Palette.Sunken)
                    .border(1.dp, Palette.BorderSoft, RoundedCornerShape(10.dp))
                    .clickable { expanded = true }
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    selected ?: placeholder,
                    style = monoStyle(12, if (selected == null) Palette.Faint else Palette.Text),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                items.forEach { item ->
                    DropdownMenuItem(
                        onClick = {
                            onSelect(item)
                            expanded = false
                        },
                    ) {
                        Text(item.ifBlank { placeholder }, style = MaterialTheme.typography.body2)
                    }
                }
            }
        }
    }
}

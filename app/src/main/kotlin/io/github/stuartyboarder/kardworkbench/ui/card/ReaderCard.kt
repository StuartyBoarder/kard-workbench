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
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.stuartyboarder.kardworkbench.api.ReaderMode
import io.github.stuartyboarder.kardworkbench.ui.AppTheme
import io.github.stuartyboarder.kardworkbench.ui.KardReaderIntent
import io.github.stuartyboarder.kardworkbench.ui.ReaderState
import io.github.stuartyboarder.kardworkbench.ui.components.dropdownMenu
import io.github.stuartyboarder.kardworkbench.ui.components.primaryButton
import io.github.stuartyboarder.kardworkbench.ui.components.sectionCard
import io.github.stuartyboarder.kardworkbench.ui.monoStyle

@Composable
internal fun readerCard(
    state: ReaderState,
    enabled: Boolean,
    send: (KardReaderIntent) -> Unit,
    modifier: Modifier = Modifier.Companion,
) {
    sectionCard(
        title = "Reader",
        subtitle = "PC/SC device",
        badge = "R",
        accent = AppTheme.colors.secondary,
        modifier = modifier,
        action = { readerModeToggle(state, enabled, send) },
    ) {
        val connected = state.selectedName.isNotBlank()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(
                        10.dp,
                    ).clip(CircleShape)
                    .background(if (connected) AppTheme.colors.success else AppTheme.colors.warning),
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
                        backgroundColor =
                            if (active) {
                                AppTheme.colors.secondary.copy(
                                    alpha = 0.18f,
                                )
                            } else {
                                AppTheme.colors.sunken
                            },
                        contentColor = if (active) AppTheme.colors.secondary else AppTheme.colors.faint,
                        disabledBackgroundColor = AppTheme.colors.sunken,
                        disabledContentColor = AppTheme.colors.faint,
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
    Column(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.overline)
        Spacer(Modifier.height(4.dp))
        dropdownMenu(
            items = items,
            itemLabel = { it.ifBlank { placeholder } },
            onSelect = onSelect,
        ) { expand ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(AppTheme.colors.sunken)
                    .border(1.dp, AppTheme.colors.borderSoft, RoundedCornerShape(10.dp))
                    .clickable { expand() }
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    selected ?: placeholder,
                    style = monoStyle(12, if (selected == null) AppTheme.colors.faint else AppTheme.colors.text),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

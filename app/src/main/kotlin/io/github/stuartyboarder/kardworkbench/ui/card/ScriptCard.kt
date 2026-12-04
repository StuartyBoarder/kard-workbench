package io.github.stuartyboarder.kardworkbench.ui.card

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.stuartyboarder.kardworkbench.ui.KardReaderIntent
import io.github.stuartyboarder.kardworkbench.ui.KardReaderUiState
import io.github.stuartyboarder.kardworkbench.ui.Palette
import io.github.stuartyboarder.kardworkbench.ui.detailRow
import io.github.stuartyboarder.kardworkbench.ui.outlineButton
import io.github.stuartyboarder.kardworkbench.ui.primaryButton
import io.github.stuartyboarder.kardworkbench.ui.sectionCard

@Composable
internal fun scriptCard(
    state: KardReaderUiState,
    send: (KardReaderIntent) -> Unit,
    loadScript: () -> Unit,
    modifier: Modifier = Modifier.Companion,
) {
    sectionCard("Script", "APDU sequence runner", "S", Palette.Warning, modifier = modifier) {
        detailRow(
            label = "FILE",
            value = state.scriptFile.ifBlank { "No script loaded" },
            valueColor = if (state.scriptFile.isBlank()) Palette.Faint else Palette.Text,
            labelColor = Palette.Warning,
        )
        Spacer(Modifier.height(6.dp))
        detailRow(
            label = "CURRENT",
            value = state.scriptLine.ifBlank { "No active line" },
            valueColor = if (state.scriptLine.isBlank()) Palette.Faint else Palette.Warning,
            labelColor = Palette.Warning,
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            outlineButton("LOAD", !state.isBusy, loadScript)
            outlineButton("STEP", !state.isBusy) { send(KardReaderIntent.StepScript) }
            primaryButton("RUN", !state.isBusy) { send(KardReaderIntent.RunScript) }
            outlineButton("CLEAR", enabled = true) { send(KardReaderIntent.ClearLog) }
        }
    }
}

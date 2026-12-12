package io.github.stuartyboarder.kardworkbench.ui.card

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.stuartyboarder.kardworkbench.ui.AppTheme
import io.github.stuartyboarder.kardworkbench.ui.KardReaderIntent
import io.github.stuartyboarder.kardworkbench.ui.ScriptState
import io.github.stuartyboarder.kardworkbench.ui.components.detailRow
import io.github.stuartyboarder.kardworkbench.ui.components.outlineButton
import io.github.stuartyboarder.kardworkbench.ui.components.primaryButton
import io.github.stuartyboarder.kardworkbench.ui.components.sectionCard

@Composable
internal fun scriptCard(
    state: ScriptState,
    enabled: Boolean,
    send: (KardReaderIntent) -> Unit,
    loadScript: () -> Unit,
    modifier: Modifier = Modifier.Companion,
) {
    sectionCard("Script", "APDU sequence runner", "S", AppTheme.colors.warning, modifier = modifier) {
        detailRow(
            label = "FILE",
            value = state.file.ifBlank { "No script loaded" },
            valueColor = if (state.file.isBlank()) AppTheme.colors.faint else AppTheme.colors.text,
            labelColor = AppTheme.colors.warning,
        )
        Spacer(Modifier.height(6.dp))
        detailRow(
            label = "CURRENT",
            value = state.line.ifBlank { "No active line" },
            valueColor = if (state.line.isBlank()) AppTheme.colors.faint else AppTheme.colors.warning,
            labelColor = AppTheme.colors.warning,
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            outlineButton("LOAD", enabled, loadScript)
            outlineButton("STEP", enabled && state.isLoaded) { send(KardReaderIntent.StepScript) }
            primaryButton("RUN", enabled && state.isLoaded) { send(KardReaderIntent.RunScript) }
            outlineButton("CLEAR", enabled) { send(KardReaderIntent.ClearLog) }
        }
    }
}

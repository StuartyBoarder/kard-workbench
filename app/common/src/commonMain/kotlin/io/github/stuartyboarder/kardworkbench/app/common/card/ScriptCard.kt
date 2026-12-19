package io.github.stuartyboarder.kardworkbench.app.common.card

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.stuartyboarder.kardworkbench.app.common.DetailRow
import io.github.stuartyboarder.kardworkbench.app.common.KardReaderIntent
import io.github.stuartyboarder.kardworkbench.app.common.OutlineButton
import io.github.stuartyboarder.kardworkbench.app.common.ScriptState
import io.github.stuartyboarder.kardworkbench.app.common.SectionCard

@Composable
fun ScriptCard(
    state: ScriptState,
    enabled: Boolean,
    send: (KardReaderIntent) -> Unit,
    loadScript: () -> Unit,
    modifier: Modifier = Modifier.Companion,
) {
    SectionCard("Script", "S", modifier = modifier) {
        DetailRow(
            label = "FILE",
            value = state.file.ifBlank { "No script loaded" },
        )
        Spacer(Modifier.height(6.dp))
        DetailRow(
            label = "CURRENT",
            value = state.line.ifBlank { "No active line" },
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlineButton("LOAD", enabled, onClick = loadScript)
            OutlineButton("STEP", enabled && state.isLoaded) { send(KardReaderIntent.StepScript) }
            OutlineButton("RUN", enabled && state.isLoaded) { send(KardReaderIntent.RunScript) }
        }
    }
}

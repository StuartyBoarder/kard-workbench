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
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.Res
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.no_active_line
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.no_script_loaded
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.script
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.script_current_line
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.script_file
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.script_load
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.script_run
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.script_step
import org.jetbrains.compose.resources.stringResource

@Composable
fun ScriptCard(
    state: ScriptState,
    enabled: Boolean,
    send: (KardReaderIntent) -> Unit,
    loadScript: () -> Unit,
    modifier: Modifier = Modifier.Companion,
) {
    SectionCard(stringResource(Res.string.script), "S", modifier = modifier) {
        DetailRow(
            label = stringResource(Res.string.script_file),
            value = state.file.ifBlank { stringResource(Res.string.no_script_loaded) },
        )
        Spacer(Modifier.height(6.dp))
        DetailRow(
            label = stringResource(Res.string.script_current_line),
            value = state.line.ifBlank { stringResource(Res.string.no_active_line) },
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlineButton(stringResource(Res.string.script_load), enabled, onClick = loadScript)
            OutlineButton(stringResource(Res.string.script_step), enabled && state.isLoaded) {
                send(KardReaderIntent.StepScript)
            }
            OutlineButton(stringResource(Res.string.script_run), enabled && state.isLoaded) {
                send(KardReaderIntent.RunScript)
            }
        }
    }
}

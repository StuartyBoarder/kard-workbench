package io.github.stuartyboarder.kardworkbench.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun statusBar(state: KardReaderUiState) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(34.dp)
            .background(Palette.Sunken)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Kard Workbench ${AppVersion.current}", style = MaterialTheme.typography.overline)
        Spacer(Modifier.width(12.dp))
        Text("COMPOSE DESKTOP", style = MaterialTheme.typography.overline)
        Spacer(Modifier.weight(1f))
        if (state.isBusy) {
            CircularProgressIndicator(Modifier.size(12.dp), color = Palette.Primary, strokeWidth = 2.dp)
            Spacer(Modifier.width(6.dp))
            Text("WORKING", style = MaterialTheme.typography.overline.copy(color = Palette.Warning))
        } else {
            Text("IDLE", style = MaterialTheme.typography.overline.copy(color = Palette.Success))
        }
        Spacer(Modifier.width(16.dp))
        Text("LOG ${state.logMessages.size}", style = MaterialTheme.typography.overline)
    }
}

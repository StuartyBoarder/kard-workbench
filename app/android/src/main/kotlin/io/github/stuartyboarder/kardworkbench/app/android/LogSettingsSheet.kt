package io.github.stuartyboarder.kardworkbench.app.android

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.stuartyboarder.kardworkbench.api.LogItem
import io.github.stuartyboarder.kardworkbench.app.common.KardReaderIntent
import io.github.stuartyboarder.kardworkbench.app.common.label

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LogSettingsSheet(
    logSettings: Map<LogItem, Boolean>,
    send: (KardReaderIntent) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            Text(
                text = "Log settings",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            LogItem.entries.forEach { item ->
                val checked = logSettings[item] == true
                ListItem(
                    headlineContent = { Text(item.label) },
                    trailingContent = { Switch(checked = checked, onCheckedChange = null) },
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .toggleable(value = checked, role = Role.Switch) {
                                send(KardReaderIntent.SetLogSetting(item, it))
                            },
                )
            }
        }
    }
}

package io.github.stuartyboarder.kardworkbench.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.dp
import io.github.stuartyboarder.kardworkbench.api.LogItem
import io.github.stuartyboarder.kardworkbench.app.common.KardReaderIntent
import io.github.stuartyboarder.kardworkbench.app.common.ThemeMode

@Composable
internal fun actionRail(
    enabled: Boolean,
    logSettings: Map<LogItem, Boolean>,
    themeMode: ThemeMode,
    send: (KardReaderIntent) -> Unit,
) {
    Surface(Modifier.width(138.dp).fillMaxHeight()) {
        Column(Modifier.padding(8.dp)) {
            Text("Card", style = MaterialTheme.typography.titleSmall)
            railButton("Read Card", enabled) {
                send(KardReaderIntent.ReadCard)
            }

            var showAdvanced by remember { mutableStateOf(false) }
            TextButton(onClick = { showAdvanced = !showAdvanced }, modifier = Modifier.fillMaxWidth()) {
                Text(if (showAdvanced) "Advanced ▴" else "Advanced ▾")
            }
            if (showAdvanced) {
                railButton("Read CMD2", enabled) {
                    send(KardReaderIntent.ReadShellCmd2)
                }
                railButton("Read CMD7", enabled) {
                    send(KardReaderIntent.ReadShellCmd7)
                }
                railButton("Read EMV", enabled) {
                    send(KardReaderIntent.ReadEmvCard)
                }
            }

            Text("Log", style = MaterialTheme.typography.titleSmall)
            LogItem.entries.forEach { item ->
                railSwitch(item.label, logSettings[item] == true) {
                    send(KardReaderIntent.SetLogSetting(item, it))
                }
            }

            Spacer(Modifier.weight(1f))
            railSwitch("Dark", themeMode == ThemeMode.DARK) {
                send(KardReaderIntent.ToggleTheme)
            }
            railButton("About", true) {
                send(KardReaderIntent.OpenAbout)
            }
        }
    }
}

@Composable
internal fun railButton(
    text: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val size = ButtonDefaults.ExtraSmallContainerHeight
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.heightIn(size).fillMaxWidth(),
        contentPadding = ButtonDefaults.contentPaddingFor(size),
    ) {
        Text(text)
    }
}

private val LogItem.label: String
    get() = if (this == LogItem.COMMENTS) "Comments" else name

@Composable
private fun railSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().height(30.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, maxLines = 1)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier =
                Modifier
                    .size(width = 36.dp, height = 22.dp)
                    .requiredSize(width = 52.dp, height = 32.dp)
                    .scale(0.7f),
        )
    }
}

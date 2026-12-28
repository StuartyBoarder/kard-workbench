package io.github.stuartyboarder.kardworkbench.app.android

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

private const val MESSAGE =
    "Sharing crash reports and usage data helps get faults fixed, including ones that only happen " +
        "with certain cards or phones.\n\n" +
        "They are sent to Google Firebase. An error message in a report may include data from your card " +
        "or something you typed.\n\n" +
        "You can change this at any time in Settings."

/** Asked on first launch. Both answers are given the same weight. */
@Composable
internal fun CrashReportingDialog(onChoice: (Boolean) -> Unit) {
    AlertDialog(
        onDismissRequest = {},
        title = { Text("Help improve Kard Workbench?") },
        text = { Text(MESSAGE) },
        confirmButton = { TextButton(onClick = { onChoice(true) }) { Text("Share") } },
        dismissButton = { TextButton(onClick = { onChoice(false) }) { Text("Don't share") } },
    )
}

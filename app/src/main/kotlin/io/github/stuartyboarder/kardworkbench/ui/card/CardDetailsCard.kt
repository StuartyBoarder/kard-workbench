package io.github.stuartyboarder.kardworkbench.ui.card

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDirectoryEntry
import io.github.stuartyboarder.kardworkbench.itso.api.ReadItsoShellResult
import io.github.stuartyboarder.kardworkbench.ui.Palette
import io.github.stuartyboarder.kardworkbench.ui.components.detailRow
import io.github.stuartyboarder.kardworkbench.ui.components.outlineButton
import io.github.stuartyboarder.kardworkbench.ui.components.sectionCard
import io.github.stuartyboarder.kardworkbench.ui.dialog.itsoShellDetails
import io.github.stuartyboarder.kardworkbench.ui.itso.itsoFvcLabel
import io.github.stuartyboarder.kardworkbench.ui.itso.itsoTypeLabel

@Composable
internal fun cardDetailsCard(
    itsoShellResult: ReadItsoShellResult.Success?,
    modifier: Modifier = Modifier.Companion,
) {
    var showDetails by remember(itsoShellResult) { mutableStateOf(false) }

    if (showDetails && itsoShellResult != null) {
        itsoShellDetails(itsoShellResult, onDismiss = { showDetails = false })
    }

    sectionCard(
        title = "Card Details",
        subtitle = "ITSO shell",
        badge = "D",
        accent = Palette.Primary,
        modifier = modifier,
        action = { outlineButton("Details", itsoShellResult != null) { showDetails = true } },
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            detailRow(
                label = "ISRN",
                value =
                    itsoShellResult
                        ?.shellEnvironment
                        ?.isrn
                        ?.value ?: "No ITSO card read yet",
                valueColor = if (itsoShellResult == null) Palette.Faint else Palette.Text,
                labelColor = Palette.Primary,
            )
            detailRow(
                label = "FVC",
                value =
                    itsoShellResult
                        ?.shellEnvironment
                        ?.fvc
                        ?.itsoFvcLabel() ?: "—",
                valueColor = if (itsoShellResult == null) Palette.Faint else Palette.Text,
                labelColor = Palette.Primary,
            )
            detailRow(
                label = "Shell EXP",
                value =
                    itsoShellResult
                        ?.shellEnvironment
                        ?.expiryDate
                        ?.toString() ?: "—",
                valueColor = if (itsoShellResult == null) Palette.Faint else Palette.Text,
                labelColor = Palette.Primary,
                wrapValue = true,
            )
            val ipeEntries =
                itsoShellResult
                    ?.directory
                    ?.entries
                    ?.filterIsInstance<ItsoDirectoryEntry.Ipe>()
                    .orEmpty()
            if (ipeEntries.isEmpty()) {
                detailRow(
                    label = "IPE",
                    value = "No IPE entries",
                    valueColor = Palette.Faint,
                    labelColor = Palette.Primary,
                )
            } else {
                ipeEntries.forEachIndexed { index, entry ->
                    detailRow(
                        label = "IPE ${index + 1}",
                        value = ipeLabel(entry),
                        valueColor = Palette.Text,
                        labelColor = Palette.Primary,
                        wrapValue = true,
                    )
                }
            }
        }
    }
}

private fun ipeLabel(entry: ItsoDirectoryEntry.Ipe) =
    buildString {
        append("OID ")
        append(entry.oid)
        append(" · ")
        append(entry.typ.itsoTypeLabel())
        append(" · PTYP ")
        append(entry.ptyp)
        append(" · EXP ")
        append(entry.expiryDate)
    }

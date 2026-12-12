package io.github.stuartyboarder.kardworkbench.ui.card

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.stuartyboarder.kardworkbench.ui.ApduField
import io.github.stuartyboarder.kardworkbench.ui.ApduState
import io.github.stuartyboarder.kardworkbench.ui.AppTheme
import io.github.stuartyboarder.kardworkbench.ui.KardReaderIntent
import io.github.stuartyboarder.kardworkbench.ui.components.codeField
import io.github.stuartyboarder.kardworkbench.ui.components.detailRow
import io.github.stuartyboarder.kardworkbench.ui.components.dropdownMenu
import io.github.stuartyboarder.kardworkbench.ui.components.outlineButton
import io.github.stuartyboarder.kardworkbench.ui.components.primaryButton
import io.github.stuartyboarder.kardworkbench.ui.components.sectionCard

@Composable
internal fun apduCard(
    apduState: ApduState,
    enabled: Boolean,
    send: (KardReaderIntent) -> Unit,
    modifier: Modifier = Modifier.Companion,
) {
    sectionCard(
        title = "APDU",
        subtitle = "Command builder",
        badge = "A",
        accent = AppTheme.colors.primary,
        modifier = modifier,
        action = { storedApduPicker(apduState, send) },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            codeField(
                "CLA",
                apduState.cla,
                { send(KardReaderIntent.SetApduField(ApduField.CLA, it)) },
                Modifier.weight(1f),
            )
            codeField(
                "INS",
                apduState.ins,
                { send(KardReaderIntent.SetApduField(ApduField.INS, it)) },
                Modifier.weight(1f),
            )
            codeField(
                "P1",
                apduState.p1,
                { send(KardReaderIntent.SetApduField(ApduField.P1, it)) },
                Modifier.weight(1f),
            )
            codeField(
                "P2",
                apduState.p2,
                { send(KardReaderIntent.SetApduField(ApduField.P2, it)) },
                Modifier.weight(1f),
            )
            codeField(
                "LE",
                apduState.le,
                { send(KardReaderIntent.SetApduField(ApduField.LE, it)) },
                Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(8.dp))
        codeField(
            "DATA (HEX)",
            apduState.data,
            { send(KardReaderIntent.SetApduField(ApduField.DATA, it)) },
            height = 56.dp,
            singleLine = false,
            maxLines = 3,
        )
        Spacer(Modifier.height(8.dp))
        val preview =
            listOf(apduState.cla, apduState.ins, apduState.p1, apduState.p2, apduState.data, apduState.le)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .joinToString(" ")
                .ifBlank { "Awaiting command…" }
        detailRow("PREVIEW", preview, AppTheme.colors.primary)
        Spacer(Modifier.height(8.dp))
        primaryButton("SEND APDU", enabled) { send(KardReaderIntent.SendApdu) }
    }
}

@Composable
private fun storedApduPicker(
    state: ApduState,
    send: (KardReaderIntent) -> Unit,
) {
    dropdownMenu(
        items = state.storedApduNames,
        itemLabel = { it.ifBlank { "Clear selection" } },
        onSelect = { send(KardReaderIntent.ApplyStoredApdu(it)) },
    ) { expand ->
        outlineButton(
            text = state.selectedStoredApdu.ifBlank { "STORED" },
            enabled = true,
            onClick = expand,
        )
    }
}

package io.github.stuartyboarder.kardworkbench.app.common.card

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.stuartyboarder.kardworkbench.app.common.ApduField
import io.github.stuartyboarder.kardworkbench.app.common.ApduState
import io.github.stuartyboarder.kardworkbench.app.common.CodeField
import io.github.stuartyboarder.kardworkbench.app.common.DetailRow
import io.github.stuartyboarder.kardworkbench.app.common.DropdownMenu
import io.github.stuartyboarder.kardworkbench.app.common.HexPadState
import io.github.stuartyboarder.kardworkbench.app.common.KardReaderIntent
import io.github.stuartyboarder.kardworkbench.app.common.KeypadMode
import io.github.stuartyboarder.kardworkbench.app.common.OutlineButton
import io.github.stuartyboarder.kardworkbench.app.common.PrimaryButton
import io.github.stuartyboarder.kardworkbench.app.common.SectionCard

@Composable
fun ApduCard(
    apduState: ApduState,
    enabled: Boolean,
    send: (KardReaderIntent) -> Unit,
    modifier: Modifier = Modifier,
    hexPadState: HexPadState? = null,
) {
    SectionCard(
        title = "APDU",
        badge = "A",
        modifier = modifier,
        action = { StoredApduPicker(apduState, send) },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CodeField(
                "CLA",
                apduState.cla,
                { send(KardReaderIntent.SetApduField(ApduField.CLA, it)) },
                Modifier.weight(1f),
                keypadMode = KeypadMode.HEX,
                hexPadState = hexPadState,
                maxLength = ApduField.CLA.maxLength,
            )
            CodeField(
                "INS",
                apduState.ins,
                { send(KardReaderIntent.SetApduField(ApduField.INS, it)) },
                Modifier.weight(1f),
                keypadMode = KeypadMode.HEX,
                hexPadState = hexPadState,
                maxLength = ApduField.INS.maxLength,
            )
            CodeField(
                "P1",
                apduState.p1,
                { send(KardReaderIntent.SetApduField(ApduField.P1, it)) },
                Modifier.weight(1f),
                keypadMode = KeypadMode.HEX,
                hexPadState = hexPadState,
                maxLength = ApduField.P1.maxLength,
            )
            CodeField(
                "P2",
                apduState.p2,
                { send(KardReaderIntent.SetApduField(ApduField.P2, it)) },
                Modifier.weight(1f),
                keypadMode = KeypadMode.HEX,
                hexPadState = hexPadState,
                maxLength = ApduField.P2.maxLength,
            )
            CodeField(
                "LE",
                apduState.le,
                { send(KardReaderIntent.SetApduField(ApduField.LE, it)) },
                Modifier.weight(1f),
                keypadMode = KeypadMode.HEX,
                hexPadState = hexPadState,
                maxLength = ApduField.LE.maxLength,
            )
        }
        Spacer(Modifier.height(8.dp))
        CodeField(
            "DATA (HEX)",
            apduState.data,
            { send(KardReaderIntent.SetApduField(ApduField.DATA, it)) },
            height = 56.dp,
            singleLine = false,
            maxLines = 3,
            keypadMode = KeypadMode.HEX,
            hexPadState = hexPadState,
        )
        Spacer(Modifier.height(8.dp))
        val preview =
            listOf(apduState.cla, apduState.ins, apduState.p1, apduState.p2, apduState.data, apduState.le)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .joinToString(" ")
                .ifBlank { "Awaiting command…" }
        DetailRow("PREVIEW", preview)
        Spacer(Modifier.height(8.dp))
        PrimaryButton("SEND APDU", enabled) { send(KardReaderIntent.SendApdu) }
    }
}

@Composable
private fun StoredApduPicker(
    state: ApduState,
    send: (KardReaderIntent) -> Unit,
) {
    DropdownMenu(
        items = state.storedApduNames,
        itemLabel = { it.ifBlank { "Clear selection" } },
        onSelect = { send(KardReaderIntent.ApplyStoredApdu(it)) },
    ) { expand ->
        OutlineButton(
            text = state.selectedStoredApdu.ifBlank { "STORED" },
            enabled = true,
            onClick = expand,
        )
    }
}

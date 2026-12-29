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
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.Res
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.awaiting_command
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.clear_selection
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.data_hex
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.preview
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.send_apdu
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.stored_apdus
import org.jetbrains.compose.resources.stringResource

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
            stringResource(Res.string.data_hex),
            apduState.data,
            { send(KardReaderIntent.SetApduField(ApduField.DATA, it)) },
            height = 56.dp,
            singleLine = false,
            maxLines = 3,
            keypadMode = KeypadMode.HEX,
            hexPadState = hexPadState,
        )
        Spacer(Modifier.height(8.dp))
        val awaitingCommand = stringResource(Res.string.awaiting_command)
        val preview =
            listOf(apduState.cla, apduState.ins, apduState.p1, apduState.p2, apduState.data, apduState.le)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .joinToString(" ")
                .ifBlank { awaitingCommand }
        DetailRow(stringResource(Res.string.preview), preview)
        Spacer(Modifier.height(8.dp))
        PrimaryButton(stringResource(Res.string.send_apdu), enabled) { send(KardReaderIntent.SendApdu) }
    }
}

@Composable
private fun StoredApduPicker(
    state: ApduState,
    send: (KardReaderIntent) -> Unit,
) {
    val clearSelection = stringResource(Res.string.clear_selection)
    DropdownMenu(
        items = state.storedApduNames,
        itemLabel = { it.ifBlank { clearSelection } },
        onSelect = { send(KardReaderIntent.ApplyStoredApdu(it)) },
    ) { expand ->
        OutlineButton(
            text = state.selectedStoredApdu.ifBlank { stringResource(Res.string.stored_apdus) },
            enabled = true,
            onClick = expand,
        )
    }
}

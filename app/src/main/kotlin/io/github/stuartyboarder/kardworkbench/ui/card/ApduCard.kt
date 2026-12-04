package io.github.stuartyboarder.kardworkbench.ui.card

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import io.github.stuartyboarder.kardworkbench.ui.ApduField
import io.github.stuartyboarder.kardworkbench.ui.ApduState
import io.github.stuartyboarder.kardworkbench.ui.KardReaderIntent
import io.github.stuartyboarder.kardworkbench.ui.Palette
import io.github.stuartyboarder.kardworkbench.ui.components.detailRow
import io.github.stuartyboarder.kardworkbench.ui.components.miniField
import io.github.stuartyboarder.kardworkbench.ui.components.outlineButton
import io.github.stuartyboarder.kardworkbench.ui.components.primaryButton
import io.github.stuartyboarder.kardworkbench.ui.components.sectionCard
import io.github.stuartyboarder.kardworkbench.ui.monoStyle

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
        accent = Palette.Primary,
        modifier = modifier,
        action = { storedApduPicker(apduState, send) },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            miniField(
                "CLA",
                apduState.cla,
                { send(KardReaderIntent.SetApduField(ApduField.CLA, it)) },
                Modifier.weight(1f),
            )
            miniField(
                "INS",
                apduState.ins,
                { send(KardReaderIntent.SetApduField(ApduField.INS, it)) },
                Modifier.weight(1f),
            )
            miniField(
                "P1",
                apduState.p1,
                { send(KardReaderIntent.SetApduField(ApduField.P1, it)) },
                Modifier.weight(1f),
            )
            miniField(
                "P2",
                apduState.p2,
                { send(KardReaderIntent.SetApduField(ApduField.P2, it)) },
                Modifier.weight(1f),
            )
            miniField(
                "LE",
                apduState.le,
                { send(KardReaderIntent.SetApduField(ApduField.LE, it)) },
                Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(8.dp))
        multiField("DATA (HEX)", apduState.data) { send(KardReaderIntent.SetApduField(ApduField.DATA, it)) }
        Spacer(Modifier.height(8.dp))
        val preview =
            listOf(apduState.cla, apduState.ins, apduState.p1, apduState.p2, apduState.data, apduState.le)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .joinToString(" ")
                .ifBlank { "Awaiting command…" }
        detailRow("PREVIEW", preview, Palette.Primary)
        Spacer(Modifier.height(8.dp))
        primaryButton("SEND APDU", enabled) { send(KardReaderIntent.SendApdu) }
    }
}

@Composable
private fun storedApduPicker(
    state: ApduState,
    send: (KardReaderIntent) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        outlineButton(
            text = state.selectedStoredApdu.ifBlank { "STORED" },
            enabled = true,
            onClick = { expanded = true },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            state.storedApduNames.forEach { name ->
                DropdownMenuItem(
                    onClick = {
                        send(KardReaderIntent.ApplyStoredApdu(name))
                        expanded = false
                    },
                ) {
                    Text(name.ifBlank { "Clear selection" }, style = MaterialTheme.typography.body2)
                }
            }
        }
    }
}

@Composable
private fun multiField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.overline, color = if (focused) Palette.Primary else Palette.Faint)
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Palette.Sunken)
                .border(
                    1.dp,
                    if (focused) Palette.Primary else Palette.BorderSoft,
                    RoundedCornerShape(10.dp),
                ).padding(10.dp),
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxSize().onFocusChanged { focused = it.isFocused },
                textStyle = monoStyle(12, Palette.Text),
                cursorBrush = SolidColor(Palette.Secondary),
                maxLines = 3,
            )
        }
    }
}

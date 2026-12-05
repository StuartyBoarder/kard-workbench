package io.github.stuartyboarder.kardworkbench.ui.card

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp16
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp23
import io.github.stuartyboarder.kardworkbench.itso.api.Loc1
import io.github.stuartyboarder.kardworkbench.itso.api.Loc1Payload
import io.github.stuartyboarder.kardworkbench.itso.api.ReadItsoShellResult
import io.github.stuartyboarder.kardworkbench.ui.Palette
import io.github.stuartyboarder.kardworkbench.ui.components.detailRow
import io.github.stuartyboarder.kardworkbench.ui.components.outlineButton
import io.github.stuartyboarder.kardworkbench.ui.components.sectionCard
import io.github.stuartyboarder.kardworkbench.ui.dialog.itsoShellDetails
import io.github.stuartyboarder.kardworkbench.ui.itso.itsoFvcLabel
import io.github.stuartyboarder.kardworkbench.ui.itso.itsoTypeLabel
import io.github.stuartyboarder.kardworkbench.ui.monoStyle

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
            infoRow(
                mapOf(
                    "ISRN" to (itsoShellResult?.shellEnvironment?.isrn?.value ?: "No ITSO card read yet"),
                    "FVC" to (itsoShellResult?.shellEnvironment?.fvc?.itsoFvcLabel() ?: "—"),
                    "Expiry Date" to (itsoShellResult?.shellEnvironment?.expiryDate?.toString() ?: "—"),
                ),
                valueColor = if (itsoShellResult == null) Palette.Faint else Palette.Text,
                labelColor = Palette.Primary,
            )
            val ipeEntries =
                itsoShellResult
                    ?.ipes
                    .orEmpty()
            if (ipeEntries.isEmpty()) {
                detailRow(
                    label = "IPE",
                    value = "No IPE entries",
                    valueColor = Palette.Faint,
                    labelColor = Palette.Primary,
                )
            } else {
                ipeEntries.forEach { ipe ->
                    infoRow(
                        mutableMapOf(
                            "OID" to ipe.entry.oid.toString(),
                            "TYP" to ipe.entry.typ.itsoTypeLabel(),
                            "PTYP" to ipe.entry.typ.toString(),
                            "Expiry Date" to ipe.entry.expiryDate.toString(),
                        ).apply {
                            when (ipe) {
                                is IpeTyp16 -> {
                                    set("DOB", ipe.dateOfBirth?.localDate.toString())
                                }
                                is IpeTyp23 -> {
                                    set("Trip", "${ipe.origin1?.toDisplayString()} to ${ipe.destination1?.toDisplayString()}")
                                }
                                else -> none()
                            }
                        },
                        valueColor = Palette.Faint,
                        labelColor = Palette.Primary,
                    )
                }
            }
        }
    }
}

@Composable
internal fun infoRow(
    info: Map<String, String>,
    valueColor: Color,
    labelColor: Color = Palette.Faint,
    wrapValue: Boolean = false,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Palette.Sunken)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        info.forEach { (label, value) ->
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = if (wrapValue) Alignment.Top else Alignment.CenterVertically,
            ) {
                Text(label, style = MaterialTheme.typography.overline, color = labelColor)
                Spacer(Modifier.width(8.dp))
                Text(
                    value,
                    modifier = if (wrapValue) Modifier.weight(1f) else Modifier,
                    style = monoStyle(11, valueColor),
                    maxLines = if (wrapValue) Int.MAX_VALUE else 1,
                    overflow = if (wrapValue) TextOverflow.Clip else TextOverflow.Ellipsis,
                )
            }
        }
    }
}

internal fun Loc1.toDisplayString() = when (this.locationCode) {
    is Loc1Payload.BusFareStageType1 -> "TODO()"
    is Loc1Payload.RawBytes -> "TODO()"
    is Loc1Payload.ShortRailNlc -> (this.locationCode as Loc1Payload.ShortRailNlc).nlc
}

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
import io.github.stuartyboarder.kardworkbench.emv.api.ReadEmvCardResult
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp16
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp23
import io.github.stuartyboarder.kardworkbench.itso.api.Loc1
import io.github.stuartyboarder.kardworkbench.itso.api.Loc1Payload
import io.github.stuartyboarder.kardworkbench.itso.api.ReadItsoShellResult
import io.github.stuartyboarder.kardworkbench.ui.AppTheme
import io.github.stuartyboarder.kardworkbench.ui.components.detailRow
import io.github.stuartyboarder.kardworkbench.ui.components.outlineButton
import io.github.stuartyboarder.kardworkbench.ui.components.sectionCard
import io.github.stuartyboarder.kardworkbench.ui.dialog.emvCardDetails
import io.github.stuartyboarder.kardworkbench.ui.dialog.itsoShellDetails
import io.github.stuartyboarder.kardworkbench.ui.itso.itsoFvcLabel
import io.github.stuartyboarder.kardworkbench.ui.itso.itsoTypeLabel
import io.github.stuartyboarder.kardworkbench.ui.monoStyle
import kotlinx.io.bytestring.toHexString

@Composable
internal fun cardDetailsCard(
    itsoShellResult: ReadItsoShellResult.Success? = null,
    emvCardResult: ReadEmvCardResult.Success? = null,
    modifier: Modifier = Modifier.Companion,
) {
    var showDetails by remember(itsoShellResult, emvCardResult) { mutableStateOf(false) }

    if (showDetails) {
        if (itsoShellResult != null) {
            itsoShellDetails(itsoShellResult, onDismiss = { showDetails = false })
        } else if (emvCardResult != null) {
            emvCardDetails(emvCardResult, onDismiss = { showDetails = false })
        }
    }

    sectionCard(
        title = "Card Details",
        subtitle = "ITSO shell or EMV card",
        badge = "D",
        accent = AppTheme.colors.primary,
        modifier = modifier,
        action = { outlineButton("Details", itsoShellResult != null || emvCardResult != null) { showDetails = true } },
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (itsoShellResult != null) {
                infoRow(
                    valueColor = AppTheme.colors.text,
                    labelColor = AppTheme.colors.primary,
                ) {
                    val env = itsoShellResult.shellEnvironment
                    row("ISRN", env.isrn.value)
                    row("FVC", env.fvc.itsoFvcLabel())
                    row("Expiry Date", env.expiryDate.toString())
                }
                val ipeEntries = itsoShellResult.ipes
                if (ipeEntries.isEmpty()) {
                    detailRow(
                        label = "IPE",
                        value = "No IPE entries",
                        valueColor = AppTheme.colors.text,
                        labelColor = AppTheme.colors.primary,
                    )
                } else {
                    ipeEntries.forEach { ipe ->
                        infoRow(
                            valueColor = AppTheme.colors.text,
                            labelColor = AppTheme.colors.primary,
                        ) {
                            row("Type", ipe.entry.typ.itsoTypeLabel())
                            pair(
                                "OID",
                                ipe.entry.oid.toString(),
                                "PTYP",
                                ipe.entry.typ.toString(),
                            )
                            row("Expiry Date", ipe.entry.expiryDate.toString())
                            when (ipe) {
                                is IpeTyp16 -> {
                                    row("DOB", ipe.dateOfBirth?.localDate.toString())
                                }
                                is IpeTyp23 -> {
                                    row(
                                        "Trip",
                                        "${ipe.origin1?.toDisplayString()} to ${ipe.destination1?.toDisplayString()}",
                                    )
                                }
                                else -> {
                                    Unit
                                }
                            }
                        }
                    }
                }
            } else if (emvCardResult != null) {
                val card = emvCardResult.card
                infoRow(
                    valueColor = AppTheme.colors.text,
                    labelColor = AppTheme.colors.primary,
                ) {
                    row("PAN", card.maskedPan ?: "Unknown")
                    row("Type", card.type ?: "Unknown")
                    row("Expiry Date", card.expiryDate?.toString() ?: "Unknown")
                }
                card.applications.forEach { application ->
                    infoRow(
                        valueColor = AppTheme.colors.text,
                        labelColor = AppTheme.colors.primary,
                    ) {
                        row("Application", application.label ?: "Unknown")
                        row("AID", application.aid ?: "Unknown")
                    }
                }
            }
        }
    }
}

@DslMarker
annotation class InfoRowDsl

data class InfoEntry(
    val label: String,
    val value: String,
    val valueColor: Color? = null,
)

@InfoRowDsl
class InfoRowScope {
    internal val rows = mutableListOf<List<InfoEntry>>()

    /** Full-width row (1 item) */
    fun row(
        label: String,
        value: String,
        valueColor: Color? = null,
    ) {
        rows.add(listOf(InfoEntry(label, value, valueColor)))
    }

    /** Two-column row (2 items side by side) */
    fun pair(
        firstLabel: String,
        firstValue: String,
        secondLabel: String,
        secondValue: String,
        firstColor: Color? = null,
        secondColor: Color? = null,
    ) {
        rows.add(
            listOf(
                InfoEntry(firstLabel, firstValue, firstColor),
                InfoEntry(secondLabel, secondValue, secondColor),
            ),
        )
    }

    /** Optional helper if you want to pass a single half-width item */
    fun halfRow(
        label: String,
        value: String,
        valueColor: Color? = null,
    ) {
        rows.add(listOf(InfoEntry(label, value, valueColor), InfoEntry("", "")))
    }
}

@Composable
internal fun infoRow(
    valueColor: Color,
    labelColor: Color = AppTheme.colors.faint,
    wrapValue: Boolean = false,
    content: InfoRowScope.() -> Unit,
) {
    val rows = InfoRowScope().apply(content).rows

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(AppTheme.colors.sunken)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        rows.forEach { rowItems ->
            val isFullRow = rowItems.size == 1
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = if (wrapValue) Alignment.Top else Alignment.CenterVertically,
            ) {
                rowItems.forEach { entry ->
                    if (entry.label.isEmpty() && entry.value.isEmpty()) {
                        Spacer(Modifier.weight(1f))
                    } else {
                        val effectiveWrap = wrapValue || isFullRow
                        Row(
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = entry.label,
                                modifier = Modifier.alignByBaseline(),
                                style = MaterialTheme.typography.overline,
                                color = labelColor,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = entry.value,
                                modifier =
                                    (if (effectiveWrap) Modifier.weight(1f) else Modifier)
                                        .alignByBaseline(),
                                style = monoStyle(11, entry.valueColor ?: valueColor),
                                maxLines = if (effectiveWrap) Int.MAX_VALUE else 1,
                                overflow = if (effectiveWrap) TextOverflow.Clip else TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

internal fun Loc1.toDisplayString() =
    when (val code = locationCode) {
        is Loc1Payload.BusFareStageType1 -> "${code.stageNumber}/${code.machineNumber}"
        is Loc1Payload.RawBytes -> code.bytes.toHexString()
        is Loc1Payload.ShortRailNlc -> "${code.name} (${code.nlc})"
    }

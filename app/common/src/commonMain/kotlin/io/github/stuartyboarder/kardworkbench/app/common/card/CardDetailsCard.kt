package io.github.stuartyboarder.kardworkbench.app.common.card

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.stuartyboarder.kardworkbench.app.common.OutlineButton
import io.github.stuartyboarder.kardworkbench.app.common.SectionCard
import io.github.stuartyboarder.kardworkbench.app.common.dialog.DetailsFocus
import io.github.stuartyboarder.kardworkbench.app.common.dialog.EmvCardDetails
import io.github.stuartyboarder.kardworkbench.app.common.dialog.ItsoShellDetails
import io.github.stuartyboarder.kardworkbench.app.common.itso.itsoFvcLabel
import io.github.stuartyboarder.kardworkbench.app.common.itso.itsoTypeLabel
import io.github.stuartyboarder.kardworkbench.emv.api.EmvApplicationSummary
import io.github.stuartyboarder.kardworkbench.emv.api.EmvCardSummary
import io.github.stuartyboarder.kardworkbench.emv.api.ReadEmvCardResult
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp16
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp23
import io.github.stuartyboarder.kardworkbench.itso.api.Loc1
import io.github.stuartyboarder.kardworkbench.itso.api.Loc1Payload
import io.github.stuartyboarder.kardworkbench.itso.api.ReadItsoShellResult
import kotlinx.datetime.LocalDate
import kotlinx.io.bytestring.toHexString

@Composable
fun CardDetailsCard(
    modifier: Modifier = Modifier,
    itsoShellResult: ReadItsoShellResult.Success? = null,
    emvCardResult: ReadEmvCardResult.Success? = null,
) {
    // What the details dialog is showing: nothing, the whole card (null focus) or one part of it.
    var details by remember(itsoShellResult, emvCardResult) { mutableStateOf<DetailsRequest?>(null) }

    fun showOnly(
        title: String,
        vararg path: String,
    ) {
        details = DetailsRequest(DetailsFocus(title, path.toList()))
    }

    details?.let { request ->
        if (itsoShellResult != null) {
            ItsoShellDetails(itsoShellResult, onDismiss = { details = null }, focus = request.focus)
        } else if (emvCardResult != null) {
            EmvCardDetails(emvCardResult, onDismiss = { details = null }, focus = request.focus)
        }
    }

    SectionCard(
        title = "Card Details",
        badge = "D",
        modifier = modifier,
        action = {
            OutlineButton("Details", itsoShellResult != null || emvCardResult != null) {
                details = DetailsRequest(focus = null)
            }
        },
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (itsoShellResult != null) {
                InfoRow(onClick = { showOnly("Shell Environment", "shellEnvironment") }) {
                    val env = itsoShellResult.shellEnvironment
                    row("ISRN", env.isrn.value)
                    row("FVC", env.fvc.itsoFvcLabel())
                    row("Expiry Date", env.expiryDate.toString())
                }
                val ipeEntries = itsoShellResult.ipes
                if (ipeEntries.isEmpty()) {
                    InfoRow {
                        row("IPE", "No IPEs")
                    }
                } else {
                    ipeEntries.forEachIndexed { index, ipe ->
                        InfoRow(onClick = { showOnly("IPE OID ${ipe.entry.oid}", "ipes", "${index + 1}") }) {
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
                                }
                            }
                        }
                    }
                }
            } else if (emvCardResult != null) {
                val card = emvCardResult.card
                InfoRow(onClick = { showOnly("Card", "card") }) {
                    row("PAN", card.maskedPan ?: "Unknown")
                    row("Type", card.type ?: "Unknown")
                    row("Expiry Date", card.expiryDate?.toString() ?: "Unknown")
                }
                card.applications.forEachIndexed { index, application ->
                    InfoRow(
                        onClick = { showOnly("Application ${index + 1}", "card", "applications", "${index + 1}") },
                    ) {
                        row("Application", application.label ?: "Unknown")
                        row("AID", application.aid ?: "Unknown")
                    }
                }
            }
        }
    }
}

private data class DetailsRequest(
    val focus: DetailsFocus?,
)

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
}

@Composable
internal fun InfoRow(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: InfoRowScope.() -> Unit,
) {
    OutlinedCard(
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                    .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            InfoRowScope().apply(content).rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    rowItems.forEach { (label, value, valueColor) ->
                        if (label.isEmpty() && value.isEmpty()) {
                            Spacer(Modifier.weight(1f))
                        } else {
                            Row(
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = value,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = valueColor ?: MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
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

@Preview
@Composable
fun CardDetailsCardPreview() {
    CardDetailsCard(
        emvCardResult =
            ReadEmvCardResult.Success(
                EmvCardSummary(
                    "411111111111111",
                    "Visa",
                    LocalDate(2030, 12, 31),
                    listOf(
                        EmvApplicationSummary(
                            "Visa",
                            "A0000000000001",
                        ),
                    ),
                    readTimeMs = 200,
                ),
            ),
    )
}

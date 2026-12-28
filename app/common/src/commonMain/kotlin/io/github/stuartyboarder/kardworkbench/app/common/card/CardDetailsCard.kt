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
import io.github.stuartyboarder.kardworkbench.app.common.dialog.DetailsDialog
import io.github.stuartyboarder.kardworkbench.app.common.dialog.TreeNode
import io.github.stuartyboarder.kardworkbench.app.common.dialog.detailsTree
import io.github.stuartyboarder.kardworkbench.app.common.itso.itsoFvcLabel
import io.github.stuartyboarder.kardworkbench.app.common.itso.itsoTypeLabel
import io.github.stuartyboarder.kardworkbench.emv.api.EmvApplicationSummary
import io.github.stuartyboarder.kardworkbench.emv.api.EmvCardSummary
import io.github.stuartyboarder.kardworkbench.emv.api.ReadEmvCardResult
import io.github.stuartyboarder.kardworkbench.itso.api.IpeData
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp16
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp2
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp23
import io.github.stuartyboarder.kardworkbench.itso.api.Loc1
import io.github.stuartyboarder.kardworkbench.itso.api.Loc1Payload
import io.github.stuartyboarder.kardworkbench.itso.api.ReadItsoShellResult
import io.github.stuartyboarder.kardworkbench.itso.api.TransientTicketRecord
import kotlinx.datetime.LocalDate
import kotlinx.io.bytestring.toHexString

@Composable
fun CardDetailsCard(
    modifier: Modifier = Modifier,
    itsoShellResult: ReadItsoShellResult.Success? = null,
    emvCardResult: ReadEmvCardResult.Success? = null,
) {
    var details by remember(itsoShellResult, emvCardResult) { mutableStateOf<TreeNode?>(null) }

    var selectedIpe by remember(itsoShellResult, emvCardResult) { mutableStateOf<IpeData?>(null) }

    details?.let { DetailsDialog(it, onDismiss = { details = null }) }
    selectedIpe?.let { IpeDetailsDialog(it, onDismiss = { selectedIpe = null }) }

    var selectedTicket by remember(itsoShellResult) { mutableStateOf<TransientTicketRecord?>(null) }
    selectedTicket?.let { TransientTicketDialog(it, onDismiss = { selectedTicket = null }) }

    SectionCard(
        title = "Card Details",
        badge = "D",
        modifier = modifier,
        action = {
            OutlineButton("Details", itsoShellResult != null || emvCardResult != null) {
                details =
                    if (itsoShellResult != null) {
                        detailsTree("ITSO Shell", itsoShellResult)
                    } else {
                        detailsTree("EMV Card", checkNotNull(emvCardResult))
                    }
            }
        },
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val showItem = { tree: TreeNode -> details = tree }

            if (itsoShellResult != null) {
                ItsoPanels(
                    itsoShellResult,
                    showItem,
                    onShowIpe = { selectedIpe = it },
                    onShowTicket = { selectedTicket = it },
                )
            } else if (emvCardResult != null) {
                EmvPanels(emvCardResult.card, showItem)
            }
        }
    }
}

@Composable
private fun ItsoPanels(
    result: ReadItsoShellResult.Success,
    onShow: (TreeNode) -> Unit,
    onShowIpe: (IpeData) -> Unit,
    onShowTicket: (TransientTicketRecord) -> Unit,
) {
    val env = result.shellEnvironment
    InfoRow(onClick = { onShow(detailsTree("Shell Environment", env)) }) {
        row("ISRN", env.isrn.value)
        row("FVC", env.fvc.itsoFvcLabel())
        row("Expiry Date", env.expiryDate.toString())
    }

    if (result.ipes.isEmpty()) {
        InfoRow {
            row("IPE", "No IPEs")
        }
    }
    result.ipes.forEach { ipe ->
        InfoRow(onClick = { onShowIpe(ipe) }) {
            row("Type", ipe.entry.typ.itsoTypeLabel())
            pair(
                "OID",
                ipe.entry.oid.toString(),
                "PTYP",
                ipe.entry.typ.toString(),
            )
            row("Expiry Date", ipe.entry.expiryDate.toString())
            when (ipe) {
                is IpeTyp2 -> {
                    row(
                        "Balance",
                        ipe.valueRecords
                            .first()
                            .value
                            .toString(),
                    )
                }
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
    result.transientTickets.forEach { ticket ->
        InfoRow(onClick = { onShowTicket(ticket) }) {
            when (ticket) {
                is TransientTicketRecord.Parsed -> {
                    row("Journey", ticket.transactionType.toString())
                    row("Time", ticket.dateTimeStamp.toString())
                    ticket.origin?.let { row("From", it.location.toDisplayString()) }
                    ticket.destination?.let { row("To", it.location.toDisplayString()) }
                }
                is TransientTicketRecord.Unparsed -> {
                    row("Journey", "Not parsed: ${ticket.reason.name}")
                }
            }
        }
    }
}

@Composable
private fun EmvPanels(
    card: EmvCardSummary,
    onShow: (TreeNode) -> Unit,
) {
    InfoRow(onClick = { onShow(detailsTree("Card", card)) }) {
        row("PAN", card.maskedPan ?: "Unknown")
        row("Type", card.type ?: "Unknown")
        row("Expiry Date", card.expiryDate?.toString() ?: "Unknown")
    }
    card.applications.forEachIndexed { index, application ->
        InfoRow(onClick = { onShow(detailsTree("Application ${index + 1}", application)) }) {
            row("Application", application.label ?: "Unknown")
            row("AID", application.aid ?: "Unknown")
        }
    }
}

@DslMarker
annotation class InfoRowDsl

data class InfoEntry(
    val label: String,
    val value: String,
    val valueColor: Color? = null,
    val wrap: Boolean = false,
)

@InfoRowDsl
class InfoRowScope {
    internal val rows = mutableListOf<List<InfoEntry>>()

    /** Full-width row (1 item) */
    fun row(
        label: String,
        value: String,
        valueColor: Color? = null,
        wrap: Boolean = false,
    ) {
        rows.add(listOf(InfoEntry(label, value, valueColor, wrap)))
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
                    rowItems.forEach { (label, value, valueColor, wrap) ->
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
                                    maxLines = if (wrap) Int.MAX_VALUE else 1,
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

internal fun Loc1.toDisplayString() = locationCode.toDisplayString()

internal fun Loc1Payload.toDisplayString() =
    when (this) {
        is Loc1Payload.BusFareStageType1 -> "$stageNumber/$machineNumber"
        is Loc1Payload.RawBytes -> bytes.toHexString()
        is Loc1Payload.ShortRailNlc -> "$name ($nlc)"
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

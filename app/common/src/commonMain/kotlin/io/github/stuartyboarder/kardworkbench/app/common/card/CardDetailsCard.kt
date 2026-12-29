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
import io.github.stuartyboarder.kardworkbench.app.common.UiText
import io.github.stuartyboarder.kardworkbench.app.common.dialog.DetailsDialog
import io.github.stuartyboarder.kardworkbench.app.common.dialog.TreeNode
import io.github.stuartyboarder.kardworkbench.app.common.dialog.detailsTree
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.Res
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.application_number
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.card
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.card_details
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.details
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.emv_card
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.itso_shell
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_aid
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_application
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_balance
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_dob
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_expiry_date
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_fvc
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_ipe
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_isrn
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_oid
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_pan
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_ptyp
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_records
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_trip
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_type
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.no_ipes
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.shell_environment
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.transient_ticket_log
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.trip_route
import io.github.stuartyboarder.kardworkbench.app.common.itso.itsoFvcLabel
import io.github.stuartyboarder.kardworkbench.app.common.itso.itsoTypeLabel
import io.github.stuartyboarder.kardworkbench.app.common.resolve
import io.github.stuartyboarder.kardworkbench.emv.api.EmvApplicationSummary
import io.github.stuartyboarder.kardworkbench.emv.api.EmvCardSummary
import io.github.stuartyboarder.kardworkbench.emv.api.ReadEmvCardResult
import io.github.stuartyboarder.kardworkbench.itso.api.DirectoryItem
import io.github.stuartyboarder.kardworkbench.itso.api.IpeData
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp16
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp2
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp23
import io.github.stuartyboarder.kardworkbench.itso.api.Loc1
import io.github.stuartyboarder.kardworkbench.itso.api.LocData
import io.github.stuartyboarder.kardworkbench.itso.api.ReadItsoShellResult
import io.github.stuartyboarder.kardworkbench.itso.api.TransientTicketLog
import kotlinx.datetime.LocalDate
import kotlinx.io.bytestring.toHexString
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun CardDetailsCard(
    modifier: Modifier = Modifier,
    itsoShellResult: ReadItsoShellResult.Success? = null,
    emvCardResult: ReadEmvCardResult.Success? = null,
) {
    var details by remember(itsoShellResult, emvCardResult) { mutableStateOf<TreeNode?>(null) }

    var selectedItem by remember(itsoShellResult, emvCardResult) { mutableStateOf<DirectoryItem?>(null) }

    details?.let { DetailsDialog(it, onDismiss = { details = null }) }
    selectedItem?.let { ItemDetailsDialog(it, onDismiss = { selectedItem = null }) }

    val itsoShellTitle = stringResource(Res.string.itso_shell)
    val emvCardTitle = stringResource(Res.string.emv_card)
    SectionCard(
        title = stringResource(Res.string.card_details),
        badge = "D",
        modifier = modifier,
        action = {
            OutlineButton(stringResource(Res.string.details), itsoShellResult != null || emvCardResult != null) {
                details =
                    if (itsoShellResult != null) {
                        detailsTree(itsoShellTitle, itsoShellResult)
                    } else {
                        detailsTree(emvCardTitle, checkNotNull(emvCardResult))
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
                ItsoPanels(itsoShellResult, showItem, onShowItem = { selectedItem = it })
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
    onShowItem: (DirectoryItem) -> Unit,
) {
    val env = result.shellEnvironment
    val envTitle = stringResource(Res.string.shell_environment)
    InfoRow(onClick = { onShow(detailsTree(envTitle, env)) }) {
        row(Res.string.label_isrn, env.isrn.value)
        row(Res.string.label_fvc, env.fvc.itsoFvcLabel())
        row(Res.string.label_expiry_date, env.expiryDate)
    }

    if (result.items.none { it is IpeData }) {
        InfoRow {
            row(Res.string.label_ipe, Res.string.no_ipes)
        }
    }
    result.items.forEach { item ->
        InfoRow(onClick = { onShowItem(item) }) {
            row(Res.string.label_type, item.typeLabel())
            when (item) {
                is IpeData -> ipeRows(item)
                is TransientTicketLog -> row(Res.string.label_records, item.records.size)
            }
        }
    }
}

private fun InfoRowScope.ipeRows(ipe: IpeData) {
    pair(
        Res.string.label_oid,
        ipe.entry.oid,
        Res.string.label_ptyp,
        ipe.entry.typ,
    )
    row(Res.string.label_expiry_date, ipe.entry.expiryDate)
    when (ipe) {
        is IpeTyp2 -> {
            row(
                Res.string.label_balance,
                ipe.valueRecords
                    .first()
                    .value,
            )
        }
        is IpeTyp16 -> {
            row(Res.string.label_dob, ipe.dateOfBirth?.localDate)
        }
        is IpeTyp23 -> {
            row(
                Res.string.label_trip,
                UiText.Resource(
                    Res.string.trip_route,
                    listOf(ipe.origin1?.toDisplayString() ?: "—", ipe.destination1?.toDisplayString() ?: "—"),
                ),
            )
        }
        else -> {
        }
    }
}

internal fun DirectoryItem.typeLabel(): StringResource =
    when (this) {
        is IpeData -> entry.typ.itsoTypeLabel()
        is TransientTicketLog -> Res.string.transient_ticket_log
    }

@Composable
private fun EmvPanels(
    card: EmvCardSummary,
    onShow: (TreeNode) -> Unit,
) {
    val cardTitle = stringResource(Res.string.card)
    InfoRow(onClick = { onShow(detailsTree(cardTitle, card)) }) {
        row(Res.string.label_pan, card.maskedPan)
        row(Res.string.label_type, card.type)
        row(Res.string.label_expiry_date, card.expiryDate)
    }
    card.applications.forEachIndexed { index, application ->
        val title = stringResource(Res.string.application_number, index + 1)
        InfoRow(onClick = { onShow(detailsTree(title, application)) }) {
            row(Res.string.label_application, application.label)
            row(Res.string.label_aid, application.aid)
        }
    }
}

@DslMarker
annotation class InfoRowDsl

data class InfoEntry(
    val label: StringResource,
    val value: UiText,
    val valueColor: Color? = null,
    val wrap: Boolean = false,
)

@InfoRowDsl
class InfoRowScope {
    internal val rows = mutableListOf<List<InfoEntry>>()

    /** Full-width row (1 item) */
    fun row(
        label: StringResource,
        value: Any?,
        valueColor: Color? = null,
        wrap: Boolean = false,
    ) {
        rows.add(listOf(InfoEntry(label, value.asUiText(), valueColor, wrap)))
    }

    /** Two-column row (2 items side by side) */
    fun pair(
        firstLabel: StringResource,
        firstValue: Any?,
        secondLabel: StringResource,
        secondValue: Any?,
        firstColor: Color? = null,
        secondColor: Color? = null,
    ) {
        rows.add(
            listOf(
                InfoEntry(firstLabel, firstValue.asUiText(), firstColor),
                InfoEntry(secondLabel, secondValue.asUiText(), secondColor),
            ),
        )
    }
}

private fun Any?.asUiText(): UiText =
    when (this) {
        null -> UiText.Literal("—")
        is UiText -> this
        is StringResource -> UiText.Resource(this)
        else -> UiText.Literal(toString())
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
                        Row(
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = stringResource(label),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = value.resolve(),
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

internal fun Loc1.toDisplayString() = data.toDisplayString()

internal fun LocData.toDisplayString() =
    when (this) {
        is LocData.BusFareStageType1 -> "$stageNumber/$machineNumber"
        is LocData.RawBytes -> bytes.toHexString()
        is LocData.ShortRailNlc -> "$name ($nlc)"
        is LocData.NaptanCode -> "$name ($busStopCode)"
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

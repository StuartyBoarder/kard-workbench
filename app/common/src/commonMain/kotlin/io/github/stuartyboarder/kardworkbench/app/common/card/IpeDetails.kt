package io.github.stuartyboarder.kardworkbench.app.common.card

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.stuartyboarder.kardworkbench.app.common.PrimaryButton
import io.github.stuartyboarder.kardworkbench.app.common.dialog.DetailsPanel
import io.github.stuartyboarder.kardworkbench.app.common.itso.itsoTypeLabel
import io.github.stuartyboarder.kardworkbench.itso.api.IpeData
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp16
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp2
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp22
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp23
import io.github.stuartyboarder.kardworkbench.itso.api.ParsedValueRecord
import io.github.stuartyboarder.kardworkbench.itso.api.ValueRecord
import io.github.stuartyboarder.kardworkbench.itso.api.ValueRecordDataGroup
import kotlinx.io.bytestring.toHexString

@Composable
internal fun IpeDetailsDialog(
    ipe: IpeData,
    onDismiss: () -> Unit,
) {
    DetailsPanel(
        onDismiss = onDismiss,
        actions = { PrimaryButton("Close", onClick = onDismiss) },
    ) {
        SelectionContainer {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("IPE OID ${ipe.entry.oid}", style = MaterialTheme.typography.titleMedium)
                IpeDataCard(ipe)
                ipe.valueGroups().forEachIndexed { index, group ->
                    ValueGroupCard("Value Group ${index + 1}", group)
                }
            }
        }
    }
}

/** A titled card. Each block of IPE information gets its own. */
@Composable
private fun DetailsSection(
    title: String,
    content: InfoRowScope.() -> Unit,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        InfoRow(content = content)
    }
}

@Composable
private fun IpeDataCard(ipe: IpeData) {
    DetailsSection("IPE Data") {
        row("Type", ipe.entry.typ.itsoTypeLabel())
        pair("OID", ipe.entry.oid.toString(), "PTYP", ipe.entry.typ.toString())
        row("Expiry Date", ipe.entry.expiryDate.toString())
        // Add the fields for each IPE type here.
        when (ipe) {
            is IpeTyp16 -> {
                row("DOB", ipe.dateOfBirth?.localDate?.toString() ?: "Unknown")
            }
            is IpeTyp23 -> {
                row("Origin", ipe.origin1?.toDisplayString() ?: "Unknown")
                row("Destination", ipe.destination1?.toDisplayString() ?: "Unknown")
            }
            is IpeData.UnparsedIpeData -> {
                row("Not parsed", ipe.reason.name)
                row("Data", ipe.payload.toHexString(), wrap = true)
            }
            is IpeData.Failure -> {
                row("Failure", ipe.reason.name)
                row("Detail", ipe.detail, wrap = true)
            }
            else -> {}
        }
    }
}

@Composable
private fun ValueGroupCard(
    title: String,
    group: ValueRecordDataGroup,
) {
    DetailsSection(title) {
        when (group) {
            is ValueRecordDataGroup.Parsed -> {
                if (group.valueRecords.isEmpty()) {
                    row("Records", "None")
                }
                group.valueRecords.forEachIndexed { index, record -> valueRecordRows(index + 1, record) }
            }
            is ValueRecordDataGroup.Unparsed -> {
                row("Not parsed", group.reason.name)
                row("Data", group.payload.toHexString(), wrap = true)
            }
        }
    }
}

private fun InfoRowScope.valueRecordRows(
    number: Int,
    record: ValueRecord,
) {
    when (record) {
        is ParsedValueRecord -> {
            pair("Record", number.toString(), "TS#", record.transactionSequenceNumber.toString())
            pair(
                "Transaction Type",
                record.transactionType.toString(),
                "Action",
                record.actionSequenceNumber.toString(),
            )
            row("Date", record.dateTimeStamp.toString())
        }
        is ValueRecord.UnparsedValueRecord -> {
            row("Record", number.toString())
            row("Data", record.data.toHexString(), wrap = true)
        }
    }
}

private fun IpeData.valueGroups(): List<ValueRecordDataGroup> =
    when (this) {
        is IpeTyp2 -> valueRecordDataGroups
        is IpeTyp22 -> valueRecordDataGroups
        is IpeTyp23 -> valueRecordDataGroups
        else -> null
    }.orEmpty()

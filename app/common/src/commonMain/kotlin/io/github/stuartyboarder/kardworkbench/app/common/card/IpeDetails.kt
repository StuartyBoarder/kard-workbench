package io.github.stuartyboarder.kardworkbench.app.common.card

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.stuartyboarder.kardworkbench.app.common.PrimaryButton
import io.github.stuartyboarder.kardworkbench.app.common.dialog.DetailsPanel
import io.github.stuartyboarder.kardworkbench.app.common.itso.itsoTypeLabel
import io.github.stuartyboarder.kardworkbench.itso.api.Amount
import io.github.stuartyboarder.kardworkbench.itso.api.Currency
import io.github.stuartyboarder.kardworkbench.itso.api.DirectoryEntry
import io.github.stuartyboarder.kardworkbench.itso.api.DirectoryItem
import io.github.stuartyboarder.kardworkbench.itso.api.IpeData
import io.github.stuartyboarder.kardworkbench.itso.api.IpeHeader
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp16
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp2
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp22
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp22ValueRecord
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp23
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp23ValueRecord
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp2Flags
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp2ValueFlags
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp2ValueRecord
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDate
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDateTime
import io.github.stuartyboarder.kardworkbench.itso.api.ParsedValueRecord
import io.github.stuartyboarder.kardworkbench.itso.api.PaymentAmount
import io.github.stuartyboarder.kardworkbench.itso.api.PaymentMethod
import io.github.stuartyboarder.kardworkbench.itso.api.Percentage
import io.github.stuartyboarder.kardworkbench.itso.api.TransactionType
import io.github.stuartyboarder.kardworkbench.itso.api.TransientTicketLog
import io.github.stuartyboarder.kardworkbench.itso.api.TransientTicketRecord
import io.github.stuartyboarder.kardworkbench.itso.api.ValueGroupHeader
import io.github.stuartyboarder.kardworkbench.itso.api.ValueRecord
import io.github.stuartyboarder.kardworkbench.itso.api.ValueRecordDataGroup
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.toHexString

@Composable
internal fun ItemDetailsDialog(
    item: DirectoryItem,
    onDismiss: () -> Unit,
) {
    DetailsPanel(
        onDismiss = onDismiss,
        actions = { PrimaryButton("Close", onClick = onDismiss) },
    ) {
        SelectionContainer {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(item.typeLabel(), style = MaterialTheme.typography.titleMedium)
                when (item) {
                    is IpeData -> IpeSections(item)
                    is TransientTicketLog -> TicketSections(item)
                }
            }
        }
    }
}

@Composable
private fun TicketSections(log: TransientTicketLog) {
    log.records.forEachIndexed { index, record ->
        DetailsSection("Ticket ${index + 1}") { ticketRows(record) }
    }
}

@Composable
private fun IpeDetailsContent(ipe: IpeData) {
    SelectionContainer {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(ipe.typeLabel(), style = MaterialTheme.typography.titleMedium)
            IpeSections(ipe)
        }
    }
}

@Composable
private fun IpeSections(ipe: IpeData) {
    IpeDataCard(ipe)
    ipe.valueGroups().filterIsInstance<ParsedValueRecord>().forEach { record ->
        DetailsSection("Transaction ${record.transactionSequenceNumber}") {
            valueRecordRows(record)
            when (record) {
                is IpeTyp2ValueRecord -> {
                    row("Balance", record.value)
                    row("Auto top-up enabled", record.typ2ValueFlags.autoTopUp)
                }
                is IpeTyp22ValueRecord -> {
                    row("Active Pass Expiry", record.expiryDateCurrent)
                    row("Remaining Passes", record.numberRemainingPasses)
                    row("Stored Pass Expiry", record.expiryDateSp)
                }
                is IpeTyp23ValueRecord -> {
                    row("Remaining Rides", record.countRemainingRidesJourneys)
                }
            }
        }
    }
}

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
        row("Type", ipe.typeLabel())
        pair("OID", ipe.entry.oid, "PTYP", ipe.entry.typ)
        row("Expiry Date", ipe.entry.expiryDate)
        // Add the fields for each IPE type here.
        when (ipe) {
            is IpeTyp2 -> {
                pair("Top-up Threshold", ipe.threshold, "Top-up Amount", ipe.topUpAmount)
                pair("Max Balance", ipe.maxValue2, "Max Negative", ipe.maximumNegativeAmount)
            }
            is IpeTyp16 -> {
                row("Language", ipe.language)
                row("Entitlement Start", ipe.entitlementStartDate)
                row("Entitlement Expiry", ipe.entitlementExpiryDate)
                row("DOB", ipe.dateOfBirth?.localDate)
                row("Forename", ipe.forename?.value)
                row("Surname", ipe.surname?.value)
            }
            is IpeTyp23 -> {
                row("Origin", ipe.origin1?.toDisplayString())
                row("Destination", ipe.destination1?.toDisplayString())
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

private fun InfoRowScope.ticketRows(record: TransientTicketRecord) {
    when (record) {
        is TransientTicketRecord.Parsed -> {
            row("Transaction Type", record.transactionType)
            row("Date", record.dateTimeStamp)
            record.origin?.let { row("From", it.location.toDisplayString()) }
            record.destination?.let { row("To", it.location.toDisplayString()) }
            record.amountPaid?.let {
                pair("Amount Paid", it.amount, "Method", it.methodOfPayment)
            }
        }
        is TransientTicketRecord.Unparsed -> {
            row("Not parsed", record.reason.name)
            row("Data", record.payload.toHexString(), wrap = true)
        }
    }
}

private fun InfoRowScope.valueRecordRows(record: ValueRecord) {
    when (record) {
        is ParsedValueRecord -> {
            pair(
                "Transaction Type",
                record.transactionType,
                "Action",
                record.actionSequenceNumber,
            )
            row("Date", record.dateTimeStamp)
        }
        is ValueRecord.UnparsedValueRecord -> {
            row("Data", record.data.toHexString(), wrap = true)
        }
    }
}

internal fun IpeData.valueGroups(): List<ValueRecord> =
    when (this) {
        is IpeTyp2 -> valueRecords
        is IpeTyp22 -> valueRecords
        is IpeTyp23 -> valueRecords
        else -> null
    }.orEmpty()

@Preview
@Composable
fun IpeDetailsPreview() {
    MaterialTheme(colorScheme = darkColorScheme()) {
        IpeDetailsContent(previewIpeTyp2())
    }
}

internal fun previewIpeTyp2(): IpeTyp2 {
    val date = ItsoDate.Valid(date = LocalDate(2030, 1, 1), rawBits = 0x1F3A)
    return IpeTyp2(
        entryIndex = 1,
        entry =
            DirectoryEntry.Ipe(
                oidExtensionFlag = false,
                oid = 333,
                typ = 2,
                ptyp = 0,
                valueGroupPresent = true,
                iinInIpeDataset = false,
                expiryDate = date,
            ),
        ipeHeader = IpeHeader(length = 6, bitMap = 0, formatRevision = 1),
        removeDate = 0,
        productRetailer = 0,
        typ2Flags = IpeTyp2Flags(raw = 0, printTicket = false, printReceipt = false),
        threshold = 0,
        topUpAmount = 0,
        maxValue2 = 0,
        maximumNegativeAmount = 0,
        deposit =
            PaymentAmount(
                amount = 0,
                currency = Currency.fromNibble(0),
                methodOfPayment = PaymentMethod.Known.Unspecified,
                vatSalesTax = Percentage(0),
            ),
        startDateAutoTopUp = date,
        iin = null,
        valueRecordDataGroups =
            listOf(
                ValueRecordDataGroup.Parsed(
                    header = ValueGroupHeader(length = 1, bitMap = 0, formatRevision = 9),
                    valueRecords =
                        listOf(
                            IpeTyp2ValueRecord(
                                transactionType = TransactionType.Sale,
                                transactionSequenceNumber = 546,
                                dateTimeStamp =
                                    ItsoDateTime.Valid(
                                        value = LocalDateTime(2030, 1, 1, 12, 0),
                                        rawBits = 0,
                                    ),
                                isamIdModifier = ByteString(1, 2, 3, 4),
                                actionSequenceNumber = 1,
                                value = Amount(1010L, Currency.fromNibble(0)),
                                countJourneyLegs = 0,
                                cumulativeFare = 0,
                                typ2ValueFlags =
                                    IpeTyp2ValueFlags(
                                        raw = 1,
                                        autoTopUp = true,
                                        ipePriorityOverride = false,
                                        autoTopUpInternal = false,
                                    ),
                            ),
                        ),
                ),
            ),
    )
}

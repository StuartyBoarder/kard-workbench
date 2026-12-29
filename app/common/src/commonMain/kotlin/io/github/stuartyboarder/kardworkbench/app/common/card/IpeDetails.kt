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
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.Res
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.close
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.ipe_data
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_action
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_active_pass_expiry
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_amount_paid
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_auto_top_up_enabled
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_balance
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_data
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_date
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_destination
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_detail
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_dob
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_entitlement_expiry
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_entitlement_start
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_expiry_date
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_failure
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_forename
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_from
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_language
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_max_balance
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_max_negative
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_method
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_not_parsed
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_oid
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_origin
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_ptyp
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_remaining_passes
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_remaining_rides
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_stored_pass_expiry
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_surname
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_to
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_top_up_amount
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_top_up_threshold
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_transaction_type
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.label_type
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.record_number
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.transaction_number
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
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ItemDetailsDialog(
    item: DirectoryItem,
    onDismiss: () -> Unit,
) {
    DetailsPanel(
        onDismiss = onDismiss,
        actions = { PrimaryButton(stringResource(Res.string.close), onClick = onDismiss) },
    ) {
        SelectionContainer {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(item.typeLabel()), style = MaterialTheme.typography.titleMedium)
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
        DetailsSection(stringResource(Res.string.record_number, index + 1)) { ticketRows(record) }
    }
}

@Composable
private fun IpeDetailsContent(ipe: IpeData) {
    SelectionContainer {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(ipe.typeLabel()), style = MaterialTheme.typography.titleMedium)
            IpeSections(ipe)
        }
    }
}

@Composable
private fun IpeSections(ipe: IpeData) {
    IpeDataCard(ipe)
    ipe.valueGroups().filterIsInstance<ParsedValueRecord>().forEach { record ->
        DetailsSection(stringResource(Res.string.transaction_number, record.transactionSequenceNumber)) {
            valueRecordRows(record)
            when (record) {
                is IpeTyp2ValueRecord -> {
                    row(Res.string.label_balance, record.value)
                    row(Res.string.label_auto_top_up_enabled, record.typ2ValueFlags.autoTopUp)
                }
                is IpeTyp22ValueRecord -> {
                    row(Res.string.label_active_pass_expiry, record.expiryDateCurrent)
                    row(Res.string.label_remaining_passes, record.numberRemainingPasses)
                    row(Res.string.label_stored_pass_expiry, record.expiryDateSp)
                }
                is IpeTyp23ValueRecord -> {
                    row(Res.string.label_remaining_rides, record.countRemainingRidesJourneys)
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
    DetailsSection(stringResource(Res.string.ipe_data)) {
        row(Res.string.label_type, ipe.typeLabel())
        pair(Res.string.label_oid, ipe.entry.oid, Res.string.label_ptyp, ipe.entry.typ)
        row(Res.string.label_expiry_date, ipe.entry.expiryDate)
        // Add the fields for each IPE type here.
        when (ipe) {
            is IpeTyp2 -> {
                pair(Res.string.label_top_up_threshold, ipe.threshold, Res.string.label_top_up_amount, ipe.topUpAmount)
                pair(
                    Res.string.label_max_balance,
                    ipe.maxValue2,
                    Res.string.label_max_negative,
                    ipe.maximumNegativeAmount,
                )
            }
            is IpeTyp16 -> {
                row(Res.string.label_language, ipe.language)
                row(Res.string.label_entitlement_start, ipe.entitlementStartDate)
                row(Res.string.label_entitlement_expiry, ipe.entitlementExpiryDate)
                row(Res.string.label_dob, ipe.dateOfBirth?.localDate)
                row(Res.string.label_forename, ipe.forename?.value)
                row(Res.string.label_surname, ipe.surname?.value)
            }
            is IpeTyp23 -> {
                row(Res.string.label_origin, ipe.origin1?.toDisplayString())
                row(Res.string.label_destination, ipe.destination1?.toDisplayString())
            }
            is IpeData.UnparsedIpeData -> {
                row(Res.string.label_not_parsed, ipe.reason.name)
                row(Res.string.label_data, ipe.payload.toHexString(), wrap = true)
            }
            is IpeData.Failure -> {
                row(Res.string.label_failure, ipe.reason.name)
                row(Res.string.label_detail, ipe.detail, wrap = true)
            }
            else -> {}
        }
    }
}

private fun InfoRowScope.ticketRows(record: TransientTicketRecord) {
    when (record) {
        is TransientTicketRecord.Parsed -> {
            row(Res.string.label_transaction_type, record.transactionType)
            row(Res.string.label_date, record.dateTimeStamp)
            record.origin?.let { row(Res.string.label_from, it.data.toDisplayString()) }
            record.destination?.let { row(Res.string.label_to, it.data.toDisplayString()) }
            record.amountPaid?.let {
                pair(Res.string.label_amount_paid, it.amount, Res.string.label_method, it.methodOfPayment)
            }
        }
        is TransientTicketRecord.Unparsed -> {
            row(Res.string.label_not_parsed, record.reason.name)
            row(Res.string.label_data, record.payload.toHexString(), wrap = true)
        }
    }
}

private fun InfoRowScope.valueRecordRows(record: ValueRecord) {
    when (record) {
        is ParsedValueRecord -> {
            pair(
                Res.string.label_transaction_type,
                record.transactionType,
                Res.string.label_action,
                record.actionSequenceNumber,
            )
            row(Res.string.label_date, record.dateTimeStamp)
        }
        is ValueRecord.UnparsedValueRecord -> {
            row(Res.string.label_data, record.data.toHexString(), wrap = true)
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

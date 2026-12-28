package io.github.stuartyboarder.kardworkbench.app.common.card

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import io.github.stuartyboarder.kardworkbench.app.common.PrimaryButton
import io.github.stuartyboarder.kardworkbench.app.common.dialog.DetailsPanel
import io.github.stuartyboarder.kardworkbench.itso.api.TransientTicketRecord
import kotlinx.io.bytestring.toHexString

@Composable
internal fun TransientTicketDialog(
    ticket: TransientTicketRecord,
    onDismiss: () -> Unit,
) {
    DetailsPanel(
        onDismiss = onDismiss,
        actions = { PrimaryButton("Close", onClick = onDismiss) },
    ) {
        SelectionContainer {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DetailsSection("Transient Ticket") {
                    when (ticket) {
                        is TransientTicketRecord.Parsed -> {
                            ticketRows(ticket)
                        }
                        is TransientTicketRecord.Unparsed -> {
                            row("Not parsed", ticket.reason.name)
                            row("Data", ticket.payload.toHexString(), wrap = true)
                        }
                    }
                }
            }
        }
    }
}

private fun InfoRowScope.ticketRows(ticket: TransientTicketRecord.Parsed) {
    row("Transaction Type", ticket.transactionType.toString())
    row("Date", ticket.dateTimeStamp.toString())
    ticket.origin?.let { row("From", it.location.toDisplayString()) }
    ticket.destination?.let { row("To", it.location.toDisplayString()) }
    ticket.routingCode?.let { row("Via", it.location.toDisplayString()) }
    ticket.amountPaid?.let {
        pair("Amount Paid", it.amount.toString(), "Method", it.methodOfPayment.toString())
    }
    ticket.ipePointer?.let { row("Directory Entry", it.toString()) }
    ticket.iin?.let { row("IIN", it) }
    row("ISAM ID", ticket.instanceId.isamId)
}

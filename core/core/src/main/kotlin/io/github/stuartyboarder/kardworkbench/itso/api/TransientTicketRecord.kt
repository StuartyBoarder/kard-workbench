@file:UseSerializers(ByteStringHexSerializer::class)

package io.github.stuartyboarder.kardworkbench.itso.api

import kotlinx.io.bytestring.ByteString
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers

// ITSO TS 1000-5:2025-03, clause 3, Tables 59 to 66: one record of the cyclic log. A record is
// stored as an Orphan IPE Data Group, so its InstanceID and seal follow the data group.
@Serializable
sealed interface TransientTicketRecord {
    /**
     * A decoded record. A group is null when its TTBitMap2 bit is clear. [userDefined] is every
     * byte left in the data group, so it includes any padding.
     */
    @Serializable
    data class Parsed(
        // TTLength, TTBitMap1 and TTFormatRevision share the IPE header layout.
        val header: IpeHeader,
        val bitMap: Int,
        val transactionType: TransactionType,
        val dateTimeStamp: ItsoDateTime,
        val amountPaid: TransientTicketAmountPaid? = null,
        val destination: Loc2? = null,
        // Directory entry of the product used.
        val ipePointer: Int? = null,
        val origin: Loc2? = null,
        val routingCode: Loc2? = null,
        val iin: String? = null,
        val candidateIpes: CandidateIpes? = null,
        val entry: TransientTicketEntry? = null,
        val entryOperator: TransientTicketEntryOperator? = null,
        val userDefined: ByteString? = null,
        val instanceId: TransientTicketInstanceId,
        val seal: String,
    ) : TransientTicketRecord

    @Serializable
    data class Unparsed(
        val payload: ByteString,
        val reason: TransientTicketRecordFailureReason,
    ) : TransientTicketRecord
}

enum class TransientTicketRecordFailureReason {
    UnsupportedFormatRevision,
    MalformedData,
}

// The two flags are null in format revision 1, which leaves their bits RFU.
@Serializable
data class TransientTicketAmountPaid(
    val methodOfPayment: PaymentMethod,
    val amount: Amount,
    val noFareCharged: Boolean,
    val vatSalesTax: Percentage,
    val companionTravelled: Boolean? = null,
    val returnTicket: Boolean? = null,
)

// Format revisions 3 and 4: the directory entries considered for the journey, with unused
// (zero) pointers removed.
@Serializable
data class CandidateIpes(
    val ipePointers: List<Int>,
    val invalidTravel: Boolean,
    val inspected: Boolean,
)

// Format revision 4: the check in record that this journey started with.
@Serializable
data class TransientTicketEntry(
    val isamId: String,
    val isamSequenceNumber: Int,
    val dateTimeStamp: ItsoDateTime,
)

@Serializable
data class TransientTicketEntryOperator(
    val oid: Int,
    val iinIndex: Int,
)

@Serializable
data class TransientTicketInstanceId(
    val keyIdentifier: Int,
    val shellIterationNumber: Int,
    val isamId: String,
    val isamSequenceNumber: Int,
)

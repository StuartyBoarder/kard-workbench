@file:UseSerializers(ByteStringHexSerializer::class)

package io.github.stuartyboarder.kardworkbench.itso.api

import kotlinx.io.bytestring.ByteString
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers

// ITSO TS 1000-2:2025-03, clause 5.1.5.2, Tables 9 and 10: an IPE is reached through the
// Sector Chain Table; Table 9 codes the directory entry carried here and Table 10 codes its dataset.
@Serializable
sealed interface IpeData {
    val entryIndex: Int
    val entry: ItsoDirectoryEntry.Ipe

    @Serializable
    data class UnparsedIpeData(
        override val entryIndex: Int,
        override val entry: ItsoDirectoryEntry.Ipe,
        val payload: ByteString,
        val reason: IpeParseFailureReason,
    ) : IpeData

    @Serializable
    data class Failure(
        override val entryIndex: Int,
        override val entry: ItsoDirectoryEntry.Ipe,
        val reason: IpeFailureReason,
        val detail: String,
    ) : IpeData
}

@Serializable
sealed interface ValueRecordDataGroup {
    @Serializable
    data class Parsed(
        val header: ValueGroupHeader,
        val valueRecords: List<ValueRecord>,
    ) : ValueRecordDataGroup

    @Serializable
    data class Unparsed(
        val payload: ByteString,
        val reason: ValueRecordParseFailureReason,
    ) : ValueRecordDataGroup
}

enum class ValueRecordParseFailureReason {
    MalformedData,
}

@Serializable
sealed interface ValueRecord {
    @Serializable
    data class UnparsedValueRecord(
        val data: ByteString,
    ) : ValueRecord
}

enum class IpeFailureReason {
    MissingTableEntry,
    OutOfRangeSector,
    Cycle,
}

enum class IpeParseFailureReason {
    UnsupportedTyp,
    MalformedData,
}

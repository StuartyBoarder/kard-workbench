package io.github.stuartyboarder.kardworkbench.itso.api

import kotlinx.io.bytestring.ByteString

// ITSO TS 1000-2:2025-03, clause 5.1.5.2, Tables 9 and 10: an IPE is reached through the
// Sector Chain Table; Table 9 codes the directory entry carried here and Table 10 codes its dataset.
sealed interface ItsoIpeData {
    val entryIndex: Int
    val entry: ItsoDirectoryEntry.Ipe

    data class UnparsedIpeData(
        override val entryIndex: Int,
        override val entry: ItsoDirectoryEntry.Ipe,
        val payload: ByteString,
        val reason: ItsoIpeParseFailureReason,
    ) : ItsoIpeData

    data class Failure(
        override val entryIndex: Int,
        override val entry: ItsoDirectoryEntry.Ipe,
        val reason: ItsoIpeFailureReason,
        val detail: String,
    ) : ItsoIpeData
}

enum class ItsoIpeFailureReason {
    MissingTableEntry,
    OutOfRangeSector,
    Cycle,
}

enum class ItsoIpeParseFailureReason {
    UnsupportedTyp,
    UnsupportedFormatRevision,
    InvalidLength,
    InvalidBitMap,
    MalformedData,
}

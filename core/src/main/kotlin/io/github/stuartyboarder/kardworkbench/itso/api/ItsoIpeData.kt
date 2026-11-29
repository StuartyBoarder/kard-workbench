package io.github.stuartyboarder.kardworkbench.itso.api

import kotlinx.io.bytestring.ByteString

// ITSO TS 1000-2:2025-03, clause 5.1.5.2, Tables 9 and 10: an IPE is reached through the
// Sector Chain Table; Table 9 codes the directory entry carried here and Table 10 codes its dataset.
data class ItsoIpeData(
    val entryIndex: Int,
    val entry: ItsoDirectoryEntry.Ipe,
    val payload: ByteString,
)

enum class ItsoIpeWarningReason {
    InvalidTableSize,
    MissingTableEntry,
    OutOfRangeSector,
    ReservedSector,
    ErasedSector,
    TruncatedSector,
    DuplicateSector,
    Cycle,
    LengthMismatch,
}

data class ItsoIpeWarning(
    val entryIndex: Int,
    val reason: ItsoIpeWarningReason,
    val detail: String,
)

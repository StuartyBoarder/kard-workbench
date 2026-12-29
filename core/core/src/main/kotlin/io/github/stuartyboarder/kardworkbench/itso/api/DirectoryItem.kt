package io.github.stuartyboarder.kardworkbench.itso.api

import kotlinx.serialization.Serializable

// Something read from the card that a directory entry points to.
@Serializable
sealed interface DirectoryItem {
    val entryIndex: Int
    val entry: DirectoryEntry
}

// The cyclic log (ITSO TS 1000-2:2025-03, clause 2.4.8). Records are newest first, with unparsed
// ones last.
@Serializable
data class TransientTicketLog(
    override val entryIndex: Int,
    override val entry: DirectoryEntry.Log,
    val records: List<TransientTicketRecord>,
) : DirectoryItem

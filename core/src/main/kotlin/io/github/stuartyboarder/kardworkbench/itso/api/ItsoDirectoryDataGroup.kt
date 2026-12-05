package io.github.stuartyboarder.kardworkbench.itso.api

import kotlinx.serialization.Serializable

// ITSO TS 1000-2:2025-03, Tables 5, 8 and 9: Directory Dataset, InstanceID and Entries.
@Serializable
sealed interface ItsoDirectoryEntry {
    @Serializable
    data class Ipe(
        val oidExtensionFlag: Boolean,
        val oid: Int,
        val typ: Int,
        val ptyp: Int,
        val valueGroupPresent: Boolean,
        val iinInIpeDataset: Boolean,
        val expiryDate: ItsoDate,
    ) : ItsoDirectoryEntry

    @Serializable
    data class Log(
        val pointerFlag: Boolean,
        val pointer: Int,
        val entryExitIndicator: Int,
        val dateTimeStamp: ItsoDateTime,
        val recordOffset: Int,
        // PTLBM: six-bit passback time in minutes (TS 1000-2 Table 16, TS 1000-5), not a DATE/DTS.
        val passbackTime: Int,
    ) : ItsoDirectoryEntry

    @Serializable
    data object Empty : ItsoDirectoryEntry
}

@Serializable
data class DirectoryInstanceId(
    val keyIdentifier: Int,
    val shellIterationNumber: Int,
    val isamId: String,
)

@Serializable
data class ItsoDirectoryDataGroup(
    val directoryLength: Int,
    val directoryBitMap: Int,
    val shellBlocked: Boolean,
    val directoryFormatRevision: Int,
    val entries: List<ItsoDirectoryEntry>,
    val sectorChainTable: List<Int>,
    val sequenceNumber: Int,
    val instanceId: DirectoryInstanceId,
    val seal: String,
)

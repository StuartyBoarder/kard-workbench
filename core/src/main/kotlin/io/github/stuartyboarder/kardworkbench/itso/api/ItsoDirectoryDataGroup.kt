package io.github.stuartyboarder.kardworkbench.itso.api

// ITSO TS 1000-2:2025-03, Tables 5, 8 and 9: Directory Dataset, InstanceID and Entries.
sealed interface ItsoDirectoryEntry {
    data class Ipe(
        val oidExtensionFlag: Boolean,
        val oid: Int,
        val type: Int,
        val subType: Int,
        val valueGroupPresent: Boolean,
        val iinInIpeDataset: Boolean,
        val expiryDate: String,
    ) : ItsoDirectoryEntry

    data class Log(
        val pointerFlag: Boolean,
        val pointer: Int,
        val entryExitIndicator: Int,
        val dateTimeStamp: String,
        val recordOffset: Int,
        val passbackTime: Int,
    ) : ItsoDirectoryEntry

    data object Empty : ItsoDirectoryEntry
}

data class DirectoryInstanceId(
    val keyIdentifier: Int,
    val shellIterationNumber: Int,
    val isamId: String,
)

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

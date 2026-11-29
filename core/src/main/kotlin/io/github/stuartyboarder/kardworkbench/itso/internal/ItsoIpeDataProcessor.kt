package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDirectoryDataGroup
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDirectoryEntry
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoIpeData
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoIpeFailureReason
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoShellEnvironmentDataGroup
import kotlinx.io.bytestring.ByteString

// ITSO TS 1000-2:2025-03, Tables 5 and 7 and clauses 5.1.5 to 5.1.5.3: the Sector Chain
// Table (SCT) in the Directory Dataset has Ψ-bit entries; SCT(i) links sector i to the next
// sector. A self-link, S-2 (blocked) or S-1 (used) ends the chain; SCT(i) = 0 means free.
// Table 10 defines the IPE Dataset bytes carried by the chained sectors.
private const val RESERVED_SECTORS = 3
private const val SHELL_SECTOR = 0
private const val DIRECTORY_COPY_A_OFFSET = 2
private const val DIRECTORY_COPY_B_OFFSET = 1

internal fun assembleIpeData(
    shellEnvironment: ItsoShellEnvironmentDataGroup,
    directory: ItsoDirectoryDataGroup,
    sectors: List<ByteString>,
    logWarning: (String) -> Unit = {},
): List<ItsoIpeData> {
    val ipes = mutableListOf<ItsoIpeData>()

    fun failure(
        entryIndex: Int,
        entry: ItsoDirectoryEntry.Ipe,
        reason: ItsoIpeFailureReason,
        detail: String,
    ): ItsoIpeData.Failure {
        logWarning("ITSO IPE entry $entryIndex: $detail")
        return ItsoIpeData.Failure(entryIndex, entry, reason, detail)
    }

    val dataSectorCount = shellEnvironment.sectorCount - RESERVED_SECTORS
    require(shellEnvironment.sectorCount > RESERVED_SECTORS) { "no data sectors" }
    require(shellEnvironment.sectorSize > 0) { "invalid sector size" }
    require(sectors.size == shellEnvironment.sectorCount) {
        "shell has ${sectors.size} sectors"
    }
    val expectedTableBytes =
        (dataSectorCount * sectorBitsRequired(shellEnvironment.sectorCount) + 7) / 8
    require(shellEnvironment.sectorChainTableSize == expectedTableBytes) {
        "table size ${shellEnvironment.sectorChainTableSize}, expected $expectedTableBytes"
    }
    require(directory.sectorChainTable.size == dataSectorCount) {
        "table has ${directory.sectorChainTable.size} entries, expected $dataSectorCount"
    }

    val directoryCopyA = shellEnvironment.sectorCount - DIRECTORY_COPY_A_OFFSET
    val directoryCopyB = shellEnvironment.sectorCount - DIRECTORY_COPY_B_OFFSET
    val claimedSectors = mutableSetOf<Int>()

    fun sectorFailure(sectorNumber: Int): ItsoIpeFailureReason? =
        when {
            sectorNumber == SHELL_SECTOR ||
                sectorNumber == directoryCopyA ||
                sectorNumber == directoryCopyB -> ItsoIpeFailureReason.ReservedSector
            sectorNumber !in 1..dataSectorCount -> ItsoIpeFailureReason.OutOfRangeSector
            else -> null
        }

    directory.entries.forEachIndexed { entryIndex, entry ->
        if (entry !is ItsoDirectoryEntry.Ipe) return@forEachIndexed

        val startSector = entryIndex + 1
        if (startSector > dataSectorCount || startSector > directory.sectorChainTable.size) {
            ipes.add(
                failure(
                    entryIndex,
                    entry,
                    ItsoIpeFailureReason.MissingTableEntry,
                    "no SCT entry for sector $startSector",
                ),
            )
            return@forEachIndexed
        }

        var sectorNumber = startSector
        val visited = mutableSetOf<Int>()
        val chainSectors = mutableSetOf<Int>()
        val payload = mutableListOf<Byte>()
        var chainEnded = false

        while (!chainEnded) {
            val reason = sectorFailure(sectorNumber)
            if (reason != null) {
                ipes.add(failure(entryIndex, entry, reason, "invalid sector $sectorNumber"))
                return@forEachIndexed
            }
            if (sectorNumber in visited) {
                ipes.add(
                    failure(entryIndex, entry, ItsoIpeFailureReason.Cycle, "sector $sectorNumber revisited"),
                )
                return@forEachIndexed
            }
            if (sectorNumber in claimedSectors) {
                ipes.add(
                    failure(
                        entryIndex,
                        entry,
                        ItsoIpeFailureReason.DuplicateSector,
                        "sector $sectorNumber reused",
                    ),
                )
                return@forEachIndexed
            }
            if (chainSectors.size >= dataSectorCount) {
                ipes.add(
                    failure(
                        entryIndex,
                        entry,
                        ItsoIpeFailureReason.LengthMismatch,
                        "chain exceeds $dataSectorCount sectors",
                    ),
                )
                return@forEachIndexed
            }

            visited.add(sectorNumber)
            chainSectors.add(sectorNumber)
            val content = sectors[sectorNumber]
            if (content.size != shellEnvironment.sectorSize) {
                ipes.add(
                    failure(
                        entryIndex,
                        entry,
                        ItsoIpeFailureReason.TruncatedSector,
                        "sector $sectorNumber has ${content.size} bytes",
                    ),
                )
                return@forEachIndexed
            }
            if ((0 until content.size).all { content[it] == 0xFF.toByte() }) {
                ipes.add(
                    failure(
                        entryIndex,
                        entry,
                        ItsoIpeFailureReason.ErasedSector,
                        "sector $sectorNumber is erased",
                    ),
                )
                return@forEachIndexed
            }
            payload.addAll((0 until content.size).map { content[it] })

            val link = directory.sectorChainTable[sectorNumber - 1]
            when {
                link == sectorNumber ||
                    link == directoryCopyA ||
                    link == directoryCopyB -> {
                    chainEnded = true
                }
                link == SHELL_SECTOR -> {
                    ipes.add(
                        failure(
                            entryIndex,
                            entry,
                            ItsoIpeFailureReason.ReservedSector,
                            "SCT($sectorNumber) = 0",
                        ),
                    )
                    return@forEachIndexed
                }
                link !in 1..dataSectorCount -> {
                    ipes.add(
                        failure(
                            entryIndex,
                            entry,
                            ItsoIpeFailureReason.OutOfRangeSector,
                            "invalid sector $link",
                        ),
                    )
                    return@forEachIndexed
                }
                link in visited -> {
                    ipes.add(
                        failure(entryIndex, entry, ItsoIpeFailureReason.Cycle, "sector $link revisited"),
                    )
                    return@forEachIndexed
                }
                link in claimedSectors -> {
                    ipes.add(
                        failure(
                            entryIndex,
                            entry,
                            ItsoIpeFailureReason.DuplicateSector,
                            "sector $link reused",
                        ),
                    )
                    return@forEachIndexed
                }
                else -> {
                    sectorNumber = link
                }
            }
        }

        claimedSectors.addAll(chainSectors)
        ipes.add(
            ItsoIpeData.Success(
                entryIndex = entryIndex,
                entry = entry,
                payload = ByteString(payload.toByteArray()),
            ),
        )
    }

    return ipes
}

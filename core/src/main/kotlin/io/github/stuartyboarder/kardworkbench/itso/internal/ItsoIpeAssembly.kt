package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDirectoryDataGroup
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDirectoryEntry
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoIpeData
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoIpeWarning
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoIpeWarningReason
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

internal data class ItsoIpeAssembly(
    val ipes: List<ItsoIpeData>,
    val warnings: List<ItsoIpeWarning>,
)

internal fun assembleIpeData(
    shellEnvironment: ItsoShellEnvironmentDataGroup,
    directory: ItsoDirectoryDataGroup,
    sectors: List<ByteString>,
    logWarning: (String) -> Unit = {},
): ItsoIpeAssembly {
    val warnings = mutableListOf<ItsoIpeWarning>()

    fun warn(
        entryIndex: Int,
        reason: ItsoIpeWarningReason,
        detail: String,
    ) {
        warnings.add(ItsoIpeWarning(entryIndex, reason, detail))
        logWarning("ITSO IPE entry $entryIndex: $detail")
    }

    val dataSectorCount = shellEnvironment.sectorCount - RESERVED_SECTORS
    val expectedTableBytes =
        if (shellEnvironment.sectorCount > RESERVED_SECTORS) {
            (dataSectorCount * sectorBitsRequired(shellEnvironment.sectorCount) + 7) / 8
        } else {
            -1
        }
    when {
        shellEnvironment.sectorCount <= RESERVED_SECTORS -> {
            warn(-1, ItsoIpeWarningReason.InvalidTableSize, "no data sectors")
            return ItsoIpeAssembly(emptyList(), warnings)
        }
        shellEnvironment.sectorSize <= 0 -> {
            warn(-1, ItsoIpeWarningReason.LengthMismatch, "invalid sector size")
            return ItsoIpeAssembly(emptyList(), warnings)
        }
        sectors.size != shellEnvironment.sectorCount -> {
            warn(-1, ItsoIpeWarningReason.LengthMismatch, "shell has ${sectors.size} sectors")
            return ItsoIpeAssembly(emptyList(), warnings)
        }
        shellEnvironment.sectorChainTableSize != expectedTableBytes -> {
            warn(
                -1,
                ItsoIpeWarningReason.InvalidTableSize,
                "table size ${shellEnvironment.sectorChainTableSize}, expected $expectedTableBytes",
            )
            return ItsoIpeAssembly(emptyList(), warnings)
        }
        directory.sectorChainTable.size != dataSectorCount -> {
            warn(
                -1,
                ItsoIpeWarningReason.InvalidTableSize,
                "table has ${directory.sectorChainTable.size} entries, expected $dataSectorCount",
            )
            return ItsoIpeAssembly(emptyList(), warnings)
        }
    }

    val directoryCopyA = shellEnvironment.sectorCount - DIRECTORY_COPY_A_OFFSET
    val directoryCopyB = shellEnvironment.sectorCount - DIRECTORY_COPY_B_OFFSET
    val claimedSectors = mutableSetOf<Int>()
    val ipes = mutableListOf<ItsoIpeData>()

    fun sectorFailure(sectorNumber: Int): ItsoIpeWarningReason? =
        when {
            sectorNumber == SHELL_SECTOR ||
                sectorNumber == directoryCopyA ||
                sectorNumber == directoryCopyB -> ItsoIpeWarningReason.ReservedSector
            sectorNumber !in 1..dataSectorCount -> ItsoIpeWarningReason.OutOfRangeSector
            else -> null
        }

    directory.entries.forEachIndexed { entryIndex, entry ->
        if (entry !is ItsoDirectoryEntry.Ipe) return@forEachIndexed

        val startSector = entryIndex + 1
        if (startSector > dataSectorCount || startSector > directory.sectorChainTable.size) {
            warn(entryIndex, ItsoIpeWarningReason.MissingTableEntry, "no SCT entry for sector $startSector")
            return@forEachIndexed
        }

        var sectorNumber = startSector
        val visited = mutableSetOf<Int>()
        val chainSectors = mutableSetOf<Int>()
        val payload = mutableListOf<Byte>()
        var chainEnded = false

        while (!chainEnded) {
            val failure = sectorFailure(sectorNumber)
            if (failure != null) {
                warn(entryIndex, failure, "invalid sector $sectorNumber")
                return@forEachIndexed
            }
            if (sectorNumber in visited) {
                warn(entryIndex, ItsoIpeWarningReason.Cycle, "sector $sectorNumber revisited")
                return@forEachIndexed
            }
            if (sectorNumber in claimedSectors) {
                warn(entryIndex, ItsoIpeWarningReason.DuplicateSector, "sector $sectorNumber reused")
                return@forEachIndexed
            }
            if (chainSectors.size >= dataSectorCount) {
                warn(
                    entryIndex,
                    ItsoIpeWarningReason.LengthMismatch,
                    "chain exceeds $dataSectorCount sectors",
                )
                return@forEachIndexed
            }

            visited.add(sectorNumber)
            chainSectors.add(sectorNumber)
            val content = sectors[sectorNumber]
            if (content.size != shellEnvironment.sectorSize) {
                warn(
                    entryIndex,
                    ItsoIpeWarningReason.TruncatedSector,
                    "sector $sectorNumber has ${content.size} bytes",
                )
                return@forEachIndexed
            }
            if ((0 until content.size).all { content[it] == 0xFF.toByte() }) {
                warn(entryIndex, ItsoIpeWarningReason.ErasedSector, "sector $sectorNumber is erased")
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
                    warn(entryIndex, ItsoIpeWarningReason.ReservedSector, "SCT($sectorNumber) = 0")
                    return@forEachIndexed
                }
                link !in 1..dataSectorCount -> {
                    warn(entryIndex, ItsoIpeWarningReason.OutOfRangeSector, "invalid sector $link")
                    return@forEachIndexed
                }
                link in visited -> {
                    warn(entryIndex, ItsoIpeWarningReason.Cycle, "sector $link revisited")
                    return@forEachIndexed
                }
                link in claimedSectors -> {
                    warn(entryIndex, ItsoIpeWarningReason.DuplicateSector, "sector $link reused")
                    return@forEachIndexed
                }
                else -> {
                    sectorNumber = link
                }
            }
        }

        claimedSectors.addAll(chainSectors)
        ipes.add(
            ItsoIpeData(
                entryIndex = entryIndex,
                entry = entry,
                payload = ByteString(payload.toByteArray()),
            ),
        )
    }

    return ItsoIpeAssembly(ipes, warnings)
}

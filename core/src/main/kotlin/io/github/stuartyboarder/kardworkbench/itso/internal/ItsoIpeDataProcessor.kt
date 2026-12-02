package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.oshai.kotlinlogging.KotlinLogging
import io.github.stuartyboarder.kardworkbench.itso.api.IpeData
import io.github.stuartyboarder.kardworkbench.itso.api.IpeFailureReason
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDirectoryDataGroup
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDirectoryEntry
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoShellEnvironmentDataGroup
import io.github.stuartyboarder.kardworkbench.util.BitReader
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.ByteStringBuilder
import kotlinx.io.bytestring.append

// ITSO TS 1000-2:2025-03, Tables 5 and 7 and clauses 5.1.5 to 5.1.5.3: the Sector Chain
// Table (SCT) in the Directory Dataset has Ψ-bit entries; SCT(i) links sector i to the next
// sector. A self-link, S-2 (blocked), S-1 (used) or 0 (free) ends the chain; SCT(i) = 0 at a
// directory entry's start sector means there is no IPE data for that entry.
// Table 10 defines the IPE Dataset bytes carried by the chained sectors.
private const val RESERVED_SECTORS = 3
private const val FREE_SECTOR_MARKER = 0
private const val BLOCKED_END_MARKER_OFFSET = 2
private const val USED_END_MARKER_OFFSET = 1

private val logger = KotlinLogging.logger {}

internal fun assembleIpeData(
    shellEnvironment: ItsoShellEnvironmentDataGroup,
    directory: ItsoDirectoryDataGroup,
    sectors: List<ByteString>,
): List<IpeData> {
    val ipes = mutableListOf<IpeData>()

    fun failure(
        entryIndex: Int,
        entry: ItsoDirectoryEntry.Ipe,
        reason: IpeFailureReason,
        detail: String,
    ): IpeData.Failure {
        logger.warn { "ITSO IPE entry $entryIndex: $detail" }
        return IpeData.Failure(entryIndex, entry, reason, detail)
    }

    val dataSectorCount = shellEnvironment.sectorCount - RESERVED_SECTORS

    val blockedEndMarker = shellEnvironment.sectorCount - BLOCKED_END_MARKER_OFFSET
    val usedEndMarker = shellEnvironment.sectorCount - USED_END_MARKER_OFFSET

    directory.entries.forEachIndexed { entryIndex, entry ->
        if (entry !is ItsoDirectoryEntry.Ipe) return@forEachIndexed

        val startSector = entryIndex + 1
        if (startSector > dataSectorCount || startSector > directory.sectorChainTable.size) {
            ipes.add(
                failure(
                    entryIndex,
                    entry,
                    IpeFailureReason.MissingTableEntry,
                    "no SCT entry for sector $startSector",
                ),
            )
            return@forEachIndexed
        }
        if (directory.sectorChainTable[startSector - 1] == FREE_SECTOR_MARKER) {
            return@forEachIndexed
        }

        var sectorNumber = startSector
        val visited = mutableSetOf<Int>()
        val ipeSectors = mutableListOf<ByteString>()
        var chainEnded = false

        while (!chainEnded) {
            if (sectorNumber !in 1..dataSectorCount) {
                ipes.add(
                    failure(
                        entryIndex,
                        entry,
                        IpeFailureReason.OutOfRangeSector,
                        "invalid sector $sectorNumber",
                    ),
                )
                return@forEachIndexed
            }
            if (sectorNumber in visited) {
                ipes.add(
                    failure(entryIndex, entry, IpeFailureReason.Cycle, "sector $sectorNumber revisited"),
                )
                return@forEachIndexed
            }
            visited.add(sectorNumber)
            ipeSectors.add(sectors[sectorNumber])

            when (val link = directory.sectorChainTable[sectorNumber - 1]) {
                sectorNumber, FREE_SECTOR_MARKER, blockedEndMarker, usedEndMarker -> {
                    chainEnded = true
                }
                !in 1..dataSectorCount -> {
                    ipes.add(
                        failure(
                            entryIndex,
                            entry,
                            IpeFailureReason.OutOfRangeSector,
                            "invalid sector $link",
                        ),
                    )
                    return@forEachIndexed
                }
                in visited -> {
                    ipes.add(
                        failure(entryIndex, entry, IpeFailureReason.Cycle, "sector $link revisited"),
                    )
                    return@forEachIndexed
                }
                else -> {
                    sectorNumber = link
                }
            }
        }

        val ipeDataGroups = combineIpeSectors(ipeSectors)
        ipes.add(parseIpeData(entryIndex, entry, ipeDataGroups[0]))
    }

    return ipes
}

internal const val IPE_TRAILER_BYTES = 16

internal fun combineIpeSectors(ipeSectors: List<ByteString>): List<ByteString> =
    buildList {
        val iterator = ipeSectors.iterator()
        while (iterator.hasNext()) {
            var block = iterator.next()
            val ipeLength = BitReader(block).readIpeHeader().byteLength + IPE_TRAILER_BYTES

            val buffer = ByteStringBuilder()
            buffer.append(block)
            while (buffer.size < ipeLength && iterator.hasNext()) {
                block = iterator.next()
                buffer.append(block)
            }

            if (buffer.size >= ipeLength) {
                add(buffer.toByteString().substring(0, ipeLength))
            } else {
                logger.warn { "Incomplete IPE data group: got ${buffer.size} of $ipeLength bytes" }
                throw IllegalStateException("Incomplete IPE data group: got ${buffer.size} of $ipeLength bytes")
            }
        }
    }

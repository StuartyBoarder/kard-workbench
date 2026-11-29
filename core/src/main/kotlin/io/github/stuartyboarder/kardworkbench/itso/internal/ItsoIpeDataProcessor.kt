package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDirectoryDataGroup
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDirectoryEntry
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoIpeData
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoIpeFailureReason
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoShellEnvironmentDataGroup
import kotlinx.io.bytestring.ByteString

// ITSO TS 1000-2:2025-03, Tables 5 and 7 and clauses 5.1.5 to 5.1.5.3: the Sector Chain
// Table (SCT) in the Directory Dataset has Ψ-bit entries; SCT(i) links sector i to the next
// sector. A self-link, S-2 (blocked), S-1 (used) or 0 (free) ends the chain; SCT(i) = 0 at a
// directory entry's start sector means there is no IPE data for that entry.
// Table 10 defines the IPE Dataset bytes carried by the chained sectors.
private const val RESERVED_SECTORS = 3
private const val FREE_SECTOR_MARKER = 0
private const val BLOCKED_END_MARKER_OFFSET = 2
private const val USED_END_MARKER_OFFSET = 1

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
                    ItsoIpeFailureReason.MissingTableEntry,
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
        val payload = mutableListOf<Byte>()
        var chainEnded = false

        while (!chainEnded) {
            if (sectorNumber !in 1..dataSectorCount) {
                ipes.add(
                    failure(
                        entryIndex,
                        entry,
                        ItsoIpeFailureReason.OutOfRangeSector,
                        "invalid sector $sectorNumber",
                    ),
                )
                return@forEachIndexed
            }
            if (sectorNumber in visited) {
                ipes.add(
                    failure(entryIndex, entry, ItsoIpeFailureReason.Cycle, "sector $sectorNumber revisited"),
                )
                return@forEachIndexed
            }
            visited.add(sectorNumber)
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
                    link == FREE_SECTOR_MARKER ||
                    link == blockedEndMarker ||
                    link == usedEndMarker -> {
                    chainEnded = true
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
                else -> {
                    sectorNumber = link
                }
            }
        }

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

package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.itso.api.IpeData
import io.github.stuartyboarder.kardworkbench.itso.api.IpeFailureReason
import io.github.stuartyboarder.kardworkbench.itso.api.IpeParseFailureReason
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDirectoryDataGroup
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDirectoryEntry
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoShellEnvironmentDataGroup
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

internal fun assembleIpeData(
    shellEnvironment: ItsoShellEnvironmentDataGroup,
    directory: ItsoDirectoryDataGroup,
    sectors: List<ByteString>,
    logWarning: (String) -> Unit = {},
): List<IpeData> {
    val ipes = mutableListOf<IpeData>()

    fun failure(
        entryIndex: Int,
        entry: ItsoDirectoryEntry.Ipe,
        reason: IpeFailureReason,
        detail: String,
    ): IpeData.Failure {
        logWarning("ITSO IPE entry $entryIndex: $detail")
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
        val payload = ByteStringBuilder()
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
            val content = sectors[sectorNumber]
            payload.append(content)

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

        ipes.add(parseIpeData(entryIndex, entry, payload.toByteString(), logWarning))
    }

    return ipes
}

// TYP 14 and TYP 16 have typed parsers; every other TYP keeps its raw payload. A typed IPE that
// cannot be parsed is also returned as unparsed data so callers still see the original bytes.
internal fun parseIpeData(
    entryIndex: Int,
    entry: ItsoDirectoryEntry.Ipe,
    payload: ByteString,
    logWarning: (String) -> Unit,
): IpeData =
    when (entry.type) {
        16 -> {
            when (val parsed = parseItsoIpeTyp16(entryIndex, entry, payload)) {
                is IpeTyp16ParseResult.Success -> {
                    parsed.ipe
                }
                is IpeTyp16ParseResult.Failure -> {
                    unparsedTypedIpe(entryIndex, entry, payload, logWarning, 16, parsed.reason, parsed.detail)
                }
            }
        }
        else -> {
            IpeData.UnparsedIpeData(
                entryIndex = entryIndex,
                entry = entry,
                payload = payload,
                reason = IpeParseFailureReason.UnsupportedTyp,
            )
        }
    }

private fun unparsedTypedIpe(
    entryIndex: Int,
    entry: ItsoDirectoryEntry.Ipe,
    payload: ByteString,
    logWarning: (String) -> Unit,
    typ: Int,
    reason: IpeParseFailureReason,
    detail: String,
): IpeData {
    logWarning("TYP $typ IPE $entryIndex was not parsed: $detail")
    return IpeData.UnparsedIpeData(
        entryIndex = entryIndex,
        entry = entry,
        payload = payload,
        reason = reason,
    )
}

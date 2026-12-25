package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.oshai.kotlinlogging.KotlinLogging
import io.github.stuartyboarder.kardworkbench.itso.api.DirectoryDataGroup
import io.github.stuartyboarder.kardworkbench.itso.api.DirectoryEntry
import io.github.stuartyboarder.kardworkbench.itso.api.IpeData
import io.github.stuartyboarder.kardworkbench.itso.api.IpeFailureReason
import io.github.stuartyboarder.kardworkbench.itso.api.ShellEnvironmentDataGroup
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

internal sealed interface IpeSectorChain {
    data class Valid(
        val entryIndex: Int,
        val entry: DirectoryEntry.Ipe,
        val sectorNumbers: List<Int>,
    ) : IpeSectorChain

    data class Invalid(
        val failure: IpeData.Failure,
    ) : IpeSectorChain
}

internal interface IpeDataProcessor {
    fun ipeSectorChains(
        group: DirectoryDataGroup,
        shellEnvironment: ShellEnvironmentDataGroup,
    ): List<IpeSectorChain>

    fun assembleIpeData(
        chains: List<IpeSectorChain>,
        sectors: Map<Int, ByteString>,
    ): List<IpeData>
}

internal class IpeDataProcessorAdapter : IpeDataProcessor {
    override fun ipeSectorChains(
        group: DirectoryDataGroup,
        shellEnvironment: ShellEnvironmentDataGroup,
    ): List<IpeSectorChain> {
        val dataSectorCount = shellEnvironment.sectorCount - RESERVED_SECTORS
        val blockedEndMarker = shellEnvironment.sectorCount - BLOCKED_END_MARKER_OFFSET
        val usedEndMarker = shellEnvironment.sectorCount - USED_END_MARKER_OFFSET

        fun failure(
            entryIndex: Int,
            entry: DirectoryEntry.Ipe,
            reason: IpeFailureReason,
            detail: String,
        ): IpeSectorChain.Invalid {
            logger.warn { "ITSO IPE entry $entryIndex: $detail" }
            return IpeSectorChain.Invalid(IpeData.Failure(entryIndex, entry, reason, detail))
        }

        return group.entries.flatMapIndexed { entryIndex, entry ->
            if (entry !is DirectoryEntry.Ipe) return@flatMapIndexed emptyList()

            val startSector = entryIndex + 1
            if (startSector > dataSectorCount || startSector > group.sectorChainTable.size) {
                return@flatMapIndexed listOf(
                    failure(
                        entryIndex,
                        entry,
                        IpeFailureReason.MissingTableEntry,
                        "no SCT entry for sector $startSector",
                    ),
                )
            }
            if (group.sectorChainTable[startSector - 1] == FREE_SECTOR_MARKER) {
                return@flatMapIndexed emptyList()
            }

            var sectorNumber = startSector
            val visited = mutableSetOf<Int>()
            val sectorNumbers = mutableListOf<Int>()
            while (true) {
                if (sectorNumber !in 1..dataSectorCount) {
                    return@flatMapIndexed listOf(
                        failure(
                            entryIndex,
                            entry,
                            IpeFailureReason.OutOfRangeSector,
                            "invalid sector $sectorNumber",
                        ),
                    )
                }
                if (sectorNumber in visited) {
                    return@flatMapIndexed listOf(
                        failure(
                            entryIndex,
                            entry,
                            IpeFailureReason.Cycle,
                            "sector $sectorNumber revisited",
                        ),
                    )
                }
                visited.add(sectorNumber)
                sectorNumbers.add(sectorNumber)

                when (val link = group.sectorChainTable[sectorNumber - 1]) {
                    sectorNumber, FREE_SECTOR_MARKER, blockedEndMarker, usedEndMarker -> {
                        break
                    }
                    !in 1..dataSectorCount -> {
                        return@flatMapIndexed listOf(
                            failure(
                                entryIndex,
                                entry,
                                IpeFailureReason.OutOfRangeSector,
                                "invalid sector $link",
                            ),
                        )
                    }
                    in visited -> {
                        return@flatMapIndexed listOf(
                            failure(
                                entryIndex,
                                entry,
                                IpeFailureReason.Cycle,
                                "sector $link revisited",
                            ),
                        )
                    }
                    else -> {
                        sectorNumber = link
                    }
                }
            }

            listOf(IpeSectorChain.Valid(entryIndex, entry, sectorNumbers))
        }
    }

    override fun assembleIpeData(
        chains: List<IpeSectorChain>,
        sectors: Map<Int, ByteString>,
    ): List<IpeData> =
        chains.map { chain ->
            when (chain) {
                is IpeSectorChain.Invalid -> {
                    chain.failure
                }
                is IpeSectorChain.Valid -> {
                    assembleIpeEntry(chain, chain.sectorNumbers.map(sectors::getValue))
                }
            }
        }

    // A bad chain only fails its own entry, so the shell, directory and other IPEs are still returned.
    private fun assembleIpeEntry(
        chain: IpeSectorChain.Valid,
        blocks: List<ByteString>,
    ): IpeData =
        when (val combined = blocks.combineIpeSectors()) {
            is CombinedIpeSectors.Complete -> {
                combined.dataGroups.parseIpeData(chain.entryIndex, chain.entry)
            }
            is CombinedIpeSectors.Invalid -> {
                logger.warn { "ITSO IPE entry ${chain.entryIndex}: ${combined.detail}" }
                IpeData.Failure(chain.entryIndex, chain.entry, combined.reason, combined.detail)
            }
        }
}

internal fun List<IpeSectorChain>.requiredSectorNumbers(): List<Int> =
    filterIsInstance<IpeSectorChain.Valid>()
        .flatMap { it.sectorNumbers }
        .distinct()

internal const val IPE_TRAILER_BYTES = 16

private const val IPE_HEADER_BYTES = 2

internal sealed interface CombinedIpeSectors {
    data class Complete(
        val dataGroups: List<ByteString>,
    ) : CombinedIpeSectors

    data class Invalid(
        val reason: IpeFailureReason,
        val detail: String,
    ) : CombinedIpeSectors
}

internal fun List<ByteString>.combineIpeSectors(): CombinedIpeSectors {
    val dataGroups = mutableListOf<ByteString>()
    val iterator = iterator()
    while (iterator.hasNext()) {
        var block = iterator.next()
        if (block.size < IPE_HEADER_BYTES) {
            return CombinedIpeSectors.Invalid(
                IpeFailureReason.MalformedData,
                "IPE header needs $IPE_HEADER_BYTES bytes, got ${block.size}",
            )
        }
        val ipeLength = BitReader(block).readIpeHeader().byteLength + IPE_TRAILER_BYTES

        val buffer = ByteStringBuilder()
        buffer.append(block)
        while (buffer.size < ipeLength && iterator.hasNext()) {
            block = iterator.next()
            buffer.append(block)
        }

        if (buffer.size < ipeLength) {
            return CombinedIpeSectors.Invalid(
                IpeFailureReason.IncompleteChain,
                "Incomplete IPE data group: got ${buffer.size} of $ipeLength bytes",
            )
        }
        dataGroups.add(buffer.toByteString().substring(0, ipeLength))
    }
    return CombinedIpeSectors.Complete(dataGroups)
}

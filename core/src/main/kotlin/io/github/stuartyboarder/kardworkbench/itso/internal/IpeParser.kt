package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.oshai.kotlinlogging.KotlinLogging
import io.github.stuartyboarder.kardworkbench.itso.api.IpeData
import io.github.stuartyboarder.kardworkbench.itso.api.IpeParseFailureReason
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDirectoryEntry
import kotlinx.io.bytestring.ByteString

private val logger = KotlinLogging.logger {}

// TYP 16 and TYP23 have typed parsers; every other TYP keeps its raw payload. A typed IPE that
// cannot be parsed is also returned as unparsed data so callers still see the original bytes.
internal fun parseIpeData(
    entryIndex: Int,
    entry: ItsoDirectoryEntry.Ipe,
    payload: ByteString,
): IpeData =
    runCatching {
        when (entry.type) {
            16 -> {
                parseIpeTyp16(entryIndex, entry, payload)
            }
            23 -> {
                parseIpeTyp23(entryIndex, entry, payload)
            }
            else -> {
                logger.warn { "Unknown IPE type: ${entry.type}" }
                IpeData.UnparsedIpeData(
                    entryIndex = entryIndex,
                    entry = entry,
                    payload = payload,
                    reason = IpeParseFailureReason.UnsupportedTyp,
                )
            }
        }
    }.getOrElse {
        logger.error { "Error parsing IpeData: $it" }
        IpeData.UnparsedIpeData(
            entryIndex = entryIndex,
            entry = entry,
            payload = payload,
            reason = IpeParseFailureReason.MalformedData,
        )
    }

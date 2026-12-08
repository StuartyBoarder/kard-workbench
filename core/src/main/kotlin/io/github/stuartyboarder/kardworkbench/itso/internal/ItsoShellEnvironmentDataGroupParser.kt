package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.oshai.kotlinlogging.KotlinLogging
import io.github.stuartyboarder.kardworkbench.itso.api.Isrn
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoShellEnvironmentDataGroup
import io.github.stuartyboarder.kardworkbench.itso.internal.ItsoDateDecoder.decodeDate
import io.github.stuartyboarder.kardworkbench.util.BitReader
import kotlinx.io.bytestring.ByteString

private const val BLOCK_SIZE = 4
private const val MCRN_PRESENT_FLAG = 0x02

private val logger = KotlinLogging.logger {}

internal fun parseItsoShellEnvironmentDataGroup(bytes: ByteString): ItsoShellEnvironmentDataGroup? =
    runCatching {
        val reader = BitReader(bytes)

        val shellLength = reader.readBits(6)
        val shellBitMap = reader.readBits(6)
        val shellFormatRevision = reader.readBits(4)
        require(shellFormatRevision == 1)

        val mcrnPresent = shellBitMap and MCRN_PRESENT_FLAG != 0
        val datasetLength = shellLength * BLOCK_SIZE
        require(datasetLength == if (mcrnPresent) 32 else 24)

        val isrn =
            Isrn(
                iin = reader.readBcdDigits(6),
                oid = reader.readBcdDigits(4),
                issn = reader.readBcdDigits(7),
                chd = reader.readBcdDigit(),
            )
        val fvc = reader.readHexByte()
        val ksc = reader.readHexByte()
        val kvc = reader.readHexByte()
        reader.readBits(2)
        val expiryDate = reader.readBits(14).decodeDate()
        val sectorSize = reader.readBits(8)
        val sectorCount = reader.readBits(8)
        val directoryEntryCount = reader.readBits(8)
        val sectorChainTableSize = reader.readBits(8)
        val mcrn = if (mcrnPresent) reader.readBcdString() else null

        reader.seek(datasetLength - 2)
        val seCrc = reader.readHexByte() + reader.readHexByte()

        ItsoShellEnvironmentDataGroup(
            shellLength = shellLength,
            shellBitMap = shellBitMap,
            shellFormatRevision = shellFormatRevision,
            isrn = isrn,
            fvc = fvc,
            ksc = ksc,
            kvc = kvc,
            expiryDate = expiryDate,
            sectorSize = sectorSize,
            sectorCount = sectorCount,
            directoryEntryCount = directoryEntryCount,
            sectorChainTableSize = sectorChainTableSize,
            mcrn = mcrn,
            seCrc = seCrc,
        )
    }.onFailure {
        logger.warn(it) { "failed to parse shell environment" }
    }.getOrNull()

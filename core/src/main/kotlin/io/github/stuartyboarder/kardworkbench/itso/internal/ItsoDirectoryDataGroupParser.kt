package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.oshai.kotlinlogging.KotlinLogging
import io.github.stuartyboarder.kardworkbench.itso.api.DirectoryInstanceId
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDirectoryDataGroup
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDirectoryEntry
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoShellEnvironmentDataGroup
import io.github.stuartyboarder.kardworkbench.itso.internal.ItsoDateDecoder.decodeDate
import io.github.stuartyboarder.kardworkbench.itso.internal.ItsoDateDecoder.decodeDateTime
import io.github.stuartyboarder.kardworkbench.util.BitReader
import io.github.stuartyboarder.kardworkbench.util.toPaddedHex
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.indices

private const val DIRECTORY_HEADER_SIZE = 2
private const val DIRECTORY_ENTRY_SIZE = 5
private const val DIRECTORY_SEQUENCE_SIZE = 1
private const val INSTANCE_ID_SIZE = 5
private const val MIN_SEAL_SIZE = 8
private const val SHELL_BLOCKED_FLAG = 0x01
private const val LOG_ENTRY_FLAGS = 0x02
private const val RFU_BITMAP_FLAGS = 0x3C
private const val MAX_SHELL_ITERATION = 9
private const val RESERVED_SECTORS = 3

private val logger = KotlinLogging.logger {}

internal fun parseItsoDirectoryDataGroup(
    bytes: ByteString,
    shellEnvironment: ItsoShellEnvironmentDataGroup,
): ItsoDirectoryDataGroup? =
    runCatching {
        val entryCount = shellEnvironment.directoryEntryCount
        val sectorChainTableSize = shellEnvironment.sectorChainTableSize
        require(entryCount in 1..31)
        require(sectorChainTableSize in 1..255)

        val datasetLength =
            DIRECTORY_HEADER_SIZE +
                DIRECTORY_ENTRY_SIZE * entryCount +
                sectorChainTableSize +
                DIRECTORY_SEQUENCE_SIZE
        val reader = BitReader(bytes)

        val directoryLength = reader.readBits(6)
        val directoryBitMap = reader.readBits(6)
        val directoryFormatRevision = reader.readBits(4)
        require(directoryFormatRevision != 0)
        require(directoryBitMap and RFU_BITMAP_FLAGS == 0)

        val lastEntryIsLog = directoryBitMap and LOG_ENTRY_FLAGS != 0
        val entries =
            (0 until entryCount).map { index ->
                val entryBytes = reader.readBytes(DIRECTORY_ENTRY_SIZE)
                parseDirectoryEntry(entryBytes, isLog = lastEntryIsLog && index == entryCount - 1)
            }

        reader.seek(DIRECTORY_HEADER_SIZE + DIRECTORY_ENTRY_SIZE * entryCount)
        val sectorBits = sectorBitsRequired(shellEnvironment.sectorCount)
        val sectorChainTable =
            (0 until shellEnvironment.sectorCount - RESERVED_SECTORS).map {
                reader.readBits(sectorBits)
            }

        reader.seek(datasetLength - DIRECTORY_SEQUENCE_SIZE)
        val sequenceNumber = reader.readBits(8)
        val keyIdentifier = reader.readBits(4)
        val shellIterationNumber = reader.readBits(4)
        require(shellIterationNumber <= MAX_SHELL_ITERATION)
        val instanceId =
            DirectoryInstanceId(
                keyIdentifier = keyIdentifier,
                shellIterationNumber = shellIterationNumber,
                isamId = reader.readBits(32).toPaddedHex(8),
            )

        val seal = buildString { while (reader.hasRemaining()) append(reader.readHexByte()) }
        require(seal.length >= MIN_SEAL_SIZE * 2)

        ItsoDirectoryDataGroup(
            directoryLength = directoryLength,
            directoryBitMap = directoryBitMap,
            shellBlocked = directoryBitMap and SHELL_BLOCKED_FLAG != 0,
            directoryFormatRevision = directoryFormatRevision,
            entries = entries,
            sectorChainTable = sectorChainTable,
            sequenceNumber = sequenceNumber,
            instanceId = instanceId,
            seal = seal,
        )
    }.onFailure {
        logger.warn(it) { "failed to parse directory" }
    }.getOrNull()

private fun parseDirectoryEntry(
    bytes: ByteString,
    isLog: Boolean,
): ItsoDirectoryEntry {
    if (bytes.indices.all { bytes[it] == 0.toByte() }) {
        return ItsoDirectoryEntry.Empty
    }

    val reader = BitReader(bytes)
    return if (isLog) {
        ItsoDirectoryEntry.Log(
            pointerFlag = reader.readBits(1) == 1,
            pointer = reader.readBits(5),
            entryExitIndicator = reader.readBits(2),
            dateTimeStamp = reader.readBits(24).decodeDateTime(),
            recordOffset = reader.readBits(2),
            passbackTime = reader.readBits(6),
        )
    } else {
        ItsoDirectoryEntry.Ipe(
            oidExtensionFlag = reader.readBits(1) == 1,
            oid = reader.readBits(13),
            typ = reader.readBits(5),
            ptyp = reader.readBits(5),
            valueGroupPresent = reader.readBits(1) == 1,
            iinInIpeDataset = reader.readBits(1) == 1,
            expiryDate = reader.readBits(14).decodeDate(),
        )
    }
}

internal fun sectorBitsRequired(sectorCount: Int): Int {
    require(sectorCount > RESERVED_SECTORS)
    var bits = 1
    while ((1 shl bits) < sectorCount) bits++
    return bits
}

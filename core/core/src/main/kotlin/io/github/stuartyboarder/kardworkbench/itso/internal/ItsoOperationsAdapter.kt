package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.oshai.kotlinlogging.KotlinLogging
import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.api.LogItem
import io.github.stuartyboarder.kardworkbench.api.types.StatusWord
import io.github.stuartyboarder.kardworkbench.itso.api.DirectoryDataGroup
import io.github.stuartyboarder.kardworkbench.itso.api.DirectoryEntry
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDateTime
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoOperations
import io.github.stuartyboarder.kardworkbench.itso.api.ReadItsoShellResult
import io.github.stuartyboarder.kardworkbench.itso.api.ShellEnvironmentDataGroup
import io.github.stuartyboarder.kardworkbench.itso.api.TransientTicketLog
import io.github.stuartyboarder.kardworkbench.itso.api.TransientTicketRecord
import io.github.stuartyboarder.kardworkbench.reader.api.APDU
import io.github.stuartyboarder.kardworkbench.reader.api.ReaderManager
import io.github.stuartyboarder.kardworkbench.reader.api.SendCommandResult
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.append
import kotlinx.io.bytestring.buildByteString
import kotlinx.io.bytestring.isNotEmpty

internal class ItsoOperationsAdapter(
    private val log: CardLog = CardLog(),
    private val readerManager: ReaderManager,
    private val ipeDataProcessor: IpeDataProcessor = IpeDataProcessorAdapter(),
) : ItsoOperations {
    override fun readShellCmd2() =
        readShell(SELECT_ITSO_AID, ::readCmd2Sector, DirectoryCopies.SoftwareAntiTear, maxSectors = 0xFF)

    override fun readShellCmd7() =
        readShell(SELECT_ITSO_SHELL_CMD7, ::readCmd7Sector, DirectoryCopies.HardwareAntiTear, maxSectors = 0x10)

    // ITSO TS 1000-10:2025-03, clause 13. The file number is the sector number.
    override fun readShellCmd12() =
        readShell(
            SELECT_ITSO_AID,
            ::readCmd12Sector,
            DirectoryCopies.HardwareAntiTear,
            // File 31 holds the FCI, so sectors use files 0 to 30.
            maxSectors = 31,
            requiredFciFvc = FVC_CMD12,
        )

    private fun readShell(
        select: APDU,
        readSector: (Int, List<Tlv>?) -> ReadSectorResult,
        directoryCopies: DirectoryCopies,
        maxSectors: Int,
        requiredFciFvc: Int? = null,
    ): ReadItsoShellResult {
        val fci: List<Tlv>? =
            when (val selectResponse = readerManager.sendCommand(select)) {
                is SendCommandResult.Failure -> {
                    logger.warn { "No ITSO application found, SELECT command failed: ${selectResponse.status}" }
                    return ReadItsoShellResult.NoItsoApplication
                }
                is SendCommandResult.NotConnected -> {
                    return ReadItsoShellResult.NotConnected
                }
                is SendCommandResult.Success if selectResponse.data.isNotEmpty() -> {
                    selectResponse.data.parseTlv()
                }
                else -> {
                    null
                }
            }

        // CMD2 and CMD12 share a SELECT, so only the shell's FVC tells them apart.
        if (requiredFciFvc != null && fci?.shellFvc() != requiredFciFvc) return ReadItsoShellResult.NoItsoApplication

        // Only CMD2 has a parameter file, and CMD12 has no use for one.
        val paramEf: List<Tlv>? = if (requiredFciFvc == null) readParamEf(fci) else null

        val shellSector =
            fci?.findTag("C0")?.value ?: when (val result = readSector(0, paramEf)) {
                is ReadSectorResult.Sector -> result.content
                is ReadSectorResult.Error -> return ReadItsoShellResult.ReadSectorFailed(0, result.statusWord)
                is ReadSectorResult.NotConnected -> return ReadItsoShellResult.NotConnected
            }

        logger.debug { "sh=$shellSector" }
        val shellEnvironment =
            shellSector.parseShellEnvironmentDataGroup()
                ?: return ReadItsoShellResult.InvalidShellEnvironment
        log.logIf(LogItem.ITSO) { line("Shell environment: $shellEnvironment") }
        if (shellEnvironment.sectorCount !in 3..maxSectors) {
            logger.warn { "shell environment sector count (${shellEnvironment.sectorCount}) not in 3..$maxSectors" }
            return ReadItsoShellResult.InvalidShellEnvironment
        }

        val directorySectors =
            when (directoryCopies) {
                DirectoryCopies.SoftwareAntiTear -> {
                    setOf(shellEnvironment.sectorCount - 2, shellEnvironment.sectorCount - 1)
                }
                DirectoryCopies.HardwareAntiTear -> {
                    setOf(shellEnvironment.sectorCount - 1)
                }
            }
        var directory: DirectoryDataGroup? = null
        for (sectorNumber in directorySectors) {
            val sectorContent =
                when (val sector = readSector(sectorNumber, paramEf)) {
                    is ReadSectorResult.Sector -> {
                        sector.content
                    }
                    is ReadSectorResult.Error -> {
                        return ReadItsoShellResult.ReadSectorFailed(
                            sectorNumber,
                            sector.statusWord,
                        )
                    }
                    ReadSectorResult.NotConnected -> {
                        return ReadItsoShellResult.NotConnected
                    }
                }

            val parsed =
                sectorContent.parseDirectoryDataGroup(shellEnvironment) ?: continue
            val latest = directory
            if (latest == null || parsed.isNewerThan(latest)) {
                directory = parsed
            }
        }
        log.logIf(LogItem.ITSO) { line("Directory: $directory") }

        val selectedDirectory = directory ?: return ReadItsoShellResult.InvalidDirectory
        val chains = ipeDataProcessor.ipeSectorChains(selectedDirectory, shellEnvironment)
        val sectors = mutableMapOf<Int, ByteString>()
        for (sectorNumber in chains.requiredSectorNumbers()) {
            val sectorContent =
                when (val sector = readSector(sectorNumber, paramEf)) {
                    is ReadSectorResult.Sector -> {
                        sector.content
                    }
                    is ReadSectorResult.Error -> {
                        return ReadItsoShellResult.ReadSectorFailed(
                            sectorNumber,
                            sector.statusWord,
                        )
                    }
                    ReadSectorResult.NotConnected -> {
                        return ReadItsoShellResult.NotConnected
                    }
                }
            sectors[sectorNumber] = sectorContent
        }

        val ipes = ipeDataProcessor.assembleIpeData(chains, sectors)
        ipes.forEach {
            log.logIf(LogItem.ITSO) { line("IPE: $it") }
        }
        val logSectorNumbers = logSectorNumbers(selectedDirectory, shellEnvironment, directoryCopies)
        val logSlots = mutableListOf<ByteString>()
        for (sectorNumber in logSectorNumbers) {
            when (val sector = readSector(sectorNumber, paramEf)) {
                is ReadSectorResult.Sector -> logSlots.addAll(sector.content.logSlots(directoryCopies))
                // The log is only history, so failing to read it keeps the rest of the card.
                is ReadSectorResult.Error -> logger.warn { "log sector $sectorNumber failed: ${sector.statusWord}" }
                ReadSectorResult.NotConnected -> return ReadItsoShellResult.NotConnected
            }
        }
        val transientTicketLog = transientTicketLog(selectedDirectory, logSlots)
        transientTicketLog?.records?.forEach {
            log.logIf(LogItem.ITSO) { line("Transient ticket: $it") }
        }

        return ReadItsoShellResult.Success(
            shellEnvironment = shellEnvironment,
            directory = selectedDirectory,
            items = ipes + listOfNotNull(transientTicketLog),
        )
    }

    private fun List<Tlv>.shellFvc(): Int? =
        findTag("C0")
            ?.value
            ?.parseShellEnvironmentDataGroup()
            ?.fvc
            ?.toIntOrNull(16)

    private fun readParamEf(fci: List<Tlv>?): List<Tlv>? =
        fci?.findTag("E0")?.children
            ?: when (val result = readerManager.sendCommand(READ_PARAM_EF)) {
                is SendCommandResult.Success -> {
                    result.data.parseTlv()
                }
                else -> {
                    null
                }
            }

    // ITSO TS 1000-2:2025-03, clauses 2.4.8 and 5.1.5.5. With hardware anti-tear the log is one
    // file in sector S-2. With software anti-tear it has a record per sector: the first in the
    // sector numbered like the Log Directory Entry, the second in the one the SCT links to.
    private fun logSectorNumbers(
        directory: DirectoryDataGroup,
        shellEnvironment: ShellEnvironmentDataGroup,
        directoryCopies: DirectoryCopies,
    ): List<Int> {
        if (directory.entries.lastOrNull() !is DirectoryEntry.Log) return emptyList()

        return when (directoryCopies) {
            DirectoryCopies.HardwareAntiTear -> {
                listOf(shellEnvironment.sectorCount - 2)
            }
            DirectoryCopies.SoftwareAntiTear -> {
                val dataSectors = 1..shellEnvironment.sectorCount - 3
                val first = directory.entries.size
                val second = directory.sectorChainTable.getOrNull(first - 1)
                listOfNotNull(first, second).distinct().filter { it in dataSectors }
            }
        }
    }

    private fun ByteString.logSlots(directoryCopies: DirectoryCopies): List<ByteString> =
        when (directoryCopies) {
            DirectoryCopies.HardwareAntiTear -> {
                (0 until size step LOG_RECORD_BYTES).map { substring(it, minOf(it + LOG_RECORD_BYTES, size)) }
            }
            DirectoryCopies.SoftwareAntiTear -> {
                listOf(substring(0, minOf(LOG_RECORD_BYTES, size)))
            }
        }

    // Null when the log holds no records.
    private fun transientTicketLog(
        directory: DirectoryDataGroup,
        slots: List<ByteString>,
    ): TransientTicketLog? {
        val entry = directory.entries.lastOrNull() as? DirectoryEntry.Log ?: return null
        val records = slots.mapNotNull { it.parseTransientTicketRecord() }.newestFirst()
        if (records.isEmpty()) return null

        return TransientTicketLog(directory.entries.lastIndex, entry, records)
    }

    private fun List<TransientTicketRecord>.newestFirst(): List<TransientTicketRecord> =
        sortedByDescending {
            ((it as? TransientTicketRecord.Parsed)?.dateTimeStamp as? ItsoDateTime.Valid)?.value
        }

    private sealed interface ReadSectorResult {
        data class Sector(
            val content: ByteString,
        ) : ReadSectorResult

        data class Error(
            val statusWord: StatusWord,
        ) : ReadSectorResult

        data object NotConnected : ReadSectorResult
    }

    private enum class DirectoryCopies {
        SoftwareAntiTear,
        HardwareAntiTear,
    }

    private fun DirectoryDataGroup.isNewerThan(other: DirectoryDataGroup): Boolean =
        when (sequenceNumber) {
            0x00 if other.sequenceNumber == 0xFF -> true
            0xFF if other.sequenceNumber == 0x00 -> false
            else -> sequenceNumber > other.sequenceNumber
        }

    // TODO support other selection approached based on Param EF
    private fun readCmd2Sector(
        sector: Int,
        paramEf: List<Tlv>?,
    ): ReadSectorResult {
        require(sector in 0..0xFF) { "Sector must fit in one byte, got $sector" }

        val c6Tag = paramEf?.findTag("C6")
        val c7Tag = paramEf?.findTag("C7")

        if (c6Tag != null) {
            // TODO support select sector by FID
            return ReadSectorResult.Error(StatusWord.FileNotFound)
        } else if (c7Tag != null) {
            val path =
                buildByteString {
                    append(c7Tag.value)
                    append(0x01)
                    append(sector.toByte())
                }

            val selectPath = APDU.fromComponents(0x00, 0xA4, 0x08, 0x00, path, 0x00)
            val selectResponse = readerManager.sendCommand(selectPath)
            if (selectResponse is SendCommandResult.Failure) return ReadSectorResult.Error(selectResponse.status)
        }

        return when (val readResponse = readerManager.sendCommand(READ_BINARY)) {
            is SendCommandResult.Success -> {
                ReadSectorResult.Sector(readResponse.data)
            }
            is SendCommandResult.Failure -> {
                ReadSectorResult.Error(readResponse.status)
            }
            SendCommandResult.NotConnected -> {
                ReadSectorResult.NotConnected
            }
        }
    }

    private fun readCmd7Sector(
        sector: Int,
        paramEf: List<Tlv>?,
    ): ReadSectorResult {
        require(sector in 0..0x0F) { "Sector must be 0-15, got $sector" }

        return readDesfireFile(sector xor 0x0F)
    }

    private fun readCmd12Sector(
        sector: Int,
        @Suppress("UNUSED_PARAMETER") paramEf: List<Tlv>?,
    ): ReadSectorResult {
        require(sector in 0..30) { "Sector must be 0-30, got $sector" }

        return readDesfireFile(sector)
    }

    private fun readDesfireFile(fileNumber: Int): ReadSectorResult {
        val commandData =
            buildByteString {
                append(fileNumber.toByte())
                append(ByteString(0x00, 0x00, 0x00)) // offset
                append(ByteString(0x00, 0x00, 0x00)) // length, 0 = read whole file
            }
        val readData = APDU.fromComponents(0x90, 0xBD, 0x00, 0x00, commandData, 0x00)

        var response = readerManager.sendCommand(readData)
        val data =
            buildByteString {
                if (response is SendCommandResult.Success) {
                    append(response.data)
                }
                while (response is SendCommandResult.Success && response.status == StatusWord.DesfireAdditionalFrame) {
                    response = readerManager.sendCommand(ADDITIONAL_FRAME)
                    if (response is SendCommandResult.Success) {
                        append(response.data)
                    }
                }
            }
        return when (response) {
            is SendCommandResult.Success -> {
                ReadSectorResult.Sector(data)
            }
            is SendCommandResult.Failure -> {
                ReadSectorResult.Error(response.status)
            }
            SendCommandResult.NotConnected -> {
                ReadSectorResult.NotConnected
            }
        }
    }

    companion object {
        private const val LOG_RECORD_BYTES = 48
        private const val FVC_CMD12 = 12

        private val logger = KotlinLogging.logger {}

        private val ITSO_AID =
            ByteString(0xA0.toByte(), 0x00, 0x00, 0x02, 0x16, 0x49, 0x54, 0x53, 0x4F, 0x2D, 0x31)
        private val SELECT_ITSO_AID = APDU.fromComponents(0x00, 0xA4, 0x04, 0x00, ITSO_AID, 0x00)
        private val READ_PARAM_EF = APDU.fromComponents(0x00, 0xB0, 0x8F, 0x00, le = 0x00)
        private val READ_BINARY = APDU.fromComponents(0x00, 0xB0, 0x81, 0x00, le = 0x00)
        private val ADDITIONAL_FRAME = APDU.fromComponents(0x90, 0xAF, 0x00, 0x00, le = 0x00)
        private val SELECT_ITSO_SHELL_CMD7 =
            APDU.fromComponents(0x90, 0x5A, 0x00, 0x00, ByteString(0x16, 0x02, 0xA0.toByte()), 0x00)
    }
}

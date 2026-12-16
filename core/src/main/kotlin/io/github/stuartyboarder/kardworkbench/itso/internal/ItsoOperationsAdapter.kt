package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.oshai.kotlinlogging.KotlinLogging
import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.api.LogItem
import io.github.stuartyboarder.kardworkbench.api.types.StatusWord
import io.github.stuartyboarder.kardworkbench.itso.api.DirectoryDataGroup
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoOperations
import io.github.stuartyboarder.kardworkbench.itso.api.ReadItsoShellResult
import io.github.stuartyboarder.kardworkbench.itso.api.ReadItsoShellResult.ReadSectorFailed
import io.github.stuartyboarder.kardworkbench.itso.internal.ItsoOperationsAdapter.ReadSectorResult.Error
import io.github.stuartyboarder.kardworkbench.itso.internal.ItsoOperationsAdapter.ReadSectorResult.Sector
import io.github.stuartyboarder.kardworkbench.reader.internal.APDU
import io.github.stuartyboarder.kardworkbench.reader.internal.ReaderManager
import io.github.stuartyboarder.kardworkbench.reader.internal.ReaderManagerFactory
import io.github.stuartyboarder.kardworkbench.reader.internal.SendCommandResult
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.append
import kotlinx.io.bytestring.buildByteString

internal class ItsoOperationsAdapter(
    private val log: CardLog = CardLog(),
    private val readerManager: ReaderManager = ReaderManagerFactory.readerManager(log),
    private val ipeDataProcessor: IpeDataProcessor = IpeDataProcessorAdapter(),
) : ItsoOperations {
    override fun readShellCmd2() =
        readShell(SELECT_ITSO_SHELL_CMD2, ::readCmd2Sector, DirectoryCopies.SoftwareAntiTear, maxSectors = 0xFF)

    override fun readShellCmd7() =
        readShell(SELECT_ITSO_SHELL_CMD7, ::readCmd7Sector, DirectoryCopies.HardwareAntiTear, maxSectors = 0x10)

    private fun readShell(
        select: APDU,
        readSector: (Int) -> ReadSectorResult,
        directoryCopies: DirectoryCopies,
        maxSectors: Int,
    ): ReadItsoShellResult {
        val selectResponse = readerManager.sendCommand(select)
        if (selectResponse is SendCommandResult.Failure) {
            logger.warn { "No ITSO application found, SELECT command failed: ${selectResponse.status}" }
            return ReadItsoShellResult.NoItsoApplication
        }

        val shellSector =
            when (val result = readSector(0)) {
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
                when (val sector = readSector(sectorNumber)) {
                    is ReadSectorResult.Sector -> sector.content
                    is ReadSectorResult.Error -> return ReadItsoShellResult.ReadSectorFailed(
                        sectorNumber,
                        sector.statusWord,
                    )
                    ReadSectorResult.NotConnected -> return ReadItsoShellResult.NotConnected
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
                when (val sector = readSector(sectorNumber)) {
                    is ReadSectorResult.Sector -> sector.content
                    is ReadSectorResult.Error -> return ReadSectorFailed(
                        sectorNumber,
                        sector.statusWord,
                    )
                    ReadSectorResult.NotConnected -> return ReadItsoShellResult.NotConnected
                }
            sectors[sectorNumber] = sectorContent
        }

        val ipes = ipeDataProcessor.assembleIpeData(chains, sectors)
        ipes.forEach {
            log.logIf(LogItem.ITSO) { line("IPE: $it") }
        }
        return ReadItsoShellResult.Success(
            shellEnvironment = shellEnvironment,
            directory = selectedDirectory,
            ipes = ipes,
        )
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
    private fun readCmd2Sector(sector: Int): ReadSectorResult {
        require(sector in 0..0xFF) { "Sector must fit in one byte, got $sector" }

        val path = ByteString(0xDF.toByte(), 0x10, 0x01, sector.toByte())
        val selectPath = APDU.fromComponents(0x00, 0xA4, 0x08, 0x00, path, 0x00)
        val selectResponse = readerManager.sendCommand(selectPath)
        if (selectResponse is SendCommandResult.Failure) return ReadSectorResult.Error(selectResponse.status)

        return when (val readResponse = readerManager.sendCommand(READ_BINARY)) {
            is SendCommandResult.Success -> {
                ReadSectorResult.Sector(readResponse.data)
            }
            is SendCommandResult.Failure -> {
                ReadSectorResult.Error(readResponse.status)
            }
            SendCommandResult.NotConnected -> ReadSectorResult.NotConnected
        }
    }

    private fun readCmd7Sector(sector: Int): ReadSectorResult {
        require(sector in 0..0x0F) { "Sector must be 0-15, got $sector" }

        val commandData =
            buildByteString {
                append((sector xor 0x0F).toByte())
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
                Sector(data)
            }
            is SendCommandResult.Failure -> {
                Error(response.status)
            }
            SendCommandResult.NotConnected -> ReadSectorResult.NotConnected
        }
    }

    companion object {
        private val logger = KotlinLogging.logger {}

        private val ITSO_AID =
            ByteString(0xA0.toByte(), 0x00, 0x00, 0x02, 0x16, 0x49, 0x54, 0x53, 0x4F, 0x2D, 0x31)
        private val SELECT_ITSO_SHELL_CMD2 = APDU.fromComponents(0x00, 0xA4, 0x04, 0x00, ITSO_AID, 0x00)
        private val READ_BINARY = APDU.fromComponents(0x00, 0xB0, 0x81, 0x00, le = 0x00)
        private val ADDITIONAL_FRAME = APDU.fromComponents(0x90, 0xAF, 0x00, 0x00, le = 0x00)
        private val SELECT_ITSO_SHELL_CMD7 =
            APDU.fromComponents(0x90, 0x5A, 0x00, 0x00, ByteString(0x16, 0x02, 0xA0.toByte()), 0x00)
    }
}

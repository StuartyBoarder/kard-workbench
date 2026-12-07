package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.oshai.kotlinlogging.KotlinLogging
import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.api.LogItem
import io.github.stuartyboarder.kardworkbench.api.types.StatusWord
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDirectoryDataGroup
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoOperations
import io.github.stuartyboarder.kardworkbench.itso.api.ReadItsoShellResult
import io.github.stuartyboarder.kardworkbench.reader.internal.APDU
import io.github.stuartyboarder.kardworkbench.reader.internal.ReaderManager
import io.github.stuartyboarder.kardworkbench.reader.internal.ReaderManagerFactory
import kotlinx.io.bytestring.ByteString

internal class ItsoOperationsAdapter(
    private val log: CardLog,
    private val readerManager: ReaderManager = ReaderManagerFactory.readerManager(log),
) : ItsoOperations {
    override fun readShellCmd2() =
        when (selectCmd2Application()) {
            SelectCmd2ApplicationResult.NotFound -> {
                ReadItsoShellResult.NoItsoApplication
            }
            is SelectCmd2ApplicationResult.Found -> {
                readShell(::readCmd2Sector, DirectoryCopies.SoftwareAntiTear)
            }
        }

    override fun readShellCmd7() =
        when (selectCmd7Application()) {
            SelectCmd7ApplicationResult.NotFound -> {
                ReadItsoShellResult.NoItsoApplication
            }
            is SelectCmd7ApplicationResult.Found -> {
                readShell(::readCmd7Sector, DirectoryCopies.HardwareAntiTear)
            }
        }

    private sealed interface SelectCmd2ApplicationResult {
        data class Found(
            val fci: List<Tlv>,
        ) : SelectCmd2ApplicationResult

        data object NotFound : SelectCmd2ApplicationResult
    }

    private fun selectCmd2Application() =
        readerManager.sendCommand(SELECT_ITSO_SHELL_CMD2).run {
            when {
                isSuccess -> SelectCmd2ApplicationResult.Found(parseTlv(data))
                else -> SelectCmd2ApplicationResult.NotFound
            }
        }

    private sealed interface ReadSectorResult {
        data class Sector(
            val content: ByteString,
        ) : ReadSectorResult

        data class Error(
            val statusWord: StatusWord,
        ) : ReadSectorResult
    }

    private enum class DirectoryCopies {
        SoftwareAntiTear,
        HardwareAntiTear,
    }

    private fun readShell(
        readSector: (Int) -> ReadSectorResult,
        directoryCopies: DirectoryCopies,
    ): ReadItsoShellResult {
        val sectors = mutableListOf<ByteString>()
        return when (val sector0 = readSector(0)) {
            is ReadSectorResult.Sector -> {
                val content = sector0.content
                logger.debug { "sh=$content" }
                val shellEnvironment =
                    parseItsoShellEnvironmentDataGroup(content)
                        ?: return ReadItsoShellResult.InvalidShellEnvironment
                log.logIf(LogItem.ITSO) { line("Shell environment: $shellEnvironment") }
                if (shellEnvironment.sectorCount < 3) {
                    logger.warn { "shell environment sector count (${shellEnvironment.sectorCount}) is less than 3" }
                    return ReadItsoShellResult.InvalidShellEnvironment
                }
                sectors.add(content)

                val directorySectors =
                    when (directoryCopies) {
                        DirectoryCopies.SoftwareAntiTear -> {
                            setOf(shellEnvironment.sectorCount - 2, shellEnvironment.sectorCount - 1)
                        }
                        DirectoryCopies.HardwareAntiTear -> {
                            setOf(shellEnvironment.sectorCount - 1)
                        }
                    }
                var directory: ItsoDirectoryDataGroup? = null
                for (sectorNumber in 1 until shellEnvironment.sectorCount) {
                    val sectorContent =
                        when (val sector = readSector(sectorNumber)) {
                            is ReadSectorResult.Sector -> sector.content
                            is ReadSectorResult.Error -> return ReadItsoShellResult.ReadSectorFailed(
                                sectorNumber,
                                sector.statusWord,
                            )
                        }
                    sectors.add(sectorContent)

                    if (sectorNumber !in directorySectors) {
                        continue
                    }

                    val parsed =
                        parseItsoDirectoryDataGroup(sectorContent, shellEnvironment) ?: continue
                    val latest = directory
                    if (latest == null || parsed.isNewerThan(latest)) {
                        directory = parsed
                    }
                }
                log.logIf(LogItem.ITSO) { line("Directory: $directory") }

                if (directory == null) {
                    ReadItsoShellResult.InvalidDirectory
                } else {
                    val ipes = assembleIpeData(shellEnvironment, directory, sectors)
                    ipes.forEach {
                        log.logIf(LogItem.ITSO) { line("IPE: $it") }
                    }
                    ReadItsoShellResult.Success(
                        shellEnvironment = shellEnvironment,
                        directory = directory,
                        ipes = ipes,
                    )
                }
            }
            is ReadSectorResult.Error -> {
                ReadItsoShellResult.ReadSectorFailed(0, sector0.statusWord)
            }
        }
    }

    private fun ItsoDirectoryDataGroup.isNewerThan(other: ItsoDirectoryDataGroup): Boolean =
        when (sequenceNumber) {
            0x00 if other.sequenceNumber == 0xFF -> true
            0xFF if other.sequenceNumber == 0x00 -> false
            else -> sequenceNumber > other.sequenceNumber
        }

    // TODO support other selection approached based on Param EF
    private fun readCmd2Sector(sector: Int): ReadSectorResult {
        val path = ByteString(0xDF.toByte(), 0x10, 0x01, sector.toByte())
        val selectPath = APDU.fromComponents(0x00, 0xA4, 0x08, 0x00, path, 0x00)
        val selectPathResponse = readerManager.sendCommand(selectPath)
        if (selectPathResponse.isError) {
            return ReadSectorResult.Error(selectPathResponse.status)
        }
        val readBinaryResponse = readerManager.sendCommand(READ_BINARY)
        return when {
            readBinaryResponse.isSuccess -> ReadSectorResult.Sector(readBinaryResponse.data)
            else -> ReadSectorResult.Error(readBinaryResponse.status)
        }
    }

    private sealed interface SelectCmd7ApplicationResult {
        data object Found : SelectCmd7ApplicationResult

        data object NotFound : SelectCmd7ApplicationResult
    }

    private fun selectCmd7Application() =
        readerManager.sendCommand(SELECT_ITSO_SHELL_CMD7).run {
            when {
                isSuccess -> SelectCmd7ApplicationResult.Found
                else -> SelectCmd7ApplicationResult.NotFound
            }
        }

    private fun readCmd7Sector(sector: Int): ReadSectorResult {
        val newSecNum = ((sector and 0x0F) xor 0x0F).toByte()
        val commandData = ByteString(newSecNum, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00)
        val readSector = APDU.fromComponents(0x90, 0xBD, 0x00, 0x00, commandData, 0x00)
        val response = readerManager.sendCommand(readSector)
        return when {
            response.isSuccess -> ReadSectorResult.Sector(response.data)
            else -> ReadSectorResult.Error(response.status)
        }
    }

    companion object {
        private val logger = KotlinLogging.logger {}

        private val ITSO_AID =
            ByteString(0xA0.toByte(), 0x00, 0x00, 0x02, 0x16, 0x49, 0x54, 0x53, 0x4F, 0x2D, 0x31)
        private val SELECT_ITSO_SHELL_CMD2 = APDU.fromComponents(0x00, 0xA4, 0x04, 0x00, ITSO_AID, 0x00)
        private val READ_BINARY = APDU.fromComponents(0x00, 0xB0, 0x81, 0x00, le = 0x00)
        private val SELECT_ITSO_SHELL_CMD7 =
            APDU.fromComponents(0x90, 0x5A, 0x00, 0x00, ByteString(0x16, 0x02, 0xA0.toByte()), 0x00)
    }
}

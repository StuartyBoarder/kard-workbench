package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.oshai.kotlinlogging.KotlinLogging
import io.github.stuartyboarder.kardworkbench.api.CardLog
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
    override fun readShellCmd2() = readCmd2Content().also(::logShellResult)

    override fun readShellCmd7() = readCmd7Content().also(::logShellResult)

    private fun logShellResult(result: ReadItsoShellResult) {
        if (result is ReadItsoShellResult.Success) {
            log.log {
                line("ISRN: ${result.shellEnvironment.isrn.value}")
                line("Shell EXP: ${result.shellEnvironment.expiryDate}")
                addAll(result.directory.entries)
            }
        }
    }

    private fun readCmd2Content(): ReadItsoShellResult =
        when (selectCmd2Application()) {
            SelectCmd2ApplicationResult.Error -> {
                ReadItsoShellResult.Failure
            }
            SelectCmd2ApplicationResult.NotFound -> {
                ReadItsoShellResult.NoItsoApplication
            }
            is SelectCmd2ApplicationResult.Found -> {
                readShell(::readCmd2Sector, DirectoryCopies.SoftwareAntiTear)
            }
        }

    private sealed interface SelectCmd2ApplicationResult {
        data class Found(
            val fci: List<Tlv>,
        ) : SelectCmd2ApplicationResult

        data object NotFound : SelectCmd2ApplicationResult

        data object Error : SelectCmd2ApplicationResult
    }

    private fun selectCmd2Application() =
        readerManager.sendCommand(SELECT_ITSO_SHELL_CMD2).run {
            when {
                isSuccess -> SelectCmd2ApplicationResult.Found(parseTlv(data))
                status == StatusWord.FileNotFound -> SelectCmd2ApplicationResult.NotFound
                else -> SelectCmd2ApplicationResult.Error
            }
        }

    private sealed interface ReadSectorResult {
        data class Sector(
            val content: ByteString,
        ) : ReadSectorResult

        data object Error : ReadSectorResult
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
                        ?: return ReadItsoShellResult.Failure
                if (shellEnvironment.sectorCount < 3) {
                    return ReadItsoShellResult.Failure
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
                            ReadSectorResult.Error -> return ReadItsoShellResult.Failure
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

                directory?.let { selectedDirectory ->
                    val assembly =
                        assembleIpeData(shellEnvironment, selectedDirectory, sectors) { message ->
                            logger.warn { message }
                        }
                    ReadItsoShellResult.Success(
                        shellEnvironment = shellEnvironment,
                        directory = selectedDirectory,
                        ipes = assembly.ipes,
                        ipeWarnings = assembly.warnings,
                    )
                } ?: ReadItsoShellResult.Failure
            }
            ReadSectorResult.Error -> {
                ReadItsoShellResult.Failure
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
        if (readerManager.sendCommand(selectPath).isError) {
            return ReadSectorResult.Error
        }
        return readerManager.sendCommand(READ_BINARY).run {
            when {
                isSuccess -> ReadSectorResult.Sector(data)
                else -> ReadSectorResult.Error
            }
        }
    }

    private fun readCmd7Content(): ReadItsoShellResult =
        when (selectCmd7Application()) {
            SelectCmd7ApplicationResult.Error -> {
                ReadItsoShellResult.Failure
            }
            SelectCmd7ApplicationResult.NotFound -> {
                ReadItsoShellResult.NoItsoApplication
            }
            is SelectCmd7ApplicationResult.Found -> {
                readShell(::readCmd7Sector, DirectoryCopies.HardwareAntiTear)
            }
        }

    private sealed interface SelectCmd7ApplicationResult {
        data object Found : SelectCmd7ApplicationResult

        data object NotFound : SelectCmd7ApplicationResult

        data object Error : SelectCmd7ApplicationResult
    }

    private fun selectCmd7Application() =
        readerManager.sendCommand(SELECT_ITSO_SHELL_CMD7).run {
            when {
                isSuccess -> SelectCmd7ApplicationResult.Found
                status == StatusWord.FileNotFound -> SelectCmd7ApplicationResult.NotFound
                else -> SelectCmd7ApplicationResult.Error
            }
        }

    private fun readCmd7Sector(sector: Int): ReadSectorResult {
        val newSecNum = ((sector and 0x0F) xor 0x0F).toByte()
        val commandData = ByteString(newSecNum, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00)
        val readSector = APDU.fromComponents(0x90, 0xBD, 0x00, 0x00, commandData, 0x00)
        val response = readerManager.sendCommand(readSector)
        return when {
            response.isSuccess -> ReadSectorResult.Sector(response.data)
            else -> ReadSectorResult.Error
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

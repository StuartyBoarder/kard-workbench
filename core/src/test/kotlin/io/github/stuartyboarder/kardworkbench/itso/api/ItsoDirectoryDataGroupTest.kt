package io.github.stuartyboarder.kardworkbench.itso.api

import io.github.stuartyboarder.kardworkbench.itso.internal.parseItsoDirectoryDataGroup
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.io.bytestring.hexToByteString
import org.junit.jupiter.api.Test

class ItsoDirectoryDataGroupTest {
    @Test
    fun `parses a directory data group`() {
        val dataGroup = parseItsoDirectoryDataGroup(DIRECTORY_HEX.hexToByteString(), shellEnvironment())

        dataGroup shouldBe
            ItsoDirectoryDataGroup(
                directoryLength = 0,
                directoryBitMap = 2,
                shellBlocked = false,
                directoryFormatRevision = 1,
                entries =
                    listOf(
                        ItsoDirectoryEntry.Ipe(
                            oidExtensionFlag = false,
                            oid = 0x123,
                            typ = 2,
                            ptyp = 5,
                            valueGroupPresent = true,
                            iinInIpeDataset = false,
                            expiryDate =
                                ItsoDate.Valid(date = LocalDate(2018, 11, 21), rawBits = 0x1F3A),
                        ),
                        ItsoDirectoryEntry.Empty,
                        ItsoDirectoryEntry.Log(
                            pointerFlag = true,
                            pointer = 3,
                            entryExitIndicator = 0,
                            dateTimeStamp =
                                ItsoDateTime.Valid(
                                    value = LocalDateTime(2031, 1, 13, 14, 43),
                                    rawBits = 0x112233,
                                ),
                            recordOffset = 1,
                            passbackTime = 10,
                        ),
                    ),
                sectorChainTable = listOf(1, 2, 0, 6, 7),
                sequenceNumber = 42,
                instanceId =
                    DirectoryInstanceId(
                        keyIdentifier = 5,
                        shellIterationNumber = 3,
                        isamId = "01020304",
                    ),
                seal = "0011223344556677",
            )
    }

    @Test
    fun `returns null for malformed data`() {
        parseItsoDirectoryDataGroup("00".hexToByteString(), shellEnvironment()).shouldBeNull()
    }

    @Test
    fun `returns null for an erased sector`() {
        parseItsoDirectoryDataGroup("FF".repeat(33).hexToByteString(), shellEnvironment()).shouldBeNull()
    }

    @Test
    fun `returns null for reserved directory bitmap flags`() {
        listOf("00A1", "0061", "0121", "0221").forEach { header ->
            val data = header + DIRECTORY_HEX.substring(4)

            parseItsoDirectoryDataGroup(data.hexToByteString(), shellEnvironment()).shouldBeNull()
        }
    }

    @Test
    fun `returns null for a reserved shell iteration number`() {
        val data = DIRECTORY_HEX.replaceRange(40, 42, "5F")

        parseItsoDirectoryDataGroup(data.hexToByteString(), shellEnvironment()).shouldBeNull()
    }

    private fun shellEnvironment() =
        ItsoShellEnvironmentDataGroup(
            shellLength = 6,
            shellBitMap = 1,
            shellFormatRevision = 1,
            isrn = Isrn("633597", "0001", "0000001", "4"),
            fvc = "02",
            ksc = "0A",
            kvc = "03",
            expiryDate = ItsoDate.Valid(date = LocalDate(2018, 11, 21), rawBits = 0x1F3A),
            sectorSize = 16,
            sectorCount = 8,
            directoryEntryCount = 3,
            sectorChainTableSize = 2,
            seCrc = "1234",
        )

    private companion object {
        const val DIRECTORY_HEX = "0021048C459F3A00000000008C1122334A286E2A53010203040011223344556677"
    }
}

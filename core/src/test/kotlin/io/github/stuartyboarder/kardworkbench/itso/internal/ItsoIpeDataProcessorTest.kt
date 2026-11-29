package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.itso.api.DirectoryInstanceId
import io.github.stuartyboarder.kardworkbench.itso.api.Isrn
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDate
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDateTime
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDirectoryDataGroup
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDirectoryEntry
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoIpeData
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoIpeFailureReason
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoShellEnvironmentDataGroup
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.string.shouldContain
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.hexToByteString
import org.junit.jupiter.api.Test
import java.time.LocalDate

class ItsoIpeDataProcessorTest {
    @Test
    fun `assembles a single-sector ipe payload`() {
        // given
        val shell = shellEnvironment()
        val directory = directory(listOf(ipe(0x123)), listOf(1, 2, 3))
        val sectors = sectors(shell, 1 to "AABBCCDDEEFF0000")

        // when
        val result = assembleIpeData(shell, directory, sectors)

        // then
        result shouldContainExactly
            listOf(ItsoIpeData.Success(0, ipe(0x123), "AABBCCDDEEFF0000".hexToByteString()))
    }

    @Test
    fun `assembles sectors of a multi-sector chain in order`() {
        // given
        val shell = shellEnvironment()
        val directory = directory(listOf(ipe(0x123)), listOf(3, 0, 5))
        val sectors =
            sectors(
                shell,
                1 to "1122334455667700",
                3 to "8899AABBCCDDEE00",
            )

        // when
        val result = assembleIpeData(shell, directory, sectors)

        // then
        result shouldContainExactly
            listOf(
                ItsoIpeData.Success(
                    entryIndex = 0,
                    entry = ipe(0x123),
                    payload = "11223344556677008899AABBCCDDEE00".hexToByteString(),
                ),
            )
    }

    @Test
    fun `ends a chain at the blocked sector marker`() {
        // given
        val shell = shellEnvironment()
        val directory = directory(listOf(ipe(0x123)), listOf(4, 2, 3))
        val sectors = sectors(shell, 1 to "AABBCCDDEEFF0000")

        // when
        val result = assembleIpeData(shell, directory, sectors)

        // then
        result shouldContainExactly
            listOf(ItsoIpeData.Success(0, ipe(0x123), "AABBCCDDEEFF0000".hexToByteString()))
    }

    @Test
    fun `assembles multiple ipes and skips empty and log entries`() {
        // given
        val shell =
            shellEnvironment(
                sectorCount = 10,
                sectorChainTableSize = 4,
            )
        val directory =
            directory(
                listOf(ipe(0x111), ItsoDirectoryEntry.Empty, log(), ipe(0x222)),
                listOf(1, 0, 0, 4, 0, 0, 0),
            )
        val sectors =
            sectors(
                shell,
                1 to "AABBCCDDEEFF0000",
                4 to "0011223344556600",
            )

        // when
        val result = assembleIpeData(shell, directory, sectors)

        // then
        result shouldContainExactly
            listOf(
                ItsoIpeData.Success(0, ipe(0x111), "AABBCCDDEEFF0000".hexToByteString()),
                ItsoIpeData.Success(3, ipe(0x222), "0011223344556600".hexToByteString()),
            )
    }

    @Test
    fun `reports an out-of-range sector number`() {
        // given
        val shell = shellEnvironment()
        val directory = directory(listOf(ipe(0x123)), listOf(9, 2, 3))
        val sectors = sectors(shell)
        val logged = mutableListOf<String>()

        // when
        val result = assembleIpeData(shell, directory, sectors) { logged.add(it) }

        // then
        result shouldContainExactly
            listOf(
                ItsoIpeData.Failure(
                    0,
                    ipe(0x123),
                    ItsoIpeFailureReason.OutOfRangeSector,
                    "invalid sector 9",
                ),
            )
        logged.single() shouldContain "sector 9"
    }

    @Test
    fun `reports a reserved sector in a chain`() {
        // given
        val shell = shellEnvironment()
        val directory = directory(listOf(ipe(0x123)), listOf(0, 2, 3))
        val sectors = sectors(shell)

        // when
        val result = assembleIpeData(shell, directory, sectors)

        // then
        result shouldContainExactly
            listOf(
                ItsoIpeData.Failure(
                    0,
                    ipe(0x123),
                    ItsoIpeFailureReason.ReservedSector,
                    "SCT(1) = 0",
                ),
            )
    }

    @Test
    fun `reports an erased sector`() {
        // given
        val shell = shellEnvironment()
        val directory = directory(listOf(ipe(0x123)), listOf(1, 2, 3))
        val sectors = sectors(shell, 1 to "FF".repeat(shell.sectorSize))

        // when
        val result = assembleIpeData(shell, directory, sectors)

        // then
        result shouldContainExactly
            listOf(
                ItsoIpeData.Failure(
                    0,
                    ipe(0x123),
                    ItsoIpeFailureReason.ErasedSector,
                    "sector 1 is erased",
                ),
            )
    }

    @Test
    fun `reports a truncated sector`() {
        // given
        val shell = shellEnvironment()
        val directory = directory(listOf(ipe(0x123)), listOf(1, 2, 3))
        val sectors = sectors(shell, 1 to "FFAABB")

        // when
        val result = assembleIpeData(shell, directory, sectors)

        // then
        result shouldContainExactly
            listOf(
                ItsoIpeData.Failure(
                    0,
                    ipe(0x123),
                    ItsoIpeFailureReason.TruncatedSector,
                    "sector 1 has 3 bytes",
                ),
            )
    }

    @Test
    fun `reports a cycle in a sector chain`() {
        // given
        val shell = shellEnvironment()
        val directory = directory(listOf(ipe(0x123)), listOf(2, 1, 0))
        val sectors =
            sectors(
                shell,
                1 to "1122334455667700",
                2 to "8899AABBCCDDEE00",
            )

        // when
        val result = assembleIpeData(shell, directory, sectors)

        // then
        result shouldContainExactly
            listOf(
                ItsoIpeData.Failure(
                    0,
                    ipe(0x123),
                    ItsoIpeFailureReason.Cycle,
                    "sector 1 revisited",
                ),
            )
    }

    @Test
    fun `reports a sector reused by two ipes`() {
        // given
        val shell = shellEnvironment()
        val directory = directory(listOf(ipe(0x111), ipe(0x222)), listOf(3, 3, 5))
        val sectors =
            sectors(
                shell,
                1 to "AABBCCDDEEFF0000",
                3 to "0011223344556600",
            )

        // when
        val result = assembleIpeData(shell, directory, sectors)

        // then
        result shouldContainExactly
            listOf(
                ItsoIpeData.Success(
                    0,
                    ipe(0x111),
                    "AABBCCDDEEFF00000011223344556600".hexToByteString(),
                ),
                ItsoIpeData.Failure(
                    1,
                    ipe(0x222),
                    ItsoIpeFailureReason.DuplicateSector,
                    "sector 3 reused",
                ),
            )
    }

    @Test
    fun `reports an entry without a sector chain table start sector`() {
        // given
        val shell = shellEnvironment()
        val directory =
            directory(listOf(ipe(0x111), ipe(0x222), ipe(0x333), ipe(0x444)), listOf(1, 2, 3))
        val sectors = sectors(shell)

        // when
        val result = assembleIpeData(shell, directory, sectors)

        // then
        result.filterIsInstance<ItsoIpeData.Success>().map { it.entryIndex } shouldContainExactly
            listOf(0, 1, 2)
        result.filterIsInstance<ItsoIpeData.Failure>().map { it.reason } shouldContainExactly
            listOf(ItsoIpeFailureReason.MissingTableEntry)
    }

    @Test
    fun `rejects a chain table size inconsistent with the shell`() {
        // given
        val shell = shellEnvironment(sectorChainTableSize = 3)
        val directory = directory(listOf(ipe(0x123)), listOf(1, 2, 3))
        val sectors = sectors(shell)

        // when/then
        val exception =
            shouldThrow<IllegalArgumentException> {
                assembleIpeData(shell, directory, sectors)
            }
        exception.message shouldContain "table size 3, expected 2"
    }

    @Test
    fun `rejects a shell with no data sectors`() {
        // given
        val shell = shellEnvironment(sectorCount = 3, sectorChainTableSize = 0)
        val directory = directory(listOf(ipe(0x123)), emptyList())
        val sectors = sectors(shell)

        // when/then
        val exception =
            shouldThrow<IllegalArgumentException> {
                assembleIpeData(shell, directory, sectors)
            }
        exception.message shouldContain "no data sectors"
    }

    @Test
    fun `rejects an invalid sector size`() {
        // given
        val shell = shellEnvironment().copy(sectorSize = 0)
        val directory = directory(listOf(ipe(0x123)), listOf(1, 2, 3))
        val sectors = sectors(shell)

        // when/then
        val exception =
            shouldThrow<IllegalArgumentException> {
                assembleIpeData(shell, directory, sectors)
            }
        exception.message shouldContain "invalid sector size"
    }

    @Test
    fun `rejects a sector count mismatch`() {
        // given
        val shell = shellEnvironment()
        val directory = directory(listOf(ipe(0x123)), listOf(1, 2, 3))
        val sectors = sectors(shell).dropLast(1)

        // when/then
        val exception =
            shouldThrow<IllegalArgumentException> {
                assembleIpeData(shell, directory, sectors)
            }
        exception.message shouldContain "shell has 5 sectors"
    }

    @Test
    fun `rejects an incomplete chain table`() {
        // given
        val shell = shellEnvironment()
        val directory = directory(listOf(ipe(0x123)), listOf(1, 2))
        val sectors = sectors(shell)

        // when/then
        val exception =
            shouldThrow<IllegalArgumentException> {
                assembleIpeData(shell, directory, sectors)
            }
        exception.message shouldContain "table has 2 entries, expected 3"
    }

    private fun shellEnvironment(
        sectorCount: Int = 6,
        sectorChainTableSize: Int = 2,
    ) = ItsoShellEnvironmentDataGroup(
        shellLength = 6,
        shellBitMap = 1,
        shellFormatRevision = 1,
        isrn = Isrn("633597", "0001", "0000001", "4"),
        fvc = "02",
        ksc = "0A",
        kvc = "03",
        expiryDate =
            ItsoDate.Valid(
                date = LocalDate.of(2018, 11, 21),
                rawBits = 0x1F3A,
            ),
        sectorSize = 8,
        sectorCount = sectorCount,
        directoryEntryCount = 4,
        sectorChainTableSize = sectorChainTableSize,
        seCrc = "1234",
    )

    private fun directory(
        entries: List<ItsoDirectoryEntry>,
        table: List<Int>,
    ) = ItsoDirectoryDataGroup(
        directoryLength = 0,
        directoryBitMap = 0,
        shellBlocked = false,
        directoryFormatRevision = 1,
        entries = entries,
        sectorChainTable = table,
        sequenceNumber = 42,
        instanceId = DirectoryInstanceId(5, 3, "01020304"),
        seal = "0011223344556677",
    )

    private fun ipe(oid: Int) =
        ItsoDirectoryEntry.Ipe(
            oidExtensionFlag = false,
            oid = oid,
            type = 2,
            subType = 5,
            valueGroupPresent = true,
            iinInIpeDataset = false,
            expiryDate = ItsoDate.Invalid(0),
        )

    private fun log() =
        ItsoDirectoryEntry.Log(
            pointerFlag = false,
            pointer = 0,
            entryExitIndicator = 0,
            dateTimeStamp = ItsoDateTime.Invalid(0),
            recordOffset = 0,
            passbackTime = 0,
        )

    private fun sectors(
        shell: ItsoShellEnvironmentDataGroup,
        vararg overrides: Pair<Int, String>,
    ): List<ByteString> {
        val hex = MutableList(shell.sectorCount) { "00".repeat(shell.sectorSize) }
        overrides.forEach { (index, content) -> hex[index] = content }
        return hex.map { it.hexToByteString() }
    }
}

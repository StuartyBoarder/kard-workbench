package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.itso.api.DirectoryInstanceId
import io.github.stuartyboarder.kardworkbench.itso.api.Isrn
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDate
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDateTime
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDirectoryDataGroup
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDirectoryEntry
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoIpeData
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoIpeFailureReason
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoIpeParseFailureReason
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoIpeTyp16
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoShellEnvironmentDataGroup
import io.github.stuartyboarder.kardworkbench.util.toHex
import io.kotest.assertions.assertSoftly
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeTypeOf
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
            listOf(
                ItsoIpeData.UnparsedIpeData(
                    0,
                    ipe(0x123),
                    "AABBCCDDEEFF0000".hexToByteString(),
                    ItsoIpeParseFailureReason.UnsupportedTyp,
                ),
            )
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
                ItsoIpeData.UnparsedIpeData(
                    entryIndex = 0,
                    entry = ipe(0x123),
                    payload = "11223344556677008899AABBCCDDEE00".hexToByteString(),
                    reason = ItsoIpeParseFailureReason.UnsupportedTyp,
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
            listOf(
                ItsoIpeData.UnparsedIpeData(
                    0,
                    ipe(0x123),
                    "AABBCCDDEEFF0000".hexToByteString(),
                    ItsoIpeParseFailureReason.UnsupportedTyp,
                ),
            )
    }

    @Test
    fun `ends a chain at a free sector marker`() {
        // given
        val shell = shellEnvironment()
        val directory = directory(listOf(ipe(0x123)), listOf(2, 0, 3))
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
                ItsoIpeData.UnparsedIpeData(
                    entryIndex = 0,
                    entry = ipe(0x123),
                    payload = "11223344556677008899AABBCCDDEE00".hexToByteString(),
                    reason = ItsoIpeParseFailureReason.UnsupportedTyp,
                ),
            )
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
                ItsoIpeData.UnparsedIpeData(
                    0,
                    ipe(0x111),
                    "AABBCCDDEEFF0000".hexToByteString(),
                    ItsoIpeParseFailureReason.UnsupportedTyp,
                ),
                ItsoIpeData.UnparsedIpeData(
                    3,
                    ipe(0x222),
                    "0011223344556600".hexToByteString(),
                    ItsoIpeParseFailureReason.UnsupportedTyp,
                ),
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
        assertSoftly {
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
    }

    @Test
    fun `skips an ipe with a free start sector`() {
        // given
        val shell = shellEnvironment()
        val directory = directory(listOf(ipe(0x123)), listOf(0, 2, 3))
        val sectors = sectors(shell)

        // when
        val result = assembleIpeData(shell, directory, sectors)

        // then
        result.shouldBeEmpty()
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
    fun `reports an entry without a sector chain table start sector`() {
        // given
        val shell = shellEnvironment()
        val directory =
            directory(listOf(ipe(0x111), ipe(0x222), ipe(0x333), ipe(0x444)), listOf(1, 2, 3))
        val sectors = sectors(shell)

        // when
        val result = assembleIpeData(shell, directory, sectors)

        // then
        assertSoftly {
            result
                .filterIsInstance<ItsoIpeData.UnparsedIpeData>()
                .map { it.entryIndex } shouldContainExactly listOf(0, 1, 2)
            result
                .filterIsInstance<ItsoIpeData.Failure>()
                .map { it.reason } shouldContainExactly listOf(ItsoIpeFailureReason.MissingTableEntry)
        }
    }

    @Test
    fun `parses a typ 16 ipe while assembling the data`() {
        // given
        val payload = typ16Ifr2NoOptional()
        val shell = shellEnvironment(sectorSize = payload.size)
        val directory = directory(listOf(typ16IpeEntry()), listOf(1, 2, 3))
        val sectors = sectors(shell, 1 to payload.toHex())

        // when
        val result = assembleIpeData(shell, directory, sectors)

        // then
        assertSoftly {
            val parsed = result.single().shouldBeTypeOf<ItsoIpeTyp16>()
            parsed.entryIndex shouldBe 0
            parsed.entry.type shouldBe 16
            parsed.entitlementExpiryDate.toString() shouldBe "2002-06-24 (07D0)"
        }
    }

    @Test
    fun `keeps a malformed typ 16 ipe unparsed with its reason`() {
        // given
        val bytes = typ16Ifr2NoOptional().toByteArray()
        bytes[1] = ((bytes[1].toInt() and 0xF0) or 0x03).toByte()
        val payload = ByteString(*bytes)
        val shell = shellEnvironment(sectorSize = payload.size)
        val directory = directory(listOf(typ16IpeEntry()), listOf(1, 2, 3))
        val sectors = sectors(shell, 1 to payload.toHex())
        val warnings = mutableListOf<String>()

        // when
        val result = assembleIpeData(shell, directory, sectors) { warnings.add(it) }

        // then
        assertSoftly {
            val unparsed = result.single().shouldBeTypeOf<ItsoIpeData.UnparsedIpeData>()
            unparsed.reason shouldBe ItsoIpeParseFailureReason.UnsupportedFormatRevision
            warnings shouldContainExactly
                listOf("TYP 16 IPE 0 was not parsed: unsupported IPEFormatRevision 3")
        }
    }

    private fun shellEnvironment(
        sectorCount: Int = 6,
        sectorChainTableSize: Int = 2,
        sectorSize: Int = 8,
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
        sectorSize = sectorSize,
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

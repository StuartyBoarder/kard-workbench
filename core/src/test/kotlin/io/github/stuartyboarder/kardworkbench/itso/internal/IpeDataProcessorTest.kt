package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.itso.api.DirectoryDataGroup
import io.github.stuartyboarder.kardworkbench.itso.api.DirectoryEntry
import io.github.stuartyboarder.kardworkbench.itso.api.DirectoryInstanceId
import io.github.stuartyboarder.kardworkbench.itso.api.IpeData
import io.github.stuartyboarder.kardworkbench.itso.api.IpeFailureReason
import io.github.stuartyboarder.kardworkbench.itso.api.IpeParseFailureReason
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp14
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp16
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp2
import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp22
import io.github.stuartyboarder.kardworkbench.itso.api.Isrn
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDate
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDateTime
import io.github.stuartyboarder.kardworkbench.itso.api.ShellEnvironmentDataGroup
import io.github.stuartyboarder.kardworkbench.itso.internal.DateDecoder.decodeDate
import io.kotest.assertions.assertSoftly
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeTypeOf
import kotlinx.datetime.LocalDate
import kotlinx.io.bytestring.ByteString
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class IpeDataProcessorTest {
    @Test
    fun `assembles a single-sector ipe payload`() {
        // given
        val shell = shellEnvironment()
        val directory = directory(listOf(ipeDirEntry(0x123)), listOf(1, 2, 3))
        val sectors = sectors(shell, 1 to ipeBytes(32))

        // when
        val result = sectors.assembleIpeData(shell, directory)

        // then
        result shouldContainExactly
            listOf(
                IpeData.UnparsedIpeData(
                    0,
                    ipeDirEntry(0x123),
                    ipeBytes(32),
                    IpeParseFailureReason.UnsupportedTyp,
                ),
            )
    }

    @Test
    fun `assembles sectors of a multi-sector chain in order`() {
        // given
        val shell = shellEnvironment()
        val directory = directory(listOf(ipeDirEntry(0x123)), listOf(3, 0, 5))
        val ipeBytes = ipeBytes(32)
        val sectors =
            sectors(
                shell,
                1 to ipeBytes.substring(0, 16),
                3 to ipeBytes.substring(16),
            )

        // when
        val result = sectors.assembleIpeData(shell, directory)

        // then
        result shouldContainExactly
            listOf(
                IpeData.UnparsedIpeData(
                    entryIndex = 0,
                    entry = ipeDirEntry(0x123),
                    payload = ipeBytes,
                    reason = IpeParseFailureReason.UnsupportedTyp,
                ),
            )
    }

    @Test
    fun `ends a chain at the blocked sector marker`() {
        // given
        val shell = shellEnvironment()
        val directory = directory(listOf(ipeDirEntry(0x123)), listOf(4, 2, 3))
        val sectors = sectors(shell, 1 to ipeBytes(32))

        // when
        val result = sectors.assembleIpeData(shell, directory)

        // then
        result shouldContainExactly
            listOf(
                IpeData.UnparsedIpeData(
                    0,
                    ipeDirEntry(0x123),
                    ipeBytes(32),
                    IpeParseFailureReason.UnsupportedTyp,
                ),
            )
    }

    @Test
    fun `ends a chain at a free sector marker`() {
        // given
        val shell = shellEnvironment()
        val directory = directory(listOf(ipeDirEntry(0x123)), listOf(2, 0, 3))
        val ipeBytes = ipeBytes(32)
        val sectors =
            sectors(
                shell,
                1 to ipeBytes.substring(0, 16),
                2 to ipeBytes.substring(16),
            )

        // when
        val result = sectors.assembleIpeData(shell, directory)

        // then
        result shouldContainExactly
            listOf(
                IpeData.UnparsedIpeData(
                    entryIndex = 0,
                    entry = ipeDirEntry(0x123),
                    payload = ipeBytes,
                    reason = IpeParseFailureReason.UnsupportedTyp,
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
                listOf(ipeDirEntry(0x111), DirectoryEntry.Empty, log(), ipeDirEntry(0x222)),
                listOf(1, 0, 0, 4, 0, 0, 0),
            )
        val ipeBytesA = ipeBytes(32, 0x0A)
        val ipeBytesB = ipeBytes(32, 0x0B)
        val sectors =
            sectors(
                shell,
                1 to ipeBytesA,
                4 to ipeBytesB,
            )

        // when
        val result = sectors.assembleIpeData(shell, directory)

        // then
        result shouldContainExactly
            listOf(
                IpeData.UnparsedIpeData(
                    0,
                    ipeDirEntry(0x111),
                    ipeBytesA,
                    IpeParseFailureReason.UnsupportedTyp,
                ),
                IpeData.UnparsedIpeData(
                    3,
                    ipeDirEntry(0x222),
                    ipeBytesB,
                    IpeParseFailureReason.UnsupportedTyp,
                ),
            )
    }

    @Test
    fun `reports an out-of-range sector number`() {
        // given
        val shell = shellEnvironment()
        val directory = directory(listOf(ipeDirEntry(0x123)), listOf(9, 2, 3))
        val sectors = sectors(shell)

        // when
        val result = sectors.assembleIpeData(shell, directory)

        // then
        result shouldContainExactly
            listOf(
                IpeData.Failure(
                    0,
                    ipeDirEntry(0x123),
                    IpeFailureReason.OutOfRangeSector,
                    "invalid sector 9",
                ),
            )
    }

    @Test
    fun `skips an ipe with a free start sector`() {
        // given
        val shell = shellEnvironment()
        val directory = directory(listOf(ipeDirEntry(0x123)), listOf(0, 2, 3))
        val sectors = sectors(shell)

        // when
        val result = sectors.assembleIpeData(shell, directory)

        // then
        result.shouldBeEmpty()
    }

    @Test
    fun `reports a cycle in a sector chain`() {
        // given
        val shell = shellEnvironment()
        val directory = directory(listOf(ipeDirEntry(0x123)), listOf(2, 1, 0))
        val sectors = sectors(shell)

        // when
        val result = sectors.assembleIpeData(shell, directory)

        // then
        result shouldContainExactly
            listOf(
                IpeData.Failure(
                    0,
                    ipeDirEntry(0x123),
                    IpeFailureReason.Cycle,
                    "sector 1 revisited",
                ),
            )
    }

    @Test
    fun `reports an entry without a sector chain table start sector`() {
        // given
        val shell = shellEnvironment()
        val directory =
            directory(
                listOf(ipeDirEntry(0x111), ipeDirEntry(0x222), ipeDirEntry(0x333), ipeDirEntry(0x444)),
                listOf(1, 2, 3),
            )
        val sectors = sectors(shell)

        // when
        val result = sectors.assembleIpeData(shell, directory)

        // then
        assertSoftly {
            result
                .filterIsInstance<IpeData.UnparsedIpeData>()
                .map { it.entryIndex } shouldContainExactly listOf(0, 1, 2)
            result
                .filterIsInstance<IpeData.Failure>()
                .map { it.reason } shouldContainExactly listOf(IpeFailureReason.MissingTableEntry)
        }
    }

    @Test
    fun `parses a typ 16 ipe while assembling the data`() {
        // given
        val payload = typ16Ifr2NoOptional()
        val shell = shellEnvironment(sectorSize = payload.size)
        val directory = directory(listOf(typ16IpeEntry()), listOf(1, 2, 3))
        val sectors = sectors(shell, 1 to payload)

        // when
        val result = sectors.assembleIpeData(shell, directory)

        // then
        val parsed = result.single().shouldBeTypeOf<IpeTyp16>()
        assertSoftly(parsed) {
            entryIndex shouldBe 0
            entry.typ shouldBe 16
            entitlementExpiryDate.toString() shouldBe "2002-06-24 (07D0)"
        }
    }

    @Test
    fun `parses a typ 14 ipe while assembling the data`() {
        // given
        val payload = typ14Ifr2NoOptional()
        val shell = shellEnvironment(sectorSize = payload.size)
        val directory = directory(listOf(typ14IpeEntry()), listOf(1, 2, 3))
        val sectors = sectors(shell, 1 to payload)

        // when
        val result = sectors.assembleIpeData(shell, directory)

        // then
        val parsed = result.single().shouldBeTypeOf<IpeTyp14>()
        assertSoftly(parsed) {
            entryIndex shouldBe 0
            entry.typ shouldBe 14
            ipeHeader.formatRevision shouldBe 2
            entitlementStartDate shouldBe TYP14_ENTITLEMENT_START_DATE.decodeDate()
            entitlementExpiryDate shouldBe TYP14_ENTITLEMENT_EXPIRY_DATE.decodeDate()
        }
    }

    @Test
    fun `parses a typ 22 ipe while assembling the data`() {
        // given
        val payload = typ22Ifr1NoOptional()
        val shell = shellEnvironment(sectorSize = payload.size)
        val directory = directory(listOf(typ22IpeEntry()), listOf(1, 2, 3))
        val sectors = sectors(shell, 1 to payload)

        // when
        val result = sectors.assembleIpeData(shell, directory)

        // then
        val parsed = result.single().shouldBeTypeOf<IpeTyp22>()
        assertSoftly(parsed) {
            entryIndex shouldBe 0
            entry.typ shouldBe 22
            ipeHeader.formatRevision shouldBe 1
            typ22Flags.transferable shouldBe true
            productRetailer shouldBe 0x1234
        }
    }

    @Test
    fun `parses a typ 2 ipe while assembling the data`() {
        // given
        val payload = typ2Payload(flags = 0x20)
        val shell = shellEnvironment(sectorSize = payload.size)
        val directory = directory(listOf(typ2IpeEntry()), listOf(1, 2, 3))
        val sectors = sectors(shell, 1 to payload)

        // when
        val result = sectors.assembleIpeData(shell, directory)

        // then
        val parsed = result.single().shouldBeTypeOf<IpeTyp2>()
        assertSoftly(parsed) {
            entryIndex shouldBe 0
            entry.typ shouldBe 2
            ipeHeader.formatRevision shouldBe 1
            typ2Flags.printTicket shouldBe true
            productRetailer shouldBe TYP2_PRODUCT_RETAILER
            threshold shouldBe TYP2_THRESHOLD
        }
    }

    @Nested
    inner class CombineIpeSectorsTest {
        @Test
        fun `handles an ipe that fits in a single sector`() {
            // given
            val ipeBytes = ipeBytes(32)
            val sectors = listOf(ipeBytes)

            // when
            val result = sectors.combineIpeSectors()

            // then
            result shouldContainExactly listOf(ipeBytes)
        }

        @Test
        fun `handles an ipe that spans multiple sectors`() {
            // given
            val ipeBytes = ipeBytes(32)
            val sectors = listOf(ipeBytes.substring(0, 16), ipeBytes.substring(16))

            // when
            val result = sectors.combineIpeSectors()

            // then
            result shouldContainExactly listOf(ipeBytes)
        }

        @Test
        fun `truncates padding`() {
            // given
            val ipeBytes = ipeBytes(32, endSentinel = 0x0A, padding = 12)
            val sectors = listOf(ipeBytes)

            // when
            val result = sectors.combineIpeSectors()

            // then
            result shouldContainExactly listOf(ipeBytes.substring(0, 32))
            result[0][31] shouldBe 0x0A.toByte()
        }

        @Test
        fun `handles an ipe with single vrdg that fits in a single sector`() {
            // given
            val ipeBytes = ipeBytes(32, endSentinel = 0x0A)
            val vrdgBytes = ipeBytes(32, endSentinel = 0x0B)
            val sectors = listOf(ipeBytes, vrdgBytes)

            // when
            val result = sectors.combineIpeSectors()

            // then
            result shouldContainExactly listOf(ipeBytes, vrdgBytes)
            result[0][31] shouldBe 0x0A.toByte()
            result[1][31] shouldBe 0x0B.toByte()
        }

        @Test
        fun `handles an ipe with single vrdg that spans multiple sectors`() {
            // given
            val ipeBytes = ipeBytes(32, endSentinel = 0x0A)
            val vrdgBytes = ipeBytes(32, endSentinel = 0x0B)
            val sectors = listOf(ipeBytes, vrdgBytes.substring(0, 12), vrdgBytes.substring(12))

            // when
            val result = sectors.combineIpeSectors()

            // then
            result shouldContainExactly listOf(ipeBytes, vrdgBytes)
            result[0][31] shouldBe 0x0A.toByte()
            result[1][31] shouldBe 0x0B.toByte()
        }

        @Test
        fun `drops an incomplete trailing group`() {
            // given
            val complete = ipeBytes(32, endSentinel = 0x0A)
            val truncated = ipeBytes(32, endSentinel = 0x0B).substring(0, 16)

            // expect
            shouldThrow<IllegalStateException> {
                listOf(complete, truncated).combineIpeSectors()
            }
        }
    }

    private fun shellEnvironment(
        sectorCount: Int = 6,
        sectorChainTableSize: Int = 2,
        sectorSize: Int = 32,
    ) = ShellEnvironmentDataGroup(
        shellLength = 6,
        shellBitMap = 1,
        shellFormatRevision = 1,
        isrn = Isrn("633597", "0001", "0000001", "4"),
        fvc = "02",
        ksc = "0A",
        kvc = "03",
        expiryDate =
            ItsoDate.Valid(
                date = LocalDate(2018, 11, 21),
                rawBits = 0x1F3A,
            ),
        sectorSize = sectorSize,
        sectorCount = sectorCount,
        directoryEntryCount = 4,
        sectorChainTableSize = sectorChainTableSize,
        seCrc = "1234",
    )

    private fun directory(
        entries: List<DirectoryEntry>,
        table: List<Int>,
    ) = DirectoryDataGroup(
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

    private fun log() =
        DirectoryEntry.Log(
            pointerFlag = false,
            pointer = 0,
            entryExitIndicator = 0,
            dateTimeStamp = ItsoDateTime.Invalid(0),
            recordOffset = 0,
            passbackTime = 0,
        )

    private fun sectors(
        shell: ShellEnvironmentDataGroup,
        vararg overrides: Pair<Int, ByteString>,
    ): List<ByteString> {
        val sectors = MutableList(shell.sectorCount) { ipeBytes(shell.sectorSize) }
        overrides.forEach { (index, content) -> sectors[index] = content }
        return sectors
    }
}

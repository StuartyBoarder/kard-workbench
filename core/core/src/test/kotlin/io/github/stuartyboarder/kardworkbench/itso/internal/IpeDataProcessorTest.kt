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
import io.kotest.assertions.assertSoftly
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeTypeOf
import kotlinx.datetime.LocalDate
import kotlinx.io.bytestring.ByteString
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class IpeDataProcessorTest {
    @Nested
    inner class AssembleIpeDataTest {
        @Test
        fun `assembles a single-sector ipe payload`() {
            // given
            val payload = ipeBytes(32)
            val sectors = mapOf(1 to payload)

            // when
            val result = assembleIpeData(ipeDirEntry(0x123), sectors)

            // then
            result shouldContainExactly
                listOf(
                    IpeData.UnparsedIpeData(
                        0,
                        ipeDirEntry(0x123),
                        payload,
                        IpeParseFailureReason.UnsupportedTyp,
                    ),
                )
        }

        @Test
        fun `assembles sectors of a multi-sector chain in order`() {
            // given
            val payload = ipeBytes(32)
            val sectors =
                mapOf(
                    1 to payload.substring(0, 16),
                    3 to payload.substring(16),
                )

            // when
            val result = assembleIpeData(ipeDirEntry(0x123), sectors)

            // then
            result shouldContainExactly
                listOf(
                    IpeData.UnparsedIpeData(
                        entryIndex = 0,
                        entry = ipeDirEntry(0x123),
                        payload = payload,
                        reason = IpeParseFailureReason.UnsupportedTyp,
                    ),
                )
        }

        @Test
        fun `returns an invalid chain failure unchanged`() {
            // given
            val failure =
                IpeData.Failure(0, ipeDirEntry(0x123), IpeFailureReason.Cycle, "sector 1 revisited")

            // when
            val result = IpeDataProcessorAdapter().assembleIpeData(listOf(IpeSectorChain.Invalid(failure)), emptyMap())

            // then
            result shouldContainExactly listOf(failure)
        }

        @Test
        fun `parses a typ 16 ipe while assembling the data`() {
            // given
            val sectors = mapOf(1 to typ16Ifr2NoOptional())

            // when
            val result = assembleIpeData(typ16IpeEntry(), sectors)

            // then
            result.single().shouldBeTypeOf<IpeTyp16>()
        }

        @Test
        fun `parses a typ 14 ipe while assembling the data`() {
            // given
            val sectors = mapOf(1 to typ14Ifr2NoOptional())

            // when
            val result = assembleIpeData(typ14IpeEntry(), sectors)

            // then
            result.single().shouldBeTypeOf<IpeTyp14>()
        }

        @Test
        fun `parses a typ 22 ipe while assembling the data`() {
            // given
            val sectors = mapOf(1 to typ22Ifr1NoOptional())

            // when
            val result = assembleIpeData(typ22IpeEntry(), sectors)

            // then
            result.single().shouldBeTypeOf<IpeTyp22>()
        }

        @Test
        fun `parses a typ 2 ipe while assembling the data`() {
            // given
            val sectors = mapOf(1 to typ2Payload())

            // when
            val result = assembleIpeData(typ2IpeEntry(), sectors)

            // then
            result.single().shouldBeTypeOf<IpeTyp2>()
        }

        private fun assembleIpeData(
            entry: DirectoryEntry.Ipe,
            sectors: Map<Int, ByteString>,
        ) = IpeDataProcessorAdapter().assembleIpeData(
            listOf(
                IpeSectorChain.Valid(
                    entryIndex = 0,
                    entry = entry,
                    sectorNumbers = sectors.keys.toList(),
                ),
            ),
            sectors,
        )
    }

    @Nested
    inner class IpeSectorChainsTest {
        @Test
        fun `collects sector numbers in chain order`() {
            // given
            val shell = shellEnvironment()
            val directory = directory(listOf(ipeDirEntry(0x111)), listOf(3, 0, 5))

            // expect
            ipeSectorChains(directory, shell).requiredSectorNumbers() shouldContainExactly listOf(1, 3)
        }

        @Test
        fun `collects each sector number once across chains`() {
            // given
            val shell = shellEnvironment()
            val directory =
                directory(
                    listOf(ipeDirEntry(0x111), ipeDirEntry(0x222)),
                    listOf(2, 3, 0),
                )

            // expect
            ipeSectorChains(directory, shell).requiredSectorNumbers() shouldContainExactly listOf(1, 2, 3)
        }

        @Test
        fun `ends a chain at the blocked sector marker`() {
            // given
            val shell = shellEnvironment()
            val directory = directory(listOf(ipeDirEntry(0x123)), listOf(4, 0, 0))

            // expect
            val chain = ipeSectorChains(directory, shell).single().shouldBeTypeOf<IpeSectorChain.Valid>()
            chain.sectorNumbers shouldContainExactly listOf(1)
        }

        @Test
        fun `ends a chain at a free sector marker`() {
            // given
            val shell = shellEnvironment()
            val directory = directory(listOf(ipeDirEntry(0x123)), listOf(2, 0, 0))

            // expect
            val chain = ipeSectorChains(directory, shell).single().shouldBeTypeOf<IpeSectorChain.Valid>()
            chain.sectorNumbers shouldContainExactly listOf(1, 2)
        }

        @Test
        fun `skips an ipe with a free start sector`() {
            // given
            val shell = shellEnvironment()
            val directory = directory(listOf(ipeDirEntry(0x123)), listOf(0, 2, 3))

            // expect
            ipeSectorChains(directory, shell).shouldBeEmpty()
        }

        @Test
        fun `reports an out-of-range sector number`() {
            // given
            val shell = shellEnvironment()
            val directory = directory(listOf(ipeDirEntry(0x123)), listOf(9, 2, 3))

            // expect
            val failure = ipeSectorChains(directory, shell).single().shouldBeTypeOf<IpeSectorChain.Invalid>().failure
            assertSoftly(failure) {
                reason shouldBe IpeFailureReason.OutOfRangeSector
                detail shouldBe "invalid sector 9"
            }
        }

        @Test
        fun `reports a cycle in a sector chain`() {
            // given
            val shell = shellEnvironment()
            val directory = directory(listOf(ipeDirEntry(0x123)), listOf(2, 1, 0))

            // expect
            val failure = ipeSectorChains(directory, shell).single().shouldBeTypeOf<IpeSectorChain.Invalid>().failure
            assertSoftly(failure) {
                reason shouldBe IpeFailureReason.Cycle
                detail shouldBe "sector 1 revisited"
            }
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

            // when
            val chains = ipeSectorChains(directory, shell)

            // then
            chains
                .filterIsInstance<IpeSectorChain.Valid>()
                .map { it.entryIndex } shouldContainExactly listOf(0, 1, 2)
            val failure = chains.filterIsInstance<IpeSectorChain.Invalid>().single().failure
            assertSoftly(failure) {
                entryIndex shouldBe 3
                reason shouldBe IpeFailureReason.MissingTableEntry
                detail shouldBe "no SCT entry for sector 4"
            }
        }

        @Test
        fun `ignores empty and log entries`() {
            // given
            val shell = shellEnvironment()
            val directory = directory(listOf(DirectoryEntry.Empty, log()), listOf(1, 2, 3))

            // expect
            ipeSectorChains(directory, shell).shouldBeEmpty()
        }

        private fun ipeSectorChains(
            directoryDataGroup: DirectoryDataGroup,
            shellEnvironmentDataGroup: ShellEnvironmentDataGroup,
        ): List<IpeSectorChain> =
            IpeDataProcessorAdapter().ipeSectorChains(directoryDataGroup, shellEnvironmentDataGroup)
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
            result.dataGroups() shouldContainExactly listOf(ipeBytes)
        }

        @Test
        fun `handles an ipe that spans multiple sectors`() {
            // given
            val ipeBytes = ipeBytes(32)
            val sectors = listOf(ipeBytes.substring(0, 16), ipeBytes.substring(16))

            // when
            val result = sectors.combineIpeSectors()

            // then
            result.dataGroups() shouldContainExactly listOf(ipeBytes)
        }

        @Test
        fun `truncates padding`() {
            // given
            val ipeBytes = ipeBytes(32, endSentinel = 0x0A, padding = 12)
            val sectors = listOf(ipeBytes)

            // when
            val result = sectors.combineIpeSectors()

            // then
            result.dataGroups() shouldContainExactly listOf(ipeBytes.substring(0, 32))
            result.dataGroups()[0][31] shouldBe 0x0A.toByte()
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
            result.dataGroups() shouldContainExactly listOf(ipeBytes, vrdgBytes)
            result.dataGroups()[0][31] shouldBe 0x0A.toByte()
            result.dataGroups()[1][31] shouldBe 0x0B.toByte()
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
            result.dataGroups() shouldContainExactly listOf(ipeBytes, vrdgBytes)
            result.dataGroups()[0][31] shouldBe 0x0A.toByte()
            result.dataGroups()[1][31] shouldBe 0x0B.toByte()
        }

        @Test
        fun `sizes a value group as VGLength plus InstanceID and Seal`() {
            // given VGLength 5 (20 bytes) + 8 byte InstanceID + 8 byte Seal, then sector padding
            val ipeBytes = ipeBytes(32, endSentinel = 0x0A)
            val vrdgBytes = ipeBytes(36, endSentinel = 0x0B, padding = 12)

            // when
            val result = listOf(ipeBytes, vrdgBytes).combineIpeSectors()

            // then
            result.dataGroups()[1] shouldBe vrdgBytes.substring(0, 36)
        }

        @Test
        fun `reports an incomplete trailing group`() {
            // given
            val complete = ipeBytes(32, endSentinel = 0x0A)
            val truncated = ipeBytes(32, endSentinel = 0x0B).substring(0, 16)

            // when
            val result = listOf(complete, truncated).combineIpeSectors()

            // then
            result.shouldBeTypeOf<CombinedIpeSectors.Invalid>().reason shouldBe IpeFailureReason.IncompleteChain
        }

        private fun CombinedIpeSectors.dataGroups() = shouldBeTypeOf<CombinedIpeSectors.Complete>().dataGroups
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
}

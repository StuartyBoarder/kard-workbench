package io.github.stuartyboarder.kardworkbench.emv.internal

import io.github.stuartyboarder.kardworkbench.api.LogItem
import io.github.stuartyboarder.kardworkbench.emv.api.ReadEmvCardResult
import io.github.stuartyboarder.kardworkbench.internal.CardLogAdapter
import io.github.stuartyboarder.kardworkbench.internal.KardReaderLogFake
import io.github.stuartyboarder.kardworkbench.reader.internal.ReaderManager
import io.github.stuartyboarder.kardworkbench.reader.internal.ReaderManagerFake
import io.github.stuartyboarder.kardworkbench.reader.internal.SendRawCommandResult
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainInOrder
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import io.kotest.matchers.types.shouldBeTypeOf
import kotlinx.io.bytestring.ByteString
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Test

private const val FULL_PAN = "4111111111111111"

class EmvOperationsTest {
    @Test
    fun `fake scripts a complete contactless card read`() {
        // given
        val fake = visaReaderManager()
        val log = CardLogAdapter()
        val lines = mutableListOf<String>()
        log.setSink { lines.add(it) }

        // when
        val result = EmvOperationsAdapter(log, fake).readCard()

        // then
        result.shouldBeTypeOf<ReadEmvCardResult.Success>()
        result.card.maskedPan shouldBe "411111******1111"
        result.card.type shouldBe "VISA"
        lines shouldContainInOrder listOf("PAN: 411111******1111", "Type: VISA")
        fake.sentCommands shouldContain "80A80000048302278000"
    }

    @Test
    fun `never exposes the full PAN in the result, its serialized form or the log`() {
        // given
        val log = CardLogAdapter()
        val lines = mutableListOf<String>()
        log.setSink { lines.add(it) }

        // when
        val result = EmvOperationsAdapter(log, visaReaderManager()).readCard()

        // then
        result.shouldBeTypeOf<ReadEmvCardResult.Success>()
        val serialized = Json.encodeToString(ReadEmvCardResult.Success.serializer(), result)
        result.toString() shouldNotContain FULL_PAN
        serialized shouldNotContain FULL_PAN
        lines.none { it.contains(FULL_PAN) } shouldBe true
    }

    @Test
    fun `logs EMV results when the EMV log item is enabled`() {
        // given
        val log = CardLogAdapter()
        val lines = mutableListOf<String>()
        log.setSink { lines.add(it) }
        log.setEnabled(LogItem.EMV, true)

        // when
        val result = EmvOperationsAdapter(log, visaReaderManager()).readCard()

        // then
        result.shouldBeTypeOf<ReadEmvCardResult.Success>()
        lines shouldContainInOrder listOf("PAN: 411111******1111", "Type: VISA")
    }

    @Test
    fun `suppresses EMV results when the EMV log item is disabled`() {
        // given
        val log = CardLogAdapter()
        val lines = mutableListOf<String>()
        log.setSink { lines.add(it) }
        log.setEnabled(LogItem.EMV, false)

        // when
        val result = EmvOperationsAdapter(log, visaReaderManager()).readCard()

        // then
        result.shouldBeTypeOf<ReadEmvCardResult.Success>()
        result.card.maskedPan.shouldNotBeNull()
        val emvLines =
            lines.filter {
                it.startsWith("PAN: ") || it.startsWith("Type: ")
            }
        emvLines.shouldBeEmpty()
    }

    @Test
    fun `reports a failed card read without logging`() {
        // given
        val log = KardReaderLogFake()
        val operations = EmvOperationsAdapter(log, failingReaderManager(IllegalStateException("no card")))

        // when
        val result = operations.readCard()

        // then
        result shouldBe ReadEmvCardResult.Failure("no card")
        log.lines.shouldBeEmpty()
    }

    @Test
    fun `reports an unexpected read failure without throwing`() {
        // given
        val log = KardReaderLogFake()
        val operations = EmvOperationsAdapter(log, failingReaderManager(IllegalStateException("boom")))

        // when
        val result = operations.readCard()

        // then
        result shouldBe ReadEmvCardResult.Failure("boom")
        log.lines.shouldBeEmpty()
    }

    @Test
    fun `reports not connected when reading without a card connection`() {
        val readerManager =
            object : ReaderManager by ReaderManagerFake() {
                override fun sendRawCommand(command: ByteString) = SendRawCommandResult.NotConnected
            }

        val result = EmvOperationsAdapter(KardReaderLogFake(), readerManager).readCard()

        result shouldBe ReadEmvCardResult.NotConnected
    }

    private fun visaReaderManager(): ReaderManagerFake =
        ReaderManagerFake(
            rawCommands =
                mapOf(
                    "00A404000E325041592E5359532E444446303100" to
                        "6F23840E325041592E5359532E4444463031A511BF0C0E610C4F07A00000000310108701019000",
                    "00A4040007A000000003101000" to
                        "6F1D8407A0000000031010A512500A564953412044454249549F38039F66029000",
                    "80A80000048302278000" to
                        "770E82022000940808010100100102019000",
                    "00B2010C00" to
                        "700F570D4111111111111111D2512101FF9000",
                    "00B2011400" to
                        "701B5F200F43415244484F4C4445522F544553545F24032912315F25032401019000",
                ),
        )

    private fun failingReaderManager(exception: Exception): ReaderManager =
        object : ReaderManager by ReaderManagerFake() {
            override fun sendRawCommand(command: ByteString): SendRawCommandResult = throw exception
        }
}

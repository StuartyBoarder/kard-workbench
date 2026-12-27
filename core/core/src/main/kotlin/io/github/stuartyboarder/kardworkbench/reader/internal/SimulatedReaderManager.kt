package io.github.stuartyboarder.kardworkbench.reader.internal

import io.github.stuartyboarder.kardworkbench.api.types.CardConnectionResult
import io.github.stuartyboarder.kardworkbench.api.types.ReaderListResult
import io.github.stuartyboarder.kardworkbench.api.types.ReaderWithCardResult
import io.github.stuartyboarder.kardworkbench.api.types.StatusWord
import io.github.stuartyboarder.kardworkbench.reader.api.APDU
import io.github.stuartyboarder.kardworkbench.reader.api.ReaderManager
import io.github.stuartyboarder.kardworkbench.reader.api.SendCommandResult
import io.github.stuartyboarder.kardworkbench.reader.api.SendRawCommandResult
import io.github.stuartyboarder.kardworkbench.util.toHex
import io.github.stuartyboarder.kardworkbench.util.toPaddedHex
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.hexToByteString

/**
 * Each simulated reader holds a different card, so connecting to a reader chooses which
 * card answers subsequent commands.
 */
internal class SimulatedReaderManager : ReaderManager {
    private enum class Card(
        val readerName: String,
    ) {
        ItsoCmd2("ITSO CMD2 Reader"),
        ItsoCmd7("ITSO CMD7 Reader"),
        Emv("EMV Reader"),
        Iso7816("ISO 7816 Reader"),
    }

    private var card = Card.ItsoCmd2

    private val atr = CardConnectionResult.Connected("3B00")

    private val iso7816Commands: Map<String, SendCommandResult> =
        mapOf(
            // Select
            select("0000") to success(),
            select("0006") to success(),
            // Read Binary
            readBinary("0000") to success("01".repeat(20)),
            readBinary("0014") to success("02".repeat(20)),
            readBinary("0028") to error(StatusWord.fromInt(0x6B00)),
            // Read Record
            readRecord(1) to success("01".repeat(5)),
            readRecord(2) to success("02".repeat(5)),
            readRecord(3) to error(StatusWord.RecordNotFound),
        )

    private val cmd7Commands: Map<String, SendCommandResult> =
        mapOf(
            SELECT_CMD7 to success(),
            readCmd7Sector(0) to success(shellHeader(7)),
            readCmd7Sector(1) to success(STR_DATA.hexToByteString()),
            readCmd7Sector(2) to success(ipeSector(0x40, lengthBlocks = 16)),
            readCmd7Sector(3) to success(ipeSector(0x80, lengthBlocks = 8)),
            readCmd7Sector(4) to success(STR_VRDG_A.hexToByteString()),
            readCmd7Sector(5) to success(STR_VRDG_B.hexToByteString()),
            // Hardware anti-tear uses only copy B, so S-2 holds no directory copy.
            readCmd7Sector(6) to success("00".repeat(ITSO_SECTOR_SIZE)),
            readCmd7Sector(7) to success(directoryCmd7),
        )

    private var selectedCmd2Path: String? = null

    private val cmd2SelectToSectorData =
        mapOf(
            selectPath("0100") to shellHeader(2),
            selectPath("0101") to STR_DATA.hexToByteString(),
            selectPath("0102") to ipeSector(0x40, lengthBlocks = 16),
            selectPath("0103") to ipeSector(0x80, lengthBlocks = 8),
            selectPath("0104") to STR_VRDG_A.hexToByteString(),
            selectPath("0105") to STR_VRDG_B.hexToByteString(),
            selectPath("0106") to directoryCmd2A,
            selectPath("0107") to directoryCmd2B,
        )

    private val emvCommands: Map<String, String> =
        mapOf(
            "00A404000E325041592E5359532E444446303100" to
                "6F23840E325041592E5359532E4444463031A511BF0C0E610C4F07A00000000310108701019000",
            "00A4040007A000000003101000" to "6F1E8407A0000000031010A513500B56495341204352454449549F38039F66029000",
            "80A80000048302278000" to "770E82022000940808010100100102019000",
            "00B2010C00" to "701557134111111111111111D291220111438780899F1F9000",
            "00B2011400" to "701B5F200F43415244484F4C4445522F544553545F24032912315F25032401019000",
        )

    override fun getReaderList(): ReaderListResult = ReaderListResult.Success(Card.entries.map { it.readerName })

    override fun getReaderWithCard(): ReaderWithCardResult = ReaderWithCardResult.Found(card.readerName)

    override fun connect(reader: String): CardConnectionResult {
        card =
            Card.entries.firstOrNull { it.readerName == reader }
                ?: return CardConnectionResult.NoCardPresent(reader)
        selectedCmd2Path = null
        return atr
    }

    override fun waitForCardInsert(
        reader: String,
        timeout: Long,
    ) = connect(reader)

    override fun sendCommand(apdu: APDU): SendCommandResult {
        val command = apdu.toHexString("")
        return when (card) {
            Card.ItsoCmd2 -> sendCmd2Command(command)
            Card.ItsoCmd7 -> cmd7Commands[command] ?: error()
            Card.Iso7816 -> iso7816Commands[command] ?: error()
            Card.Emv -> error()
        }
    }

    private fun sendCmd2Command(command: String): SendCommandResult =
        when (command) {
            SELECT_CMD2 -> {
                success()
            }
            READ_PARAM_EF -> {
                success("C10403028182C2020040C30101C4014BC50101C702DF10")
            }
            in cmd2SelectToSectorData -> {
                selectedCmd2Path = command
                success()
            }
            readBinary("8100") -> {
                selectedCmd2Path
                    ?.let(cmd2SelectToSectorData::get)
                    ?.let { success(it) }
                    ?: error()
            }
            else -> {
                error()
            }
        }

    override fun sendRawCommand(command: ByteString) =
        SendRawCommandResult.Success(
            command
                .toHex()
                .let { hex -> emvCommands[hex]?.takeIf { card == Card.Emv } ?: "6A82" }
                .hexToByteString(),
        )

    override fun reset() =
        atr.also {
            selectedCmd2Path = null
        }

    companion object {
        private const val INSTANCE_ID = "11111111111111111111111111111111"
        private const val STR_DATA =
            "1801ff12340001f403e8138800fa012c0fa000015123000000000000000000000000000000000000$INSTANCE_ID"
        private const val STR_VRDG_A =
            "2309" +
                "7004333333444444445501f403d5e5" +
                "7002333333444444445505dc03d5e5" +
                INSTANCE_ID
        private const val STR_VRDG_B =
            "2309" +
                "7003333333444444445503e803d5e5" +
                "1001333333444444445507d003d5e5" +
                INSTANCE_ID
        private const val ITSO_SECTOR_SIZE = 128

        // Packed 3-bit SCT entries for sectors 1..5: [4, 7, 7, 5, 7].
        private const val SECTOR_CHAIN_TABLE_CMD2 = "9FDE000000"

        // Packed 3-bit SCT entries for sectors 1..5: [4, 7, 7, 7, 0].
        private const val SECTOR_CHAIN_TABLE_CMD7 = "9FF0000000"

        private fun select(fid: String) = "00A4000002${fid}00"

        private const val SELECT_CMD2 = "00A404000BA0000002164954534F2D3100"

        private const val READ_PARAM_EF = "00B08F0000"

        private fun selectPath(path: String) = "00A4080004DF10${path}00"

        private fun readBinary(offset: String) = "00B0${offset}00"

        private fun readRecord(record: Int) = "00B2${record.toPaddedHex(2)}0400"

        private const val SELECT_CMD7 = "905A0000031602A000"

        private fun readCmd7Sector(sector: Int): String {
            val sectorNumber = ((sector and 0x0F) xor 0x0F).toPaddedHex(2)
            return "90BD000007${sectorNumber}00000000000000"
        }

        private fun shellHeader(fvc: Int) =
            buildString {
                append("1811")
                append("633597000100000014")
                append(fvc.toPaddedHex(2))
                append("0A031F3A2408030500001234")
            }.hexToByteString()

        // Table 10-style IPE Dataset headers: IPELength in blocks, IPEBitMap 0x04 and revision 1.
        private fun ipeSector(
            startByte: Int,
            lengthBlocks: Int? = null,
        ) = ByteString(
            ByteArray(ITSO_SECTOR_SIZE) { index ->
                when (index) {
                    0 -> lengthBlocks?.let { (it shl 2).toByte() } ?: startByte.toByte()
                    1 -> 0x41.toByte()
                    else -> (startByte + index).toByte()
                }
            },
        )

        private val directoryCmd2A =
            buildString {
                append("0001")
                append("048C459F3A")
                append("08D067AB4C")
                append("0D1488BC5D")
                append(SECTOR_CHAIN_TABLE_CMD2)
                append("2953010203040011223344556677")
            }.hexToByteString()

        private val directoryCmd2B =
            buildString {
                append("0001")
                append("048C459F3A")
                append("08D067AB4C")
                append("0D1488BC5D")
                append(SECTOR_CHAIN_TABLE_CMD2)
                append("2A53010203040011223344556677")
            }.hexToByteString()

        private val directoryCmd7 =
            buildString {
                append("0001")
                append("048C459F3A")
                append("08D067AB4C")
                append("0D1488BC5D")
                append(SECTOR_CHAIN_TABLE_CMD7)
                append("2953010203040011223344556677")
            }.hexToByteString()

        private fun success(dataHex: String = "") = success(dataHex.hexToByteString())

        private fun success(data: ByteString) =
            SendCommandResult.Success(
                "9000",
                StatusWord.Success,
                data,
            )

        private fun error(status: StatusWord = StatusWord.FileNotFound) =
            SendCommandResult.Failure(
                status.sw.toPaddedHex(4),
                status,
                ByteString(),
            )
    }
}

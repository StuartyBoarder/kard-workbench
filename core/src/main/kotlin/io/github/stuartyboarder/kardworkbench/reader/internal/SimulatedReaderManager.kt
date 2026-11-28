package io.github.stuartyboarder.kardworkbench.reader.internal

import io.github.stuartyboarder.kardworkbench.api.types.CardConnectionResult
import io.github.stuartyboarder.kardworkbench.api.types.StatusWord
import io.github.stuartyboarder.kardworkbench.util.toHex
import io.github.stuartyboarder.kardworkbench.util.toPaddedHex
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.hexToByteString

internal class SimulatedReaderManager : ReaderManager {
    val readers: List<String> = listOf("Virtual Reader 1", "Virtual Reader 2")
    val atr = CardConnectionResult.Connected("3B00")
    val commands: Map<String, APDUResponse> =
        mapOf(
            // Select
            select("0000") to success(),
            select("0006") to success(),
            // Read Binary
            readBinary("0000") to success("01".repeat(20)),
            readBinary("0100") to success("02".repeat(20)),
            // Read Record
            readRecord(1) to success("01".repeat(5)),
            readRecord(2) to success("02".repeat(5)),
            readRecord(3) to error(StatusWord.RecordNotFound),
            // ITSO CMD2
            SELECT_CMD2 to success(),
            // ITSO CMD7
            SELECT_CMD7 to success(),
            readCmd7Sector(0) to success(shellHeader(7)),
            readCmd7Sector(1) to success("02".repeat(16)),
            readCmd7Sector(2) to success("02".repeat(16)),
            readCmd7Sector(3) to success(directoryB),
        )

    private var selectedCmd2Path: String? = null

    private val cmd2SelectToSectorData =
        mapOf(
            selectPath("0100") to shellHeader(2),
            selectPath("0101") to "02".repeat(16),
            selectPath("0102") to directoryA,
            selectPath("0103") to directoryB,
        )

    val rawCommands: Map<String, String> =
        mapOf(
            "00A404000E325041592E5359532E444446303100" to
                "6F23840E325041592E5359532E4444463031A511BF0C0E610C4F07A00000000310108701019000",
            "00A4040007A000000003101000" to "6F1E8407A0000000031010A513500B56495341204352454449549F38039F66029000",
            "80A80000048302278000" to "770E82022000940808010100100102019000",
            "00B2010C00" to "701557134111111111111111D291220111438780899F1F9000",
            "00B2011400" to "701B5F200F43415244484F4C4445522F544553545F24032912315F25032401019000",
        )

    override fun getReaderList(): List<String> = readers

    override fun getReaderWithCard(): String? = readers.firstOrNull()

    override fun connect(reader: String) = atr

    override fun waitForCardInsert(
        reader: String,
        timeout: Long,
    ) = atr

    override fun sendCommand(apdu: APDU): APDUResponse =
        when (val command = apdu.toHexString("")) {
            in cmd2SelectToSectorData -> {
                selectedCmd2Path = command
                success()
            }
            readBinary("8100") -> {
                selectedCmd2Path
                    ?.let(cmd2SelectToSectorData::get)
                    ?.let(::success)
                    ?: error()
            }
            else -> {
                commands[command] ?: error()
            }
        }

    override fun sendRawCommand(command: ByteString): ByteString =
        command
            .toHex()
            .let { rawCommands[it] ?: "6A82" }
            .hexToByteString()

    override fun reset() =
        atr.also {
            selectedCmd2Path = null
        }

    companion object {
        private fun select(fid: String) = "00A4000002${fid}00"

        private const val SELECT_CMD2 = "00A404000BA0000002164954534F2D3100"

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
                append("0A031F3A2004030100001234")
            }

        private val directoryA =
            buildString {
                append("0001")
                append("048C459F3A")
                append("08D067AB4C")
                append("0D1488BC5D")
                append("002953010203040011223344556677")
            }

        private val directoryB =
            buildString {
                append("0001")
                append("048C459F3A")
                append("08D067AB4C")
                append("0D1488BC5D")
                append("002A53010203040011223344556677")
            }

        private fun success(dataHex: String = "") =
            APDUResponse(
                "9000",
                StatusWord.Success,
                dataHex.hexToByteString(),
            )

        private fun error(status: StatusWord = StatusWord.FileNotFound) =
            APDUResponse(
                status.sw.toPaddedHex(4),
                status,
                ByteString(),
            )
    }
}

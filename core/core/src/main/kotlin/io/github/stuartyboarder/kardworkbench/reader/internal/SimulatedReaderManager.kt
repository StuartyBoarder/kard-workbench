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
        ItsoCmd12("ITSO CMD12 Reader"),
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
        buildMap {
            put(SELECT_CMD7, success())
            put(readCmd7Sector(0), success(shellHeader(7, directoryEntries = 6)))
            ipeSectors.forEachIndexed { index, data -> put(readCmd7Sector(index + 1), success(data)) }
            // Hardware anti-tear uses only copy B for the directory, so S-2 holds the cyclic log.
            put(readCmd7Sector(SECTOR_COUNT - 2), success(cyclicLog))
            put(readCmd7Sector(SECTOR_COUNT - 1), success(cmd7Directory))
        }

    private val cmd12Commands: Map<String, SendCommandResult> =
        buildMap {
            // The FCI carries the shell in tag C0. The same SELECT is used by CMD2.
            put(SELECT_CMD2, success("6F1AC018" + shellHeader(12, directoryEntries = 6).toHex()))
            put(readCmd12Sector(0), success(shellHeader(12, directoryEntries = 6)))
            ipeSectors.forEachIndexed { index, data -> put(readCmd12Sector(index + 1), success(data)) }
            put(readCmd12Sector(SECTOR_COUNT - 2), success(cyclicLog))
            put(readCmd12Sector(SECTOR_COUNT - 1), success(cmd7Directory))
        }

    private var selectedCmd2Path: String? = null

    private val cmd2SelectToSectorData: Map<String, ByteString> =
        (listOf(shellHeader(2)) + ipeSectors + directoryA + directoryB)
            .withIndex()
            .associate { (sector, data) -> selectPath("01" + sector.toPaddedHex(2)) to data }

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
            Card.ItsoCmd12 -> cmd12Commands[command] ?: error()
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

        // Shell, eleven data sectors and two directory sectors.
        private const val SECTOR_COUNT = 14

        // Packed 4-bit SCT entries for sectors 1..11; 13 ends a chain.
        private const val SECTOR_CHAIN_TABLE = "6DD8A7D9DBD0"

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

        private fun readCmd12Sector(sector: Int) = "90BD000007${sector.toPaddedHex(2)}00000000000000"

        private fun shellHeader(
            fvc: Int,
            directoryEntries: Int = 5,
        ) = buildString {
            append("1811")
            append("633597000100000014")
            append(fvc.toPaddedHex(2))
            append("0A0331EE24") // KSC, KVC, expiry 2031-12-31, sector size
            append(SECTOR_COUNT.toPaddedHex(2))
            append(directoryEntries.toPaddedHex(2))
            append("06") // SCT bytes
            append("00001234")
        }.hexToByteString()

        // One IPE Data Group or Value Record Data Group followed by its 16-byte trailer.
        private fun ipeSector(dataGroup: String) = (dataGroup + INSTANCE_ID).hexToByteString()

        private val TYP2_IPE =
            ipeSector(
                "1801" + // TYP 2: length 6 blocks, bitmap 0x00, revision 1
                    "FF" + // RemoveDate
                    "1234" + // ProductRetailer
                    "40" + // TYP2Flags: print receipt
                    "00C8" + // Threshold
                    "03E8" + // TopUpAmount
                    "2328" + // MaxValue2
                    "00FA" + // MaximumNegativeAmount
                    "012C" + // DepositAmount
                    "A5900001" + // StartDateAutoTopUp
                    "0000" + // deposit method, currency and VAT
                    "0000", // padding
            )
        private val TYP14_IPE =
            ipeSector(
                "1802" + // TYP 14: length 6 blocks, bitmap 0x00, revision 2
                    "FF" + // RemoveDate
                    "0102" + // CPICC
                    "41" + // IDFlags: personalised, deposit refundable
                    "05" + // passback 5 minutes
                    "05F8EF6C" + // HolderID
                    "29BA" + // entitlement start 2026-04-01
                    "C36C00" + // expiry 2031-03-31
                    "100001F4" + // deposit currency, method, VAT, amount
                    "03" + // EntitlementCode
                    "01" + // ConcessionaryClass
                    "0000", // padding
            )
        private val TYP16_IPE =
            ipeSector(
                "2C42" + // TYP 16: length 11 blocks, bitmap 0x04, revision 2
                    "FF" + // RemoveDate
                    "0102" + // CPICC
                    "45" + // IDFlags: personalised, female, deposit refundable
                    "05" + // passback 5 minutes
                    "19900214" + // date of birth 1990-02-14 (BCD)
                    "2C" + // language
                    "05F8EF6C" + // HolderID
                    "29BA" + // entitlement start 2026-04-01
                    "C36C" + // expiry 2031-03-31
                    "10001000" + // deposit and shell deposit method and VAT
                    "00" + // deposit currencies
                    "01F4" + // deposit
                    "012C" + // shell deposit
                    "03" + // EntitlementCode
                    "01" + // ConcessionaryClass
                    "04416C6578" + // name "Alex"
                    "074578616D706C65", // name "Example"
            )
        private val TYP22_IPE =
            ipeSector(
                "3022" + // TYP 22: length 12 blocks, bitmap 0x02, revision 2
                    "FF" + // RemoveDate
                    "1234" + // ProductRetailer
                    "0061" + // TYP22Flags: transferable, print ticket and receipt
                    "0A" + // passback 10 minutes
                    "AAB88700" + // issue date 2026-12-01, expiry time
                    "41" + // auto renew quantity, class, validity code
                    "F012C0" + // validity start 2026-12-01 00:00
                    "00" + // promotion code
                    "7F" + // valid on day code
                    "01" + // adults
                    "00" + // children
                    "00" + // concessions
                    "00" + // currency
                    "00001194" + // amount paid
                    "1000" + // method and VAT
                    "5343545244" + // route code "SCTRD"
                    "CB0439383133" + // valid at or from Glasgow Central
                    "CB0439333238" + // valid to Edinburgh
                    "000000", // padding
            )
        private val TYP23_IPE =
            ipeSector(
                "34A2" + // TYP 23: length 13 blocks, bitmap 0x0A, revision 2
                    "FF" + // RemoveDate
                    "1234" + // ProductRetailer
                    "00" + // TYP23Flags
                    "0A" + // passback 10 minutes
                    "2ABB" + // issue date 2026-12-14
                    "090E" + // validity code, expiry time
                    "02" + // class
                    "01" + // adults
                    "00" + // children
                    "00" + // concessions
                    "00" + // currency
                    "00000AF0" + // amount paid
                    "1000" + // method and VAT
                    "05F8EF6C" + // photocard number
                    "00" + // promotion code
                    "0102" + // CPICC
                    "01" + // mode
                    "01" + // max transfers
                    "3C" + // time limit
                    "0118" + // value of one ride
                    "00" + // currency
                    "5343545244" + // route code "SCTRD"
                    "CB0439393530" + // origin Glasgow Queen Street
                    "CB0439383838", // destination Stirling
            )
        private val TYP2_VALUES_CURRENT =
            ipeSector(
                "4F19" + // TYP 2 value group, current: length 19 blocks, bitmap 0x31, revision 9
                    "700B" + // record: transaction type 7, TS# 11
                    "F0852F" + // DateTimeStamp 2026-12-21 08:15
                    "11223344" + // ISAMIDModifier
                    "01" + // ActionSequenceNumber
                    "0316" + // value 790
                    "01" + // currency, journey legs
                    "0691" + // cumulative fare, auto top-up
                    "700A" + // record: transaction type 7, TS# 10
                    "F07684" + // DateTimeStamp 2026-12-18 17:40
                    "11223344" + // ISAMIDModifier
                    "01" + // ActionSequenceNumber
                    "03E8" + // value 1000
                    "01" + // currency, journey legs
                    "0691" + // cumulative fare, auto top-up
                    "2C01" + // VGX: 11 blocks, reference 1
                    "0001" + // CapStrategyCode
                    "17" + // accumulator 1: rule, last fare type
                    "01A4" + // uncapped
                    "01A4" + // day cap
                    "04EC" + // multiday cap
                    "0001" + // day count
                    "00" + // accumulator 2: rule, last fare type
                    "0000" + // uncapped
                    "0000" + // day cap
                    "0000" + // multiday cap
                    "0000" + // day count
                    "00" + // accumulator 3: rule, last fare type
                    "0000" + // uncapped
                    "0000" + // day cap
                    "0000" + // multiday cap
                    "0000" + // day count
                    "00" + // accumulator 4: rule, last fare type
                    "0000" + // uncapped
                    "0000" + // day cap
                    "0000" + // multiday cap
                    "0000" + // day count
                    "0000" + // no cap location
                    "0000", // VGX padding
            )
        private val TYP2_VALUES_PREVIOUS =
            ipeSector(
                "4F19" + // TYP 2 value group, previous: length 19 blocks, bitmap 0x31, revision 9
                    "4009" + // record: transaction type 4, TS# 9
                    "F0767F" + // DateTimeStamp 2026-12-18 17:35
                    "11223344" + // ISAMIDModifier
                    "01" + // ActionSequenceNumber
                    "04BA" + // value 1210
                    "00" + // currency, journey legs
                    "0001" + // cumulative fare, auto top-up
                    "7008" + // record: transaction type 7, TS# 8
                    "F06EAA" + // DateTimeStamp 2026-12-17 08:10
                    "11223344" + // ISAMIDModifier
                    "01" + // ActionSequenceNumber
                    "00D2" + // value 210
                    "01" + // currency, journey legs
                    "0691" + // cumulative fare, auto top-up
                    "2C01" + // VGX: 11 blocks, reference 1
                    "0001" + // CapStrategyCode
                    "17" + // accumulator 1: rule, last fare type
                    "01A4" + // uncapped
                    "01A4" + // day cap
                    "04EC" + // multiday cap
                    "0001" + // day count
                    "00" + // accumulator 2: rule, last fare type
                    "0000" + // uncapped
                    "0000" + // day cap
                    "0000" + // multiday cap
                    "0000" + // day count
                    "00" + // accumulator 3: rule, last fare type
                    "0000" + // uncapped
                    "0000" + // day cap
                    "0000" + // multiday cap
                    "0000" + // day count
                    "00" + // accumulator 4: rule, last fare type
                    "0000" + // uncapped
                    "0000" + // day cap
                    "0000" + // multiday cap
                    "0000" + // day count
                    "0000" + // no cap location
                    "0000", // VGX padding
            )
        private val TYP22_VALUES_CURRENT =
            ipeSector(
                "230A" + // TYP 22 value group, current: length 8 blocks, bitmap 0x30, revision 10
                    "D007" + // record: transaction type 13, TS# 7
                    "F01496" + // DateTimeStamp 2026-12-01 07:50
                    "11223344" + // ISAMIDModifier
                    "01" + // ActionSequenceNumber
                    "081ABAEC39" + // 2 passes left, auto renew, pass expiry 2027-01-31, current 2027-12-31
                    "D006" + // record: transaction type 13, TS# 6
                    "F00F14" + // DateTimeStamp 2026-11-30 08:20
                    "11223344" + // ISAMIDModifier
                    "01" + // ActionSequenceNumber
                    "0C1ABAEC39", // 3 passes left, auto renew, pass expiry 2027-01-31, current 2027-12-31
            )
        private val TYP22_VALUES_PREVIOUS =
            ipeSector(
                "160A" + // TYP 22 value group, previous: length 5 blocks, bitmap 0x20, revision 10
                    "1005" + // record: transaction type 1, TS# 5
                    "F004B5" + // DateTimeStamp 2026-11-28 12:05
                    "11223344" + // ISAMIDModifier
                    "01" + // ActionSequenceNumber
                    "101ABAEC39" + // 4 passes left, auto renew, pass expiry 2027-01-31, current 2027-12-31
                    "000000", // padding
            )
        private val TYP23_VALUES_CURRENT =
            ipeSector(
                "230A" + // TYP 23 value group, current: length 8 blocks, bitmap 0x30, revision 10
                    "2004" + // record: transaction type 2, TS# 4
                    "F08B01" + // DateTimeStamp 2026-12-22 09:05
                    "11223344" + // ISAMIDModifier
                    "01" + // ActionSequenceNumber
                    "07" + // 7 rides left
                    "00" + // transfers
                    "01" + // auto renew
                    "0000" + // RFU
                    "2003" + // record: transaction type 2, TS# 3
                    "F07480" + // DateTimeStamp 2026-12-18 09:04
                    "11223344" + // ISAMIDModifier
                    "01" + // ActionSequenceNumber
                    "08" + // 8 rides left
                    "00" + // transfers
                    "01" + // auto renew
                    "0000", // RFU
            )
        private val TYP23_VALUES_PREVIOUS =
            ipeSector(
                "230A" + // TYP 23 value group, previous: length 8 blocks, bitmap 0x30, revision 10
                    "2002" + // record: transaction type 2, TS# 2
                    "F0639E" + // DateTimeStamp 2026-12-15 09:02
                    "11223344" + // ISAMIDModifier
                    "01" + // ActionSequenceNumber
                    "09" + // 9 rides left
                    "00" + // transfers
                    "01" + // auto renew
                    "0000" + // RFU
                    "1001" + // record: transaction type 1, TS# 1
                    "F05FBE" + // DateTimeStamp 2026-12-14 16:30
                    "11223344" + // ISAMIDModifier
                    "01" + // ActionSequenceNumber
                    "0A" + // 10 rides left
                    "00" + // transfers
                    "01" + // auto renew
                    "0000", // RFU
            )

        // Sectors 1..5 start the IPEs in directory order; 6..11 hold their value group copies.
        private val ipeSectors =
            listOf(
                TYP2_IPE,
                TYP14_IPE,
                TYP16_IPE,
                TYP22_IPE,
                TYP23_IPE,
                TYP2_VALUES_CURRENT,
                TYP2_VALUES_PREVIOUS,
                TYP22_VALUES_CURRENT,
                TYP22_VALUES_PREVIOUS,
                TYP23_VALUES_CURRENT,
                TYP23_VALUES_PREVIOUS,
            )

        private val directoryA =
            buildString {
                append("0001")
                append("048C45B1EE") // TYP 2
                append("08D1C130DB") // TYP 14
                append("0D160130DB") // TYP 16
                append("115AC7AC39") // TYP 22
                append("159EE8AB81") // TYP 23
                append(SECTOR_CHAIN_TABLE)
                append("2953010203040011223344556677")
            }.hexToByteString()

        private val directoryB =
            buildString {
                append("0001")
                append("048C45B1EE") // TYP 2
                append("08D1C130DB") // TYP 14
                append("0D160130DB") // TYP 16
                append("115AC7AC39") // TYP 22
                append("159EE8AB81") // TYP 23
                append(SECTOR_CHAIN_TABLE)
                append("2A53010203040011223344556677")
            }.hexToByteString()

        // As directoryA with a Log Directory Entry added (bitmap bit 0x02).
        private val cmd7Directory =
            buildString {
                append("0021")
                append("048C45B1EE") // TYP 2
                append("08D1C130DB") // TYP 14
                append("0D160130DB") // TYP 16
                append("115AC7AC39") // TYP 22
                append("159EE8AB81") // TYP 23
                append("94F08B2A00") // log: last used by entry 5
                append(SECTOR_CHAIN_TABLE)
                append("2953010203040011223344556677")
            }.hexToByteString()

        // A 48-byte slot: a Transient Ticket Record, its InstanceID and seal, then slack.
        private fun logSlot(dataGroup: String) = (dataGroup + INSTANCE_ID).padEnd(96, '0')

        // Four slots: a TYP 23 journey from Glasgow Queen Street to Stirling, then two unused.
        private val cyclicLog =
            (
                logSlot(
                    "1001" + // length 4 blocks, revision 1
                        "00CB" + // IPEID and ORGN, check in
                        "F08B01" + // DateTimeStamp 2026-12-22 09:05
                        "05" + // directory entry 5
                        "CB393935300000" + // origin Glasgow Queen Street
                        "00", // padding
                ) +
                    logSlot(
                        "1C01" + // length 7 blocks, revision 1
                            "00FC" + // AMT, DEST, IPEID and ORGN, check out
                            "F08B2A" + // DateTimeStamp 2026-12-22 09:46
                            "8001180000" + // stored travel rights, 280
                            "CB393838380000" + // destination Stirling
                            "05" + // directory entry 5
                            "CB393935300000" + // origin Glasgow Queen Street
                            "00", // padding
                    )
            ).padEnd(384, '0').hexToByteString()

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

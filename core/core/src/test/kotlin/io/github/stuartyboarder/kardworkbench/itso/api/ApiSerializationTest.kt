package io.github.stuartyboarder.kardworkbench.itso.api

import io.kotest.matchers.shouldBe
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.io.bytestring.hexToByteString
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import java.util.stream.Stream

class ApiSerializationTest {
    @ParameterizedTest(name = "{0}")
    @MethodSource("serializableValues")
    fun `survives a JSON round trip`(
        name: String,
        value: Any,
        valueSerializer: KSerializer<*>,
    ) {
        @Suppress("UNCHECKED_CAST")
        val serializer = valueSerializer as KSerializer<Any>

        // when
        val encoded = json.encodeToString(serializer, value)
        val decoded = json.decodeFromString(serializer, encoded)

        // then
        decoded shouldBe value
    }

    @Test
    fun `serializes a ByteString as upper-case hex`() {
        // given
        val bytes = "0a1b2c".hexToByteString()

        // when
        val encoded = json.encodeToString(ByteStringHexSerializer, bytes)

        // then
        encoded shouldBe "\"0A1B2C\""
    }

    @Test
    fun `serializes a payment method by name or unknown code`() {
        // expect
        json.encodeToString(PaymentMethodSerializer, PaymentMethod.Known.Cash) shouldBe "\"Cash\""
        json.encodeToString(PaymentMethodSerializer, PaymentMethod.Unknown(15)) shouldBe "\"Unknown(15)\""
    }

    companion object {
        private val json =
            Json {
                encodeDefaults = true
                classDiscriminator = "kind"
            }

        private val date = ItsoDate.Valid(date = LocalDate(2018, 11, 21), rawBits = 0x1F3A)
        private val dateTime =
            ItsoDateTime.Valid(value = LocalDateTime(2031, 1, 13, 14, 43), rawBits = 0x112233)
        private val currency = Currency(raw = 5, type = Currency.Type.Local, scale = Currency.Scale.One)
        private val paymentAmount =
            PaymentAmount(
                amount = 1250,
                currency = currency,
                methodOfPayment = PaymentMethod.Known.CreditDebitCard,
                vatSalesTax = Percentage(500),
            )
        private val ipeEntry =
            DirectoryEntry.Ipe(
                oidExtensionFlag = true,
                oid = 0x123,
                typ = 2,
                ptyp = 5,
                valueGroupPresent = true,
                iinInIpeDataset = false,
                expiryDate = date,
            )
        private val logEntry =
            DirectoryEntry.Log(
                pointerFlag = true,
                pointer = 3,
                entryExitIndicator = 0,
                dateTimeStamp = dateTime,
                recordOffset = 1,
                passbackTime = 10,
            )
        private val directoryInstanceId =
            DirectoryInstanceId(
                keyIdentifier = 5,
                shellIterationNumber = 3,
                isamId = "01020304",
            )
        private val directory =
            DirectoryDataGroup(
                directoryLength = 0,
                directoryBitMap = 2,
                shellBlocked = false,
                directoryFormatRevision = 1,
                entries = listOf(ipeEntry, DirectoryEntry.Empty, logEntry),
                sectorChainTable = listOf(1, 2, 0, 6, 7),
                sequenceNumber = 42,
                instanceId = directoryInstanceId,
                seal = "0011223344556677",
            )
        private val shellEnvironment =
            ShellEnvironmentDataGroup(
                shellLength = 6,
                shellBitMap = 1,
                shellFormatRevision = 1,
                isrn = Isrn("633597", "0001", "0000001", "4"),
                fvc = "02",
                ksc = "0A",
                kvc = "03",
                expiryDate = date,
                sectorSize = 16,
                sectorCount = 8,
                directoryEntryCount = 3,
                sectorChainTableSize = 2,
                mcrn = "01020304",
                seCrc = "1234",
            )
        private val busFareLoc1 =
            Loc1(
                locationType = Loc1Type.BUS_FARE_STAGE_TYPE_1,
                locationCode =
                    Loc1Payload.BusFareStageType1(
                        machineNumber = "0102".hexToByteString(),
                        stageNumber = 7,
                    ),
                supplementaryLocation = 3,
            )
        private val shortRailLoc1 =
            Loc1(
                locationType = Loc1Type.SHORT_RAIL_NLC,
                locationCode = Loc1Payload.ShortRailNlc(nlc = "1234"),
            )
        private val rawLoc1 =
            Loc1(
                locationType = Loc1Type.NAPTAN_CODE,
                locationCode = Loc1Payload.RawBytes(bytes = "AABBCCDD".hexToByteString()),
            )
        private val valueRecord =
            IpeTyp23ValueRecord(
                transactionType = TransactionType.Sale,
                transactionSequenceNumber = 2,
                dateTimeStamp = dateTime,
                isamIdModifier = "0102".hexToByteString(),
                actionSequenceNumber = 3,
                countRemainingRidesJourneys = 4,
                countTransfers = 0,
                typ23ValueFlags = 0x01,
            )
        private val typ22Flags =
            IpeTyp22Flags(
                raw = 0x84E1,
                transferable = true,
                printTicket = true,
                printReceipt = true,
                treatmentOfExpiredSp = true,
                offPeakOnly = false,
                validAmWeekdays = false,
                validPmWeekdays = true,
                validAmSaturdays = false,
                validPmSaturdays = false,
                validAmSundays = false,
                validPmSundays = false,
                validPublicHoliday = true,
            )
        private val typ22ValueFlags =
            IpeTyp22ValueFlags(
                raw = 0x03,
                autoRenewEnabled = true,
                storedTicketsEnabled = true,
            )
        private val typ22ValueRecord =
            IpeTyp22ValueRecord(
                transactionType = TransactionType.Sale,
                transactionSequenceNumber = 2,
                dateTimeStamp = dateTime,
                isamIdModifier = "0102".hexToByteString(),
                actionSequenceNumber = 3,
                numberRemainingPasses = 4,
                typ22ValueFlags = typ22ValueFlags,
                expiryDateSp = date,
                expiryDateCurrent = date,
            )
        private val typ22IdentityDocument =
            IpeTyp22IdentityDocument(
                rawType = 2,
                type = IpeTyp22IdentityDocumentType.Ascii,
                length = 3,
                value = "414243".hexToByteString(),
            )
        private val valueRecordDataGroup =
            ValueRecordDataGroup.Parsed(
                header = ValueGroupHeader(3, 0x01, 1),
                valueRecords =
                    listOf(
                        valueRecord,
                        ValueRecord.UnparsedValueRecord(data = "AABB".hexToByteString()),
                    ),
            )
        private val unparsedValueRecordDataGroup =
            ValueRecordDataGroup.Unparsed(
                payload = "AABB".hexToByteString(),
                reason = ValueRecordParseFailureReason.MalformedData,
            )
        private val typ22ValueRecordDataGroup =
            ValueRecordDataGroup.Parsed(
                header = ValueGroupHeader(5, 0x01, 9),
                valueRecords = listOf(typ22ValueRecord),
            )
        private val ipeTyp16 =
            IpeTyp16(
                entryIndex = 1,
                entry = ipeEntry,
                ipeHeader = IpeHeader(4, 0x21, 2),
                removeDate = 0x1F3A,
                cpicc = 1,
                idFlags =
                    IpeTyp16IdFlags(
                        raw = 0x55,
                        personalised = true,
                        gender = Gender.Female,
                        uri = false,
                        companionAllowed = true,
                        printTicket = false,
                        depositRefundable = true,
                        shellDepositRefundable = false,
                    ),
                roundingFlagsEnable = true,
                passbackTimeMinutes = 30,
                dateOfBirth = DateOfBirth(1980, 5, 17, "19800517"),
                language = Language(44, "en"),
                holderId = 12345678901L,
                roundingFlag = false,
                roundingValueFlag = true,
                entitlementStartDate = date,
                entitlementExpiryDate = date,
                deposit = paymentAmount,
                shellDeposit = paymentAmount,
                entitlementCode = 7,
                concessionaryClass = 1,
                secondaryHolderId = 42L,
                forename = Name(5, "ADA"),
                surname = Name(8, "LOVELACE"),
                halfDayOfWeek = 3,
                validAtOrFrom = busFareLoc1,
                validTo = shortRailLoc1,
                iin = "633597",
            )
        private val ipeTyp14 =
            IpeTyp14(
                entryIndex = 6,
                entry = ipeEntry,
                ipeHeader = IpeHeader(11, 0x0F, 2),
                removeDate = 0xFF,
                cpicc = 0x1234,
                idFlags = ipeTyp16.idFlags,
                roundingFlagsEnable = true,
                passbackTimeMinutes = 15,
                holderId = 0x01020304L,
                roundingFlag = true,
                roundingValueFlag = false,
                entitlementStartDate = date,
                entitlementExpiryDate = date,
                deposit = paymentAmount,
                entitlementCode = 7,
                concessionaryClass = 1,
                secondaryHolderId = 42L,
                halfDayOfWeek = 3,
                validAtOrFrom = busFareLoc1,
                validTo = shortRailLoc1,
                iin = "633597",
            )
        private val ipeTyp23 =
            ipeTyp23Fixture(
                entryIndex = 2,
                entry = ipeEntry,
                ipeHeader = IpeHeader(6, 0x3F, 2),
                removeDate = 0x2000,
                productRetailer = 1234,
                typ23Flags = 0x02,
                passbackTimeMinutes = 15,
                issueDate = date,
                validityStartDts = dateTime,
                validityCode = 1,
                expiryTime = 60,
                classCode = 2,
                partySizeAdult = 1,
                partySizeChild = 0,
                partySizeConcession = 0,
                amountPaid = paymentAmount,
                photocardNumber = 9876543210L,
                promotionCode = 3,
                cpicc = 1,
                autoRenewQuantity = 4,
                typ23Mode = 2,
                maxTransfers = 3,
                timeLimit = 90,
                valueOfRideJourney = 250L,
                valueOfRideJourneyCurrencyCode = currency,
                routeCode = "0A0B".hexToByteString(),
                origin1 = busFareLoc1,
                destination1 = rawLoc1,
                iin = "633597",
                valueRecordDataGroups = listOf(valueRecordDataGroup),
            )
        private val ipeTyp22 =
            ipeTyp22Fixture(
                entryIndex = 2,
                entry = ipeEntry,
                ipeHeader = IpeHeader(15, 0x1F, 3),
                removeDate = 0x13,
                productRetailer = 1234,
                typ22Flags = typ22Flags,
                passbackTimeMinutes = 15,
                issueDate = date,
                expiryTime = 900,
                autoRenewQuantity = 6,
                classCode = 5,
                validityCode = 7,
                validityStartDate = date,
                validityStartTime = 900,
                promotionCode = 0x22,
                validOnDayCode = 0x3E,
                partySizeAdult = 1,
                partySizeChild = 2,
                partySizeConcession = 3,
                amountPaid = paymentAmount,
                cpicc = 0xBEEF,
                passDuration = 12,
                passDurationCode = 1,
                expiryDateSpDuration = 365,
                routeCode = "0102030405".hexToByteString(),
                validAtOrFrom = busFareLoc1,
                validTo = shortRailLoc1,
                identityDocument = typ22IdentityDocument,
                iin = "633597",
                valueRecordDataGroups = listOf(typ22ValueRecordDataGroup),
            )
        private val typ2Flags =
            IpeTyp2Flags(
                raw = 0x60,
                printTicket = true,
                printReceipt = true,
            )
        private val typ2ValueFlags =
            IpeTyp2ValueFlags(
                raw = 0x05,
                autoTopUp = true,
                ipePriorityOverride = false,
                autoTopUpInternal = true,
            )
        private val typ2ValueRecord =
            IpeTyp2ValueRecord(
                transactionType = TransactionType.Sale,
                transactionSequenceNumber = 2,
                dateTimeStamp = dateTime,
                isamIdModifier = "01020304".hexToByteString(),
                actionSequenceNumber = 3,
                value = Amount(-200L, currency),
                countJourneyLegs = 2,
                cumulativeFare = 450,
                typ2ValueFlags = typ2ValueFlags,
            )
        private val ipeTyp2 =
            IpeTyp2(
                entryIndex = 5,
                entry = ipeEntry,
                ipeHeader = IpeHeader(7, 0x01, 1),
                removeDate = 0xFF,
                productRetailer = 1234,
                typ2Flags = typ2Flags,
                threshold = 500,
                topUpAmount = 1000,
                maxValue2 = 5000,
                maximumNegativeAmount = 250,
                deposit = paymentAmount,
                startDateAutoTopUp = date,
                iin = "633597",
                valueRecordDataGroups =
                    listOf(
                        ValueRecordDataGroup.Parsed(
                            header = ValueGroupHeader(5, 0x3E, 9),
                            valueRecords = listOf(typ2ValueRecord),
                        ),
                    ),
            )
        private val unparsedIpe =
            IpeData.UnparsedIpeData(
                entryIndex = 3,
                entry = ipeEntry,
                payload = "DEADBEEF".hexToByteString(),
                reason = IpeParseFailureReason.UnsupportedTyp,
            )
        private val failedIpe =
            IpeData.Failure(
                entryIndex = 4,
                entry = ipeEntry,
                reason = IpeFailureReason.MissingTableEntry,
                detail = "no table entry",
            )
        private val transientTicketLog =
            TransientTicketLog(
                entryIndex = 5,
                entry = logEntry,
                records =
                    listOf(
                        TransientTicketRecord.Unparsed(
                            payload = "DEADBEEF".hexToByteString(),
                            reason = TransientTicketRecordFailureReason.MalformedData,
                        ),
                    ),
            )
        private val success =
            ReadItsoShellResult.Success(
                shellEnvironment = shellEnvironment,
                directory = directory,
                items =
                    listOf(
                        ipeTyp16,
                        ipeTyp14,
                        ipeTyp23,
                        ipeTyp22,
                        ipeTyp2,
                        unparsedIpe,
                        failedIpe,
                        transientTicketLog,
                    ),
            )

        @JvmStatic
        fun serializableValues(): Stream<Arguments> =
            Stream.of(
                Arguments.of("IpeHeader", IpeHeader(4, 0x21, 2), serializer<IpeHeader>()),
                Arguments.of("ValueGroupHeader", ValueGroupHeader(3, 0x01, 1), serializer<ValueGroupHeader>()),
                Arguments.of("PaymentMethod.Known", PaymentMethod.Known.Cash, serializer<PaymentMethod>()),
                Arguments.of("PaymentMethod.Unknown", PaymentMethod.Unknown(15), serializer<PaymentMethod>()),
                Arguments.of("DateOfBirth", DateOfBirth(1980, 5, 17, "19800517"), serializer<DateOfBirth>()),
                Arguments.of("Language", Language(44, "en"), serializer<Language>()),
                Arguments.of("Language without iso code", Language(0, null), serializer<Language>()),
                Arguments.of("Percentage", Percentage(500), serializer<Percentage>()),
                Arguments.of("Currency", currency, serializer<Currency>()),
                Arguments.of("ItsoDate.Valid", date, serializer<ItsoDate>()),
                Arguments.of("ItsoDate.Invalid", ItsoDate.Invalid(0), serializer<ItsoDate>()),
                Arguments.of("ItsoDateTime.Valid", dateTime, serializer<ItsoDateTime>()),
                Arguments.of("ItsoDateTime.Invalid", ItsoDateTime.Invalid(0), serializer<ItsoDateTime>()),
                Arguments.of("Name", Name(5, "ADA"), serializer<Name>()),
                Arguments.of("PaymentAmount", paymentAmount, serializer<PaymentAmount>()),
                Arguments.of("Loc1 bus fare stage", busFareLoc1, serializer<Loc1>()),
                Arguments.of("Loc1 short rail NLC", shortRailLoc1, serializer<Loc1>()),
                Arguments.of("Loc1 raw bytes", rawLoc1, serializer<Loc1>()),
                Arguments.of(
                    "Loc1Payload.BusFareStageType1",
                    busFareLoc1.locationCode,
                    serializer<Loc1Payload>(),
                ),
                Arguments.of(
                    "Loc1Payload.ShortRailNlc",
                    shortRailLoc1.locationCode,
                    serializer<Loc1Payload>(),
                ),
                Arguments.of("Loc1Payload.RawBytes", rawLoc1.locationCode, serializer<Loc1Payload>()),
                Arguments.of("ItsoDirectoryEntry.Ipe", ipeEntry, serializer<DirectoryEntry>()),
                Arguments.of("ItsoDirectoryEntry.Log", logEntry, serializer<DirectoryEntry>()),
                Arguments.of("ItsoDirectoryEntry.Empty", DirectoryEntry.Empty, serializer<DirectoryEntry>()),
                Arguments.of("DirectoryInstanceId", directoryInstanceId, serializer<DirectoryInstanceId>()),
                Arguments.of("ItsoDirectoryDataGroup", directory, serializer<DirectoryDataGroup>()),
                Arguments.of("Isrn", shellEnvironment.isrn, serializer<Isrn>()),
                Arguments.of(
                    "ItsoShellEnvironmentDataGroup",
                    shellEnvironment,
                    serializer<ShellEnvironmentDataGroup>(),
                ),
                Arguments.of("IpeData.UnparsedIpeData", unparsedIpe, serializer<IpeData>()),
                Arguments.of("IpeData.Failure", failedIpe, serializer<IpeData>()),
                Arguments.of("TransientTicketLog", transientTicketLog, serializer<DirectoryItem>()),
                Arguments.of(
                    "ValueRecordDataGroup.Parsed",
                    valueRecordDataGroup,
                    serializer<ValueRecordDataGroup>(),
                ),
                Arguments.of(
                    "ValueRecordDataGroup.Unparsed",
                    unparsedValueRecordDataGroup,
                    serializer<ValueRecordDataGroup>(),
                ),
                Arguments.of(
                    "ValueRecord.UnparsedValueRecord",
                    ValueRecord.UnparsedValueRecord(data = "AABB".hexToByteString()),
                    serializer<ValueRecord>(),
                ),
                Arguments.of("IpeTyp23ValueRecord", valueRecord, serializer<ValueRecord>()),
                Arguments.of("IpeTyp22Flags", typ22Flags, serializer<IpeTyp22Flags>()),
                Arguments.of("IpeTyp22ValueFlags", typ22ValueFlags, serializer<IpeTyp22ValueFlags>()),
                Arguments.of("IpeTyp22ValueRecord", typ22ValueRecord, serializer<ValueRecord>()),
                Arguments.of(
                    "IpeTyp22IdentityDocument",
                    typ22IdentityDocument,
                    serializer<IpeTyp22IdentityDocument>(),
                ),
                Arguments.of("IpeTyp16", ipeTyp16, serializer<IpeTyp16>()),
                Arguments.of("IpeTyp16IdFlags", ipeTyp16.idFlags, serializer<IpeTyp16IdFlags>()),
                Arguments.of("IpeTyp14", ipeTyp14, serializer<IpeTyp14>()),
                Arguments.of("IpeTyp14 as IpeData", ipeTyp14, serializer<IpeData>()),
                Arguments.of("IpeTyp23", ipeTyp23, serializer<IpeTyp23>()),
                Arguments.of("IpeTyp22", ipeTyp22, serializer<IpeTyp22>()),
                Arguments.of("IpeTyp2", ipeTyp2, serializer<IpeTyp2>()),
                Arguments.of("IpeTyp2 as IpeData", ipeTyp2, serializer<IpeData>()),
                Arguments.of("IpeTyp2Flags", typ2Flags, serializer<IpeTyp2Flags>()),
                Arguments.of("IpeTyp2ValueFlags", typ2ValueFlags, serializer<IpeTyp2ValueFlags>()),
                Arguments.of("IpeTyp2ValueRecord", typ2ValueRecord, serializer<ValueRecord>()),
                Arguments.of("ReadItsoShellResult.Success", success, serializer<ReadItsoShellResult.Success>()),
            )
    }
}

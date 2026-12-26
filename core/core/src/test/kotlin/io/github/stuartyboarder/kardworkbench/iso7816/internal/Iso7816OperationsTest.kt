package io.github.stuartyboarder.kardworkbench.iso7816.internal

import io.github.stuartyboarder.kardworkbench.api.types.StatusWord
import io.github.stuartyboarder.kardworkbench.internal.KardReaderLogFake
import io.github.stuartyboarder.kardworkbench.iso7816.api.ReadBinaryResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.ReadRecordsResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.RecordData
import io.github.stuartyboarder.kardworkbench.iso7816.api.SelectResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.SendApduResult
import io.github.stuartyboarder.kardworkbench.reader.api.APDU
import io.github.stuartyboarder.kardworkbench.reader.api.SendCommandResult
import io.github.stuartyboarder.kardworkbench.reader.internal.ReaderManagerFake
import io.kotest.assertions.assertSoftly
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeTypeOf
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class Iso7816OperationsTest {
    @Test
    fun `sends a command with a blank le as a case 3 apdu`() {
        // given
        val readerManager =
            ReaderManagerFake(
                commands = mapOf("00820281081122334455667788" to ReaderManagerFake.success("1122")),
            )
        val operations = Iso7816OperationsAdapter(KardReaderLogFake(), readerManager)

        // when
        val result = operations.sendApdu("00", "82", "02", "81", "1122334455667788", "")

        // then
        assertSoftly {
            result shouldBe SendApduResult.Success(StatusWord.Success, "1122")
            readerManager.sentCommands shouldContainExactly listOf("00820281081122334455667788")
        }
    }

    @Test
    fun `returns the status word from a failed apdu`() {
        // given
        val status = StatusWord.fromInt(0x6283)
        val readerManager = ReaderManagerFake(commands = mapOf("00B0000000" to ReaderManagerFake.error(status)))
        val operations = Iso7816OperationsAdapter(KardReaderLogFake(), readerManager)

        // when
        val result = operations.sendApdu("00", "B0", "00", "00", null, "00")

        // then
        result shouldBe SendApduResult.Failure(status)
    }

    @Test
    fun `exposes the raw status in a select failure`() {
        // given
        val status = StatusWord.fromInt(0x1234)
        val readerManager =
            ReaderManagerFake(
                commands = mapOf(ReaderManagerFake.select("3F00") to ReaderManagerFake.error(status)),
            )
        val operations = Iso7816OperationsAdapter(KardReaderLogFake(), readerManager)

        // when
        val result = operations.selectFile("3F00")

        // then
        assertSoftly {
            result.shouldBeTypeOf<SelectResult.Failure>()
            result.status.sw shouldBe 0x1234
        }
    }

    @Nested
    @DisplayName("read all records by file id")
    inner class ReadAllRecordsFID {
        @Test
        fun `returns the record data`() {
            // given
            val readerManager = readerManagerReadingRecordFile("2F00", listOf("0101", "0202"))
            val operations = Iso7816OperationsAdapter(KardReaderLogFake(), readerManager)

            // when
            val result = operations.readAllRecords("2F00")

            // then
            assertSoftly {
                result.shouldBeTypeOf<ReadRecordsResult.Success>()
                result.records shouldContainExactly listOf(RecordData.Visible("0101"), RecordData.Visible("0202"))
            }
        }

        @Test
        fun `logs the record data`() {
            // given
            val readerManager = readerManagerReadingRecordFile("2F00", listOf("0101", "0202"))
            val log = KardReaderLogFake()
            val operations = Iso7816OperationsAdapter(log, readerManager)

            // when
            operations.readAllRecords("2F00")

            // then
            log.lines shouldBe listOf("FID: 2F00", "0101", "0202")
        }

        @Test
        fun `sends the expected commands`() {
            // given
            val readerManager = readerManagerReadingRecordFile("2F00", listOf("0101", "0202"))
            val operations = Iso7816OperationsAdapter(KardReaderLogFake(), readerManager)

            // when
            operations.readAllRecords("2F00")

            // then
            readerManager.sentCommands shouldContainExactly
                listOf(
                    commandHex(APDU.buildSelectCommand("2F00")),
                    commandHex(APDU.buildReadRecordCommand(1, 0)),
                    commandHex(APDU.buildReadRecordCommand(2, 0)),
                    commandHex(APDU.buildReadRecordCommand(3, 0)),
                )
        }

        @Test
        fun `reports a missing selected file`() {
            // given
            val readerManager = readerManagerWithMissingFile("2F00")
            val operations = Iso7816OperationsAdapter(KardReaderLogFake(), readerManager)

            // when
            val result = operations.readAllRecords("2F00")

            // then
            result shouldBe ReadRecordsResult.FileNotFound
        }

        @Test
        fun `returns a failure when selecting the file fails`() {
            // given
            val status = StatusWord.fromInt(0x6986)
            val readerManager =
                readerManagerReadingRecordFile(
                    "2F00",
                    listOf("0101", "0202"),
                    ReaderManagerFake.error(status),
                )
            val operations = Iso7816OperationsAdapter(KardReaderLogFake(), readerManager)

            // when
            val result = operations.readAllRecords("2F00")

            // then
            assertSoftly {
                result.shouldBeTypeOf<ReadRecordsResult.Failure>()
                result.status shouldBe status
            }
        }

        @Test
        fun `returns a failure on an unexpected status word mid read`() {
            // given
            val status = StatusWord.fromInt(0x6283)
            val readerManager =
                readerManagerReadingRecordFile("2F00", listOf("0101", "0202"), lastRecordStatus = status)
            val operations = Iso7816OperationsAdapter(KardReaderLogFake(), readerManager)

            // when
            val result = operations.readAllRecords("2F00")

            // then
            assertSoftly {
                result.shouldBeTypeOf<ReadRecordsResult.Failure>()
                result.status shouldBe status
            }
        }

        @Test
        fun `does not log a missing file`() {
            // given
            val readerManager = readerManagerWithMissingFile("2F00")
            val log = KardReaderLogFake()
            val operations = Iso7816OperationsAdapter(log, readerManager)

            // when
            operations.readAllRecords("2F00")

            // then
            log.lines.shouldBeEmpty()
        }

        private fun readerManagerReadingRecordFile(
            fid: String,
            records: List<String>,
            selectResponse: SendCommandResult = ReaderManagerFake.success(),
            lastRecordStatus: StatusWord = StatusWord.RecordNotFound,
        ) = ReaderManagerFake(
            commands =
                buildMap {
                    put(commandHex(APDU.buildSelectCommand(fid)), selectResponse)
                    records.forEachIndexed { index, record ->
                        put(commandHex(APDU.buildReadRecordCommand(index + 1, 0)), ReaderManagerFake.success(record))
                    }
                    put(
                        commandHex(APDU.buildReadRecordCommand(records.size + 1, 0)),
                        ReaderManagerFake.error(lastRecordStatus),
                    )
                },
        )
    }

    @Nested
    @DisplayName("read binary file")
    inner class ReadBinaryFile {
        @Test
        fun `returns the file data`() {
            // given
            val readerManager = readerManagerReadingBinaryFile("2F01", listOf("AABB", "CCDD"))
            val operations = Iso7816OperationsAdapter(KardReaderLogFake(), readerManager)

            // when
            val result = operations.readBinaryFile("2F01")

            // then
            assertSoftly {
                result.shouldBeTypeOf<ReadBinaryResult.Success>()
                result.data shouldBe "AABBCCDD"
                result.truncated shouldBe false
            }
        }

        @Test
        fun `marks a binary read that stops on an error as truncated`() {
            // given
            val readerManager =
                readerManagerReadingBinaryFile("2F01", listOf("AABB", ""), StatusWord.SecurityStatusNotSatisfied)
            val operations = Iso7816OperationsAdapter(KardReaderLogFake(), readerManager)

            // when
            val result = operations.readBinaryFile("2F01")

            // then
            assertSoftly {
                result.shouldBeTypeOf<ReadBinaryResult.Success>()
                result.data shouldBe "AABB"
                result.truncated shouldBe true
            }
        }

        @Test
        fun `keeps the data sent with an end of file warning`() {
            // given
            val readerManager =
                readerManagerReadingBinaryFile("2F01", listOf("AABB"), StatusWord.fromInt(0x6282), "CCDD")
            val operations = Iso7816OperationsAdapter(KardReaderLogFake(), readerManager)

            // when
            val result = operations.readBinaryFile("2F01")

            // then
            result shouldBe ReadBinaryResult.Success("AABBCCDD")
        }

        @Test
        fun `ends cleanly on an offset outside the file after reading data`() {
            // given
            val readerManager =
                readerManagerReadingBinaryFile("2F01", listOf("AABB"), StatusWord.fromInt(0x6B00))
            val operations = Iso7816OperationsAdapter(KardReaderLogFake(), readerManager)

            // when
            val result = operations.readBinaryFile("2F01")

            // then
            result shouldBe ReadBinaryResult.Success("AABB")
        }

        @ParameterizedTest
        @CsvSource(
            "6B00, 0",
            "6A82, 1",
            "6982, 1",
        )
        fun `reports the status word that stopped a read`(
            sw: String,
            chunkCount: Int,
        ) {
            // given
            val status = StatusWord.fromInt(sw.toInt(16))
            val readerManager = readerManagerReadingBinaryFile("2F01", List(chunkCount) { "AABB" }, status)
            val operations = Iso7816OperationsAdapter(KardReaderLogFake(), readerManager)

            // when
            val result = operations.readBinaryFile("2F01")

            // then
            result shouldBe
                ReadBinaryResult.Success("AABB".repeat(chunkCount), truncated = true, stoppedBy = status)
        }

        @Test
        fun `stops before an offset that would be read as a short file id`() {
            // given
            val readerManager = readerManagerReadingBinaryFile("2F01", List(128) { "00".repeat(256) })
            val operations = Iso7816OperationsAdapter(KardReaderLogFake(), readerManager)

            // when
            val result = operations.readBinaryFile("2F01")

            // then
            assertSoftly {
                result.shouldBeTypeOf<ReadBinaryResult.Success>()
                result.truncated shouldBe true
                // one SELECT and 128 reads
                readerManager.sentCommands.size shouldBe 129
            }
        }

        @Test
        fun `does not read after a failed select`() {
            // given
            val status = StatusWord.fromInt(0x6985)
            val readerManager =
                ReaderManagerFake(
                    commands = mapOf(ReaderManagerFake.select("2F01") to ReaderManagerFake.error(status)),
                )
            val operations = Iso7816OperationsAdapter(KardReaderLogFake(), readerManager)

            // when
            val result = operations.readBinaryFile("2F01")

            // then
            assertSoftly {
                result shouldBe ReadBinaryResult.Failure(status)
                readerManager.sentCommands.size shouldBe 1
            }
        }

        @Test
        fun `logs the file data`() {
            // given
            val readerManager = readerManagerReadingBinaryFile("2F01", listOf("AABB", "CCDD"))
            val log = KardReaderLogFake()
            val operations = Iso7816OperationsAdapter(log, readerManager)

            // when
            operations.readBinaryFile("2F01")

            // then
            log.lines shouldBe listOf("FID: 2F01", "AABBCCDD")
        }

        @Test
        fun `sends the expected commands`() {
            // given
            val readerManager = readerManagerReadingBinaryFile("2F01", listOf("AABB", "CCDD"))
            val operations = Iso7816OperationsAdapter(KardReaderLogFake(), readerManager)

            // when
            operations.readBinaryFile("2F01")

            // then
            readerManager.sentCommands shouldContainExactly
                listOf(
                    commandHex(APDU.buildSelectCommand("2F01")),
                    commandHex(APDU.buildReadBinaryCommand(0, 0)),
                    commandHex(APDU.buildReadBinaryCommand(0x0002, 0)),
                    commandHex(APDU.buildReadBinaryCommand(0x0004, 0)),
                )
        }

        @Test
        fun `reports a missing selected file`() {
            // given
            val readerManager = readerManagerWithMissingFile("2F01")
            val operations = Iso7816OperationsAdapter(KardReaderLogFake(), readerManager)

            // when
            val result = operations.readBinaryFile("2F01")

            // then
            result shouldBe ReadBinaryResult.FileNotFound
        }

        @Test
        fun `does not log a missing file`() {
            // given
            val readerManager = readerManagerWithMissingFile("2F01")
            val log = KardReaderLogFake()
            val operations = Iso7816OperationsAdapter(log, readerManager)

            // when
            operations.readBinaryFile("2F01")

            // then
            log.lines.shouldBeEmpty()
        }

        private fun readerManagerReadingBinaryFile(
            fid: String,
            chunks: List<String>,
            lastChunkStatus: StatusWord = StatusWord.fromInt(0x6B00),
            lastChunkData: String = "",
        ) = ReaderManagerFake(
            commands =
                buildMap {
                    var offset = 0
                    put(commandHex(APDU.buildSelectCommand(fid)), ReaderManagerFake.success())
                    chunks.forEach { chunk ->
                        put(
                            commandHex(APDU.buildReadBinaryCommand(offset, 0)),
                            ReaderManagerFake.success(chunk),
                        )
                        offset += chunk.length / 2
                    }
                    put(
                        commandHex(APDU.buildReadBinaryCommand(offset, 0)),
                        ReaderManagerFake.error(lastChunkStatus, lastChunkData),
                    )
                },
        )
    }

    @Nested
    @DisplayName("read all records by short file id")
    inner class ReadAllRecordsSFI {
        @Test
        fun `returns the record data`() {
            // given
            val readerManager = readerManagerReadingSfiRecords(31, listOf("0101", "0202"))
            val operations = Iso7816OperationsAdapter(KardReaderLogFake(), readerManager)

            // when
            val result = operations.readAllRecords(31)

            // then
            assertSoftly(result) {
                shouldBeTypeOf<ReadRecordsResult.Success>()
                records shouldContainExactly listOf(RecordData.Visible("0101"), RecordData.Visible("0202"))
            }
        }

        @Test
        fun `logs the record data`() {
            // given
            val readerManager = readerManagerReadingSfiRecords(31, listOf("0101", "0202"))
            val log = KardReaderLogFake()
            val operations = Iso7816OperationsAdapter(log, readerManager)

            // when
            operations.readAllRecords(31)

            // then
            log.lines shouldBe listOf("SFI: 31", "0101", "0202")
        }

        @Test
        fun `sends the expected commands`() {
            // given
            val readerManager = readerManagerReadingSfiRecords(31, listOf("0101", "0202"))
            val operations = Iso7816OperationsAdapter(KardReaderLogFake(), readerManager)

            // when
            operations.readAllRecords(31)

            // then
            readerManager.sentCommands shouldContainExactly
                listOf(
                    commandHex(APDU.buildReadRecordCommand(1, 31)),
                    commandHex(APDU.buildReadRecordCommand(2, 31)),
                    commandHex(APDU.buildReadRecordCommand(3, 31)),
                )
        }

        @Test
        fun `reports a missing record file`() {
            // given
            val readerManager = readerManagerWithMissingRecordFile(31)
            val operations = Iso7816OperationsAdapter(KardReaderLogFake(), readerManager)

            // when
            val result = operations.readAllRecords(31)

            // then
            result shouldBe ReadRecordsResult.FileNotFound
        }

        @Test
        fun `returns a failure on an unexpected status word mid read`() {
            // given
            val status = StatusWord.fromInt(0x6283)
            val readerManager = readerManagerReadingSfiRecords(31, listOf("0101", "0202"), status)
            val operations = Iso7816OperationsAdapter(KardReaderLogFake(), readerManager)

            // when
            val result = operations.readAllRecords(31)

            // then
            assertSoftly {
                result.shouldBeTypeOf<ReadRecordsResult.Failure>()
                result.status shouldBe status
            }
        }

        @Test
        fun `hides the data when security status is not satisfied`() {
            // given
            val readerManager =
                ReaderManagerFake(
                    commands =
                        mapOf(
                            commandHex(APDU.buildReadRecordCommand(1, 22)) to
                                ReaderManagerFake.error(StatusWord.SecurityStatusNotSatisfied),
                            commandHex(APDU.buildReadRecordCommand(2, 22)) to
                                ReaderManagerFake.error(StatusWord.SecurityStatusNotSatisfied),
                            commandHex(APDU.buildReadRecordCommand(3, 22)) to
                                ReaderManagerFake.error(StatusWord.RecordNotFound),
                        ),
                )

            val operations = Iso7816OperationsAdapter(KardReaderLogFake(), readerManager)

            // when
            val result = operations.readAllRecords(22)

            // then
            assertSoftly(result) {
                shouldBeTypeOf<ReadRecordsResult.Success>()
                records shouldContainExactly listOf(RecordData.Hidden, RecordData.Hidden)
            }
        }

        private fun readerManagerReadingSfiRecords(
            sfi: Int,
            records: List<String>,
            lastRecordStatus: StatusWord = StatusWord.RecordNotFound,
        ) = ReaderManagerFake(
            commands =
                buildMap {
                    records.forEachIndexed { index, record ->
                        put(commandHex(APDU.buildReadRecordCommand(index + 1, sfi)), ReaderManagerFake.success(record))
                    }
                    put(
                        commandHex(APDU.buildReadRecordCommand(records.size + 1, sfi)),
                        ReaderManagerFake.error(lastRecordStatus),
                    )
                },
        )

        private fun readerManagerWithMissingRecordFile(sfi: Int) =
            ReaderManagerFake(
                commands =
                    mapOf(
                        commandHex(APDU.buildReadRecordCommand(1, sfi)) to
                            ReaderManagerFake.error(StatusWord.FileNotFound),
                    ),
            )
    }

    private fun commandHex(apdu: APDU): String = apdu.toHexString("")

    private fun readerManagerWithMissingFile(fid: String) =
        ReaderManagerFake(
            commands =
                mapOf(
                    commandHex(APDU.buildSelectCommand(fid)) to
                        ReaderManagerFake.error(StatusWord.FileNotFound),
                ),
        )
}

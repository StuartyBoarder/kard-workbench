package io.github.stuartyboarder.kardworkbench.iso7816.internal

import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.api.types.StatusWord
import io.github.stuartyboarder.kardworkbench.iso7816.api.Iso7816Operations
import io.github.stuartyboarder.kardworkbench.iso7816.api.ReadBinaryResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.ReadRecordResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.ReadRecordsResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.RecordData
import io.github.stuartyboarder.kardworkbench.iso7816.api.RecordData.Visible
import io.github.stuartyboarder.kardworkbench.iso7816.api.SelectResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.SendApduResult
import io.github.stuartyboarder.kardworkbench.reader.api.APDU
import io.github.stuartyboarder.kardworkbench.reader.api.APDU.Companion.buildReadBinaryCommand
import io.github.stuartyboarder.kardworkbench.reader.api.APDU.Companion.buildReadRecordCommand
import io.github.stuartyboarder.kardworkbench.reader.api.APDU.Companion.buildSelectCommand
import io.github.stuartyboarder.kardworkbench.reader.api.ReaderManager
import io.github.stuartyboarder.kardworkbench.reader.api.SendCommandResult
import io.github.stuartyboarder.kardworkbench.util.toHex
import kotlinx.io.bytestring.append
import kotlinx.io.bytestring.buildByteString

internal class Iso7816OperationsAdapter(
    private val log: CardLog,
    private val readerManager: ReaderManager,
) : Iso7816Operations {
    override fun sendApdu(
        cla: String,
        ins: String,
        p1: String,
        p2: String,
        data: String?,
        le: String?,
    ) = when (val response = readerManager.sendCommand(APDU.fromHex(cla, ins, p1, p2, data, le))) {
        is SendCommandResult.Success -> SendApduResult.Success(response.status, response.data.toHex())
        is SendCommandResult.Failure -> SendApduResult.Failure(response.status)
        is SendCommandResult.NotConnected -> SendApduResult.NotConnected
    }

    override fun selectFile(fid: String): SelectResult =
        when (val response = readerManager.sendCommand(buildSelectCommand(fid))) {
            is SendCommandResult.Success -> {
                SelectResult.Success
            }
            is SendCommandResult.Failure -> {
                if (response.status == StatusWord.FileNotFound) {
                    SelectResult.FileNotFound
                } else {
                    SelectResult.Failure(response.status)
                }
            }
            SendCommandResult.NotConnected -> {
                SelectResult.NotConnected
            }
        }

    override fun readBinary(
        offset: Int,
        length: Int,
    ): ReadBinaryResult =
        when (val response = readerManager.sendCommand(buildReadBinaryCommand(offset, length))) {
            is SendCommandResult.Success -> {
                ReadBinaryResult.Success(response.data.toHex())
            }
            is SendCommandResult.Failure -> {
                if (response.status == StatusWord.FileNotFound) {
                    ReadBinaryResult.FileNotFound
                } else {
                    ReadBinaryResult.Failure(response.status)
                }
            }
            SendCommandResult.NotConnected -> {
                ReadBinaryResult.NotConnected
            }
        }

    override fun readBinaryFile(fid: String): ReadBinaryResult {
        when (val selectResult = selectFile(fid)) {
            is SelectResult.Failure -> return ReadBinaryResult.Failure(selectResult.status)
            SelectResult.FileNotFound -> return ReadBinaryResult.FileNotFound
            SelectResult.NotConnected -> return ReadBinaryResult.NotConnected
            SelectResult.Success -> Unit
        }

        var truncated = false
        var stoppedBy: StatusWord? = null
        val data =
            buildByteString {
                var offset = 0
                while (true) {
                    // Above this, P1's top bit is set and cards read it as a short file ID.
                    if (offset > MAX_BINARY_OFFSET) {
                        truncated = true
                        break
                    }
                    when (val response = readerManager.sendCommand(buildReadBinaryCommand(offset, 0))) {
                        is SendCommandResult.Success -> {
                            if (response.data.size == 0) break
                            append(response.data)
                            offset += response.data.size
                        }
                        is SendCommandResult.Failure -> {
                            when {
                                response.status.sw == SW_END_OF_FILE -> {
                                    append(response.data)
                                }
                                // Reading exactly to the end leaves the next offset outside the file.
                                response.status.sw == SW_OFFSET_OUTSIDE_FILE && offset > 0 -> {
                                    Unit
                                }
                                else -> {
                                    truncated = true
                                    stoppedBy = response.status
                                }
                            }
                            break
                        }
                        SendCommandResult.NotConnected -> {
                            return ReadBinaryResult.NotConnected
                        }
                    }
                }
            }

        log.log {
            line("FID: $fid")
            line(data.toHex())
        }

        return ReadBinaryResult.Success(data.toHex(), truncated, stoppedBy)
    }

    override fun readRecord(
        record: Int,
        sfi: Int,
    ): ReadRecordResult =
        when (val response = readerManager.sendCommand(buildReadRecordCommand(record, sfi))) {
            is SendCommandResult.Success -> ReadRecordResult.Success(response.data.toHex())
            is SendCommandResult.Failure -> ReadRecordResult.Failure(response.status)
            is SendCommandResult.NotConnected -> ReadRecordResult.NotConnected
        }

    override fun readAllRecords(fid: String): ReadRecordsResult =
        when (val selectResult = selectFile(fid)) {
            SelectResult.Success -> {
                readAllRecordsInternal().also { result ->
                    if (result is ReadRecordsResult.Success) {
                        log.log {
                            line("FID: $fid")
                            addAll(result.records)
                        }
                    }
                }
            }
            SelectResult.FileNotFound -> {
                ReadRecordsResult.FileNotFound
            }
            is SelectResult.Failure -> {
                ReadRecordsResult.Failure(selectResult.status)
            }
            SelectResult.NotConnected -> {
                ReadRecordsResult.NotConnected
            }
        }

    override fun readAllRecords(sfi: Int) =
        readAllRecordsInternal(sfi).also { result ->
            if (result is ReadRecordsResult.Success) {
                log.log {
                    line("SFI: $sfi")
                    addAll(result.records)
                }
            }
        }

    private fun readAllRecordsInternal(sfi: Int = 0): ReadRecordsResult {
        val records = mutableListOf<RecordData>()
        for (i in 1..MAX_RECORDS) {
            when (val response = readerManager.sendCommand(buildReadRecordCommand(i, sfi))) {
                is SendCommandResult.Success -> {
                    records.add(Visible(response.data.toHex()))
                }
                is SendCommandResult.Failure -> {
                    if (response.status == StatusWord.FileNotFound) {
                        return ReadRecordsResult.FileNotFound
                    } else if (response.status == StatusWord.RecordNotFound) {
                        break
                    } else if (response.status == StatusWord.SecurityStatusNotSatisfied) {
                        records.add(RecordData.Hidden)
                    } else {
                        return ReadRecordsResult.Failure(response.status)
                    }
                }
                SendCommandResult.NotConnected -> {
                    return ReadRecordsResult.NotConnected
                }
            }
        }
        return ReadRecordsResult.Success(records)
    }

    private companion object {
        const val MAX_RECORDS = 255
        const val MAX_BINARY_OFFSET = 0x7FFF
        const val SW_END_OF_FILE = 0x6282
        const val SW_OFFSET_OUTSIDE_FILE = 0x6B00
    }
}

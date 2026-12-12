package io.github.stuartyboarder.kardworkbench.iso7816.internal

import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.api.types.StatusWord
import io.github.stuartyboarder.kardworkbench.iso7816.api.Iso7816Operations
import io.github.stuartyboarder.kardworkbench.iso7816.api.ReadBinaryResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.ReadRecordResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.ReadRecordsResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.RecordData
import io.github.stuartyboarder.kardworkbench.iso7816.api.SelectResult
import io.github.stuartyboarder.kardworkbench.iso7816.api.SendApduResult
import io.github.stuartyboarder.kardworkbench.reader.internal.APDU
import io.github.stuartyboarder.kardworkbench.reader.internal.APDU.Companion.buildReadBinaryCommand
import io.github.stuartyboarder.kardworkbench.reader.internal.APDU.Companion.buildReadRecordCommand
import io.github.stuartyboarder.kardworkbench.reader.internal.APDU.Companion.buildSelectCommand
import io.github.stuartyboarder.kardworkbench.reader.internal.ReaderManager
import io.github.stuartyboarder.kardworkbench.reader.internal.ReaderManagerFactory
import io.github.stuartyboarder.kardworkbench.util.toHex
import kotlinx.io.bytestring.append
import kotlinx.io.bytestring.buildByteString

internal class Iso7816OperationsAdapter(
    private val log: CardLog,
    private val readerManager: ReaderManager = ReaderManagerFactory.readerManager(log),
) : Iso7816Operations {
    override fun sendApdu(
        cla: String,
        ins: String,
        p1: String,
        p2: String,
        data: String?,
        le: String?,
    ): SendApduResult =
        readerManager.sendCommand(APDU.fromHex(cla, ins, p1, p2, data, le)).run {
            when {
                isSuccess -> SendApduResult.Success(status, this.data.toHex())
                else -> SendApduResult.Failure(status)
            }
        }

    override fun selectFile(fid: String): SelectResult =
        readerManager.sendCommand(buildSelectCommand(fid)).run {
            when {
                isSuccess -> SelectResult.Success
                status == StatusWord.FileNotFound -> SelectResult.FileNotFound
                else -> SelectResult.Failure(status)
            }
        }

    override fun readBinary(
        offset: Int,
        length: Int,
    ): ReadBinaryResult =
        readerManager.sendCommand(buildReadBinaryCommand(offset, length)).run {
            when {
                isSuccess -> ReadBinaryResult.Success(data.toHex())
                else -> ReadBinaryResult.Failure(status)
            }
        }

    override fun readBinaryFile(fid: String): ReadBinaryResult {
        if (selectFile(fid) == SelectResult.FileNotFound) {
            return ReadBinaryResult.FileNotFound
        }

        var truncated = false
        val data =
            buildByteString {
                var offset = 0
                do {
                    val response = readerManager.sendCommand(buildReadBinaryCommand(offset, 0))
                    append(response.data)
                    truncated = !response.isSuccess && response.status != StatusWord.FileNotFound
                    offset += 0x0100
                } while (response.isSuccess)
            }

        log.log {
            line("FID: $fid")
            line(data.toHex())
        }
        return ReadBinaryResult.Success(data.toHex(), truncated)
    }

    override fun readRecord(
        record: Int,
        sfi: Int,
    ): ReadRecordResult =
        readerManager.sendCommand(buildReadRecordCommand(record, sfi)).run {
            when {
                isSuccess -> ReadRecordResult.Success(data.toHex())
                else -> ReadRecordResult.Failure(status)
            }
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
            val response = readerManager.sendCommand(buildReadRecordCommand(i, sfi))
            when {
                response.isSuccess -> records.add(RecordData.Visible(response.data.toHex()))
                response.status == StatusWord.FileNotFound -> return ReadRecordsResult.FileNotFound
                response.status == StatusWord.RecordNotFound -> break
                response.status == StatusWord.SecurityStatusNotSatisfied -> records.add(RecordData.Hidden)
                else -> return ReadRecordsResult.Failure(response.status)
            }
        }
        return ReadRecordsResult.Success(records)
    }

    private companion object {
        const val MAX_RECORDS = 255
    }
}

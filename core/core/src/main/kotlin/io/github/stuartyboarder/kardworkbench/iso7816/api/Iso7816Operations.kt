package io.github.stuartyboarder.kardworkbench.iso7816.api

import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.iso7816.internal.Iso7816OperationsAdapter
import io.github.stuartyboarder.kardworkbench.reader.api.ReaderManager
import io.github.stuartyboarder.kardworkbench.reader.internal.LoggingReaderManager

fun Iso7816Operations(
    log: CardLog,
    readerManager: ReaderManager,
): Iso7816Operations =
    Iso7816OperationsAdapter(
        log = log,
        readerManager = LoggingReaderManager(readerManager, log),
    )

interface Iso7816Operations {
    fun sendApdu(
        cla: String,
        ins: String,
        p1: String,
        p2: String,
        data: String?,
        le: String?,
    ): SendApduResult

    fun selectFile(fid: String): SelectResult

    fun readBinary(
        offset: Int,
        length: Int,
    ): ReadBinaryResult

    fun readBinaryFile(fid: String): ReadBinaryResult

    fun readRecord(
        record: Int,
        sfi: Int,
    ): ReadRecordResult

    fun readAllRecords(fid: String): ReadRecordsResult

    fun readAllRecords(sfi: Int): ReadRecordsResult
}

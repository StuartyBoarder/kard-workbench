package io.github.stuartyboarder.kardworkbench.iso7816.api

import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.api.ReaderMode
import io.github.stuartyboarder.kardworkbench.iso7816.internal.Iso7816OperationsAdapter
import io.github.stuartyboarder.kardworkbench.reader.api.ReaderManager
import io.github.stuartyboarder.kardworkbench.reader.internal.ReaderManagerFactory
import io.github.stuartyboarder.kardworkbench.reader.internal.UnavailableReaderManager

fun Iso7816Operations(
    log: CardLog,
    mode: () -> ReaderMode = { ReaderMode.SIMULATED },
    readerManager: ReaderManager? = null,
): Iso7816Operations =
    Iso7816OperationsAdapter(
        log = log,
        readerManager = ReaderManagerFactory.readerManager(log, mode, real = readerManager ?: UnavailableReaderManager),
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

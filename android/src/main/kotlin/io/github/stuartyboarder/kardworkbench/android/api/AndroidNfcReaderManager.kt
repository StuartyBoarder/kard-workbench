package io.github.stuartyboarder.kardworkbench.android.api

import android.nfc.Tag
import io.github.stuartyboarder.kardworkbench.android.internal.IsoDepNfcConnection
import io.github.stuartyboarder.kardworkbench.android.internal.NfcReaderManager
import io.github.stuartyboarder.kardworkbench.reader.api.ReaderManager

/** Creates a reader backed by an ISO-DEP NFC tag discovered by Android. */
fun androidNfcReaderManager(tag: Tag): ReaderManager {
    val connection = IsoDepNfcConnection(tag)
    return NfcReaderManager { connection }
}

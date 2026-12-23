package io.github.stuartyboarder.kardworkbench.android.api

import android.app.Activity
import android.content.Context
import io.github.stuartyboarder.kardworkbench.android.internal.NfcReaderManager
import io.github.stuartyboarder.kardworkbench.reader.api.ReaderManager

fun androidReaderManager(): AndroidReaderManager = NfcReaderManager()

interface AndroidReaderManager : ReaderManager {
    fun onCreate(context: Context)

    fun onResume(activity: Activity)

    fun onPause(activity: Activity)

    fun register(callback: () -> Unit)
}

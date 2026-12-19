package io.github.stuartyboarder.kardworkbench.pcsc.api

import io.github.stuartyboarder.kardworkbench.pcsc.internal.SmartCardIOReaderManagerImpl
import io.github.stuartyboarder.kardworkbench.reader.api.ReaderManager

/** Creates a PC/SC-backed reader using the platform's `javax.smartcardio` terminal factory. */
fun smartCardIOReaderManager(): ReaderManager = SmartCardIOReaderManagerImpl()

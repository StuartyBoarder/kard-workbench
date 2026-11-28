package io.github.stuartyboarder.kardworkbench.reader.internal

import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.api.ReaderMode

internal object ReaderManagerFactory {
    private val simulatedReaderManager = SimulatedReaderManager()
    private val realReaderManager = SmartCardIOReaderManager()

    internal fun readerManager(
        log: CardLog,
        mode: ReaderMode = ReaderMode.SIMULATED,
        simulated: ReaderManager = simulatedReaderManager,
        real: ReaderManager = realReaderManager,
    ): ReaderManager =
        when (mode) {
            ReaderMode.SIMULATED -> LoggingReaderManager(simulated, log)
            ReaderMode.REAL -> LoggingReaderManager(real, log)
        }
}

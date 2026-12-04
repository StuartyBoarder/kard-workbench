package io.github.stuartyboarder.kardworkbench.reader.internal

import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.api.ReaderMode

internal object ReaderManagerFactory {
    private val simulatedReaderManager = SimulatedReaderManager()
    private val realReaderManager = SmartCardIOReaderManager()

    internal fun readerManager(
        log: CardLog,
        mode: () -> ReaderMode = { ReaderMode.SIMULATED },
        simulated: ReaderManager = simulatedReaderManager,
        real: ReaderManager = realReaderManager,
    ): ReaderManager =
        ModeSelectingReaderManager(
            mode = mode,
            simulated = LoggingReaderManager(simulated, log),
            real = LoggingReaderManager(real, log),
        )
}

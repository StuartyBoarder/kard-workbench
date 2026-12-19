package io.github.stuartyboarder.kardworkbench.reader.internal

import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.api.ReaderMode
import io.github.stuartyboarder.kardworkbench.reader.api.ReaderManager

internal object ReaderManagerFactory {
    private val simulatedReaderManager = SimulatedReaderManager()

    internal fun readerManager(
        log: CardLog,
        mode: () -> ReaderMode = { ReaderMode.SIMULATED },
        simulated: ReaderManager = simulatedReaderManager,
        real: ReaderManager = UnavailableReaderManager,
    ): ReaderManager =
        ModeSelectingReaderManager(
            mode = mode,
            simulated = LoggingReaderManager(simulated, log),
            real = LoggingReaderManager(real, log),
        )
}

package io.github.stuartyboarder.kardworkbench.reader.api

import io.github.stuartyboarder.kardworkbench.reader.internal.SimulatedReaderManager

/**
 * Creates an in-memory reader that answers a fixed set of test commands, for trying the
 * library without hardware. Share one instance between operations: it keeps selection state.
 */
fun simulatedReaderManager(): ReaderManager = SimulatedReaderManager()

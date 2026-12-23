package io.github.stuartyboarder.kardworkbench.itso.api

import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.itso.internal.ItsoOperationsAdapter
import io.github.stuartyboarder.kardworkbench.reader.api.ReaderManager
import io.github.stuartyboarder.kardworkbench.reader.internal.LoggingReaderManager

fun ItsoOperations(
    log: CardLog,
    readerManager: ReaderManager,
): ItsoOperations =
    ItsoOperationsAdapter(
        log = log,
        readerManager = LoggingReaderManager(readerManager, log),
    )

interface ItsoOperations {
    /**
     * Reads the shell without knowing the card type, trying CMD2 and then CMD7. If neither
     * succeeds, a recognised card's error is returned in preference to
     * [ReadItsoShellResult.NoItsoApplication].
     */
    fun readShell(): ReadItsoShellResult {
        val cmd2 = readShellCmd2()
        if (cmd2 is ReadItsoShellResult.Success || cmd2 == ReadItsoShellResult.NotConnected) return cmd2

        val cmd7 = readShellCmd7()
        return if (cmd7 == ReadItsoShellResult.NoItsoApplication) cmd2 else cmd7
    }

    fun readShellCmd2(): ReadItsoShellResult

    fun readShellCmd7(): ReadItsoShellResult
}

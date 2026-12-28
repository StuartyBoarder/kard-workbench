package io.github.stuartyboarder.kardworkbench.itso.api

import io.github.stuartyboarder.kardworkbench.api.types.StatusWord
import kotlinx.serialization.Serializable

sealed interface ReadItsoShellResult {
    @Serializable
    data class Success(
        val shellEnvironment: ShellEnvironmentDataGroup,
        val directory: DirectoryDataGroup,
        val ipes: List<IpeData> = emptyList(),
        // The cyclic log, newest first, with unparsed records last.
        val transientTickets: List<TransientTicketRecord> = emptyList(),
    ) : ReadItsoShellResult

    data object NoItsoApplication : ReadItsoShellResult

    data object InvalidShellEnvironment : ReadItsoShellResult

    data object InvalidDirectory : ReadItsoShellResult

    data class ReadSectorFailed(
        val sectorNumber: Int,
        val statusWord: StatusWord,
    ) : ReadItsoShellResult

    data object NotConnected : ReadItsoShellResult
}

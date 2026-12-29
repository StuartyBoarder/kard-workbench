package io.github.stuartyboarder.kardworkbench.itso.api

import io.github.stuartyboarder.kardworkbench.api.types.StatusWord
import kotlinx.serialization.Serializable

sealed interface ReadItsoShellResult {
    @Serializable
    data class Success(
        val shellEnvironment: ShellEnvironmentDataGroup,
        val directory: DirectoryDataGroup,
        val items: List<DirectoryItem> = emptyList(),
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

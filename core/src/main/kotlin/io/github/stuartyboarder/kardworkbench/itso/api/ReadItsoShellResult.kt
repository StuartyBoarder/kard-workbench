package io.github.stuartyboarder.kardworkbench.itso.api

import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDirectoryDataGroup
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoShellEnvironmentDataGroup

sealed interface ReadItsoShellResult {
    data class Success(
        val shellEnvironment: ItsoShellEnvironmentDataGroup,
        val directory: ItsoDirectoryDataGroup,
        val ipes: List<ItsoIpeData> = emptyList(),
        val ipeWarnings: List<ItsoIpeWarning> = emptyList(),
    ) : ReadItsoShellResult

    data object NoItsoApplication : ReadItsoShellResult

    data object Failure : ReadItsoShellResult
}

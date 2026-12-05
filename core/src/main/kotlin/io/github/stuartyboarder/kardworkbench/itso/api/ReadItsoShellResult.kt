package io.github.stuartyboarder.kardworkbench.itso.api

import kotlinx.serialization.Serializable

sealed interface ReadItsoShellResult {
    @Serializable
    data class Success(
        val shellEnvironment: ItsoShellEnvironmentDataGroup,
        val directory: ItsoDirectoryDataGroup,
        val ipes: List<IpeData> = emptyList(),
    ) : ReadItsoShellResult

    data object NoItsoApplication : ReadItsoShellResult

    data object Failure : ReadItsoShellResult
}

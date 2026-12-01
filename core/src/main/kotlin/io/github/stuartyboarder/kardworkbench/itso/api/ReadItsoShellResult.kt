package io.github.stuartyboarder.kardworkbench.itso.api

sealed interface ReadItsoShellResult {
    data class Success(
        val shellEnvironment: ItsoShellEnvironmentDataGroup,
        val directory: ItsoDirectoryDataGroup,
        val ipes: List<IpeData> = emptyList(),
    ) : ReadItsoShellResult

    data object NoItsoApplication : ReadItsoShellResult

    data object Failure : ReadItsoShellResult
}

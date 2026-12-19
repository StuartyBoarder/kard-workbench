package io.github.stuartyboarder.kardworkbench.itso.internal

import kotlinx.serialization.json.Json

internal object StationRepository {
    private val nlcToStation: Map<String, String> by lazy {
        val rawJson =
            requireNotNull(
                this::class.java.getResourceAsStream("/stations.json"),
            ) { "stations.json missing from resources" }
                .bufferedReader()
                .use { it.readText() }

        Json.decodeFromString<Map<String, String>>(rawJson)
    }

    fun getStationName(nlc: String): String? = nlcToStation[nlc.padStart(4, '0')]
}

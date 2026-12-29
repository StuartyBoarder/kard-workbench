package io.github.stuartyboarder.kardworkbench.itso.internal

import kotlinx.serialization.json.Json

internal object BusStopRepository {
    private val naptanToStop: Map<String, String> by lazy {
        val rawJson =
            requireNotNull(
                this::class.java.getResourceAsStream("/naptan.json"),
            ) { "naptan.json missing from resources" }
                .bufferedReader()
                .use { it.readText() }

        Json.decodeFromString<Map<String, String>>(rawJson)
    }

    fun getStopName(busStopCode: String): String? = naptanToStop[busStopCode.padStart(8, '0')]
}

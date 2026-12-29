package io.github.stuartyboarder.kardworkbench.itso.internal

/**
 * Looks up bus stop names in `naptan.tsv`: one `code<TAB>name` line per stop, sorted by its 8-digit code.
 *
 * The file is searched as raw bytes, so only the matching name is ever decoded into a String.
 */
internal object BusStopRepository {
    private const val CODE_LENGTH = 8
    private const val NEW_LINE = '\n'.code.toByte()

    private val stops: ByteArray by lazy {
        requireNotNull(
            this::class.java.getResourceAsStream("/naptan.tsv"),
        ) { "naptan.tsv missing from resources" }
            .use { it.readBytes() }
    }

    fun getStopName(busStopCode: String): String? {
        val code = busStopCode.padStart(CODE_LENGTH, '0')
        if (code.length != CODE_LENGTH) return null

        // low and high are always the start of a line, or the end of the file.
        var low = 0
        var high = stops.size
        while (low < high) {
            var start = (low + high) / 2
            while (start > low && stops[start - 1] != NEW_LINE) start--
            var end = start
            while (end < high && stops[end] != NEW_LINE) end++

            val comparison = code.compareTo(String(stops, start, CODE_LENGTH, Charsets.US_ASCII))
            when {
                comparison < 0 -> high = start
                comparison > 0 -> low = end + 1
                else -> return String(stops, start + CODE_LENGTH + 1, end - start - CODE_LENGTH - 1, Charsets.UTF_8)
            }
        }
        return null
    }
}

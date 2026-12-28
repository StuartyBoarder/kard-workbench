package io.github.stuartyboarder.kardworkbench.app.android

private const val MAX_CAUSES = 10

/** Stands in for a crash, keeping its type and stack trace but not its message. */
internal class SanitisedThrowable(
    type: String,
    cause: Throwable?,
) : RuntimeException(type, cause)

/**
 * Exception messages can quote card numbers or APDU bytes, so only the type and
 * stack trace of each link in the cause chain are kept.
 */
internal fun Throwable.withoutMessages(depth: Int = 0): Throwable {
    val safeCause = cause?.takeIf { depth < MAX_CAUSES }?.withoutMessages(depth + 1)
    return SanitisedThrowable(javaClass.name, safeCause).also { it.stackTrace = stackTrace }
}

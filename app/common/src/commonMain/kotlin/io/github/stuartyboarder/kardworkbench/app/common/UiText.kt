package io.github.stuartyboarder.kardworkbench.app.common

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/** Text for the UI that is turned into a String only where it is shown, so it follows the current language. */
sealed interface UiText {
    /** Text that is not translated, such as a value read from a card. */
    data class Literal(
        val value: String,
    ) : UiText

    /** A string resource. Arguments that are themselves [UiText] are resolved first. */
    data class Resource(
        val id: StringResource,
        val args: List<Any> = emptyList(),
    ) : UiText
}

@Composable
fun UiText.resolve(): String =
    when (this) {
        is UiText.Literal -> {
            value
        }
        is UiText.Resource -> {
            val resolved = args.map { if (it is UiText) it.resolve() else it.toString() }
            stringResource(id, *resolved.toTypedArray())
        }
    }

/** [resolve] for code that is not composable. */
suspend fun UiText.load(): String =
    when (this) {
        is UiText.Literal -> {
            value
        }
        is UiText.Resource -> {
            val resolved = args.map { if (it is UiText) it.load() else it.toString() }
            getString(id, *resolved.toTypedArray())
        }
    }

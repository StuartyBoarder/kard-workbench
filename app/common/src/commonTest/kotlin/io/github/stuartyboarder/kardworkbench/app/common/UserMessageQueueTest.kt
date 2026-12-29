package io.github.stuartyboarder.kardworkbench.app.common

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class UserMessageQueueTest {
    @Test
    fun `keeps messages without dropping older ones`() {
        // given
        val ids =
            listOf(
                MessageId.REFRESH_READERS,
                MessageId.CONNECT_READER,
                MessageId.SEND_APDU,
                MessageId.SELECT_FILE,
                MessageId.READ_BINARY,
                MessageId.READ_RECORD,
            )

        // when
        val state =
            ids.fold(KardReaderUiState()) { current, id ->
                current.showMessage(id, message())
            }

        // then
        state.messages.map { it.id } shouldBe ids
    }

    @Test
    fun `keeps repeated messages as separate entries`() {
        // given
        val state = KardReaderUiState()

        // when
        val updated =
            state
                .showMessage(MessageId.SELECT_FILE, message("first"))
                .showMessage(MessageId.READ_RECORD, message("second"))
                .showMessage(MessageId.SELECT_FILE, message("third"))

        // then
        updated.messages.map { it.message } shouldBe
            listOf(
                UiText.Literal("first"),
                UiText.Literal("second"),
                UiText.Literal("third"),
            )
    }

    @Test
    fun `dismissing a message removes only the matching entry`() {
        // given
        val state =
            KardReaderUiState()
                .showMessage(MessageId.SELECT_FILE, message("first"))
                .showMessage(MessageId.SELECT_FILE, message("second"))

        // when
        val updated = state.dismissMessage(1)

        // then
        updated.messages.map { it.message } shouldBe listOf(UiText.Literal("first"))
    }

    @Test
    fun `dismissing all messages clears the queue`() {
        // given
        val state =
            KardReaderUiState()
                .showMessage(MessageId.SELECT_FILE, message("first"))
                .showMessage(MessageId.READ_RECORD, message("second"))

        // when
        val updated = state.dismissAllMessages()

        // then
        updated.messages shouldBe emptyList()
    }

    private fun message(text: String = "message") = MessageContent(MessageSeverity.WARNING, UiText.Literal(text))
}

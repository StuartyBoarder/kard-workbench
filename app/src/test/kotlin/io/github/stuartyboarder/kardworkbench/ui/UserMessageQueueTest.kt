package io.github.stuartyboarder.kardworkbench.ui

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class UserMessageQueueTest {
    @Test
    fun `keeps messages without dropping older ones`() {
        val ids =
            listOf(
                MessageId.REFRESH_READERS,
                MessageId.CONNECT_READER,
                MessageId.SEND_APDU,
                MessageId.SELECT_FILE,
                MessageId.READ_BINARY,
                MessageId.READ_RECORD,
            )

        val state =
            ids.fold(KardReaderUiState()) { current, id ->
                current.showMessage(id, message())
            }

        state.messages.map { it.id } shouldBe ids
    }

    @Test
    fun `keeps repeated messages as separate entries`() {
        val state =
            KardReaderUiState()
                .showMessage(MessageId.SELECT_FILE, message("first"))
                .showMessage(MessageId.READ_RECORD, message("second"))
                .showMessage(MessageId.SELECT_FILE, message("third"))

        state.messages.map { it.message } shouldBe listOf("first", "second", "third")
    }

    @Test
    fun `dismissing a message removes only the matching entry`() {
        val state =
            KardReaderUiState()
                .showMessage(MessageId.SELECT_FILE, message("first"))
                .showMessage(MessageId.SELECT_FILE, message("second"))
                .dismissMessage(1)

        state.messages.map { it.message } shouldBe listOf("first")
    }

    @Test
    fun `dismissing all messages clears the queue`() {
        val state =
            KardReaderUiState()
                .showMessage(MessageId.SELECT_FILE, message("first"))
                .showMessage(MessageId.READ_RECORD, message("second"))
                .dismissAllMessages()

        state.messages shouldBe emptyList()
    }

    private fun message(text: String = "message") = MessageContent(MessageSeverity.WARNING, text)
}

package io.github.stuartyboarder.kardworkbench.ui

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class UserMessageQueueTest {
    @Test
    fun `keeps at most five messages, dropping the oldest`() {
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

        state.messages.map { it.id } shouldBe ids.drop(1)
    }

    @Test
    fun `a repeated message moves to the end without duplicating`() {
        val state =
            KardReaderUiState()
                .showMessage(MessageId.SELECT_FILE, message())
                .showMessage(MessageId.READ_RECORD, message())
                .showMessage(MessageId.SELECT_FILE, message())

        state.messages.map { it.id } shouldBe listOf(MessageId.READ_RECORD, MessageId.SELECT_FILE)
    }

    private fun message() = MessageContent(MessageSeverity.WARNING, "message")
}

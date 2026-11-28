package io.github.stuartyboarder.kardworkbench.ui

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import java.io.File
import java.nio.file.Files

class StoredApduTest {
    @Test
    fun `loads stored apdus from a json file`() {
        val file = Files.createTempFile("kardreader-apdus", ".json").toFile()
        file.writeText(
            """
            [
              {
                "name": "A",
                "cla": "00",
                "ins": "A4",
                "p1": "00",
                "p2": "00",
                "data": "3F00"
              }
            ]
            """.trimIndent(),
        )
        try {
            val stored = file.readStoredApduList()

            stored.size shouldBe 1
            stored[0].name shouldBe "A"
            stored[0].cla shouldBe "00"
            stored[0].ins shouldBe "A4"
            stored[0].data shouldBe "3F00"
            stored[0].le shouldBe null
        } finally {
            file.delete()
        }
    }

    @Test
    fun `readStoredApduList returns an empty list when the file does not exist`() {
        // given
        val missing = File("definitely-not-here-${System.nanoTime()}.json")

        // expect
        missing.readStoredApduList() shouldBe emptyList()
    }

    @Test
    fun `lc and le fields are preserved when present`() {
        val file = Files.createTempFile("kardreader-apdus", ".json").toFile()
        file.writeText(
            """
            [
              {
                "name": "VERIFY",
                "cla": "90",
                "ins": "18",
                "p1": "00",
                "p2": "00",
                "lc": "10",
                "data": "4954534F",
                "le": "00"
              }
            ]
            """.trimIndent(),
        )
        try {
            val stored = file.readStoredApduList().single()

            stored.lc shouldBe "10"
            stored.data shouldBe "4954534F"
            stored.le shouldBe "00"
        } finally {
            file.delete()
        }
    }
}

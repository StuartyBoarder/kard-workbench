package io.github.stuartyboarder.kardworkbench.ui

import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import org.junit.jupiter.api.Test
import java.nio.file.Files
import java.nio.file.Path

class StoredApduResourceLocationTest {
    @Test
    fun `loads stored apdus from the packaged resource directory`() {
        val resources = Files.createTempDirectory("kard-workbench-resources")
        try {
            writeStoredApdus(resources.resolve("data"), "BUNDLED APDU")

            withSystemProperty(COMPOSE_RESOURCES_DIR_PROPERTY, resources.toString()) {
                val model = KardReaderViewModel(dispatcher = Dispatchers.Unconfined)
                try {
                    model.uiState.value.storedApduNames shouldBe listOf("BUNDLED APDU")
                } finally {
                    model.close()
                }
            }
        } finally {
            resources.toFile().deleteRecursively()
        }
    }

    @Test
    fun `prefers a user override to bundled stored apdus`() {
        val home = Files.createTempDirectory("kard-workbench-home")
        val resources = Files.createTempDirectory("kard-workbench-resources")
        try {
            writeStoredApdus(home.resolve(".kardworkbench"), "USER APDU")
            writeStoredApdus(resources.resolve("data"), "BUNDLED APDU")

            withSystemProperty("user.home", home.toString()) {
                withSystemProperty(COMPOSE_RESOURCES_DIR_PROPERTY, resources.toString()) {
                    val model = KardReaderViewModel(dispatcher = Dispatchers.Unconfined)
                    try {
                        model.uiState.value.storedApduNames shouldBe listOf("USER APDU")
                    } finally {
                        model.close()
                    }
                }
            }
        } finally {
            home.toFile().deleteRecursively()
            resources.toFile().deleteRecursively()
        }
    }

    @Test
    fun `uses the source tree resource directory when present`() {
        val root = Files.createTempDirectory("kard-workbench-resolution")
        try {
            val workingDir = root.resolve("work")
            writeStoredApdus(workingDir.resolve("appResources/common/data"), "SOURCE APDU")

            val resolved =
                resolveStoredApduFile(
                    userHome = root.resolve("home").toFile(),
                    composeResourcesDir = null,
                    workingDir = workingDir.toFile(),
                )

            resolved shouldBe workingDir.resolve("appResources/common/data/apdu.json").toFile()
        } finally {
            root.toFile().deleteRecursively()
        }
    }

    @Test
    fun `falls back to the working directory when no resource directory is configured`() {
        val root = Files.createTempDirectory("kard-workbench-resolution")
        try {
            val workingDir = root.resolve("work")

            val resolved =
                resolveStoredApduFile(
                    userHome = root.resolve("home").toFile(),
                    composeResourcesDir = null,
                    workingDir = workingDir.toFile(),
                )

            resolved shouldBe workingDir.resolve("data/apdu.json").toFile()
        } finally {
            root.toFile().deleteRecursively()
        }
    }

    private fun writeStoredApdus(
        directory: Path,
        name: String,
    ) {
        Files.createDirectories(directory)
        directory.resolve("apdu.json").toFile().writeText(
            """
            [
              {
                "name": "$name",
                "cla": "00",
                "ins": "A4",
                "p1": "00",
                "p2": "00"
              }
            ]
            """.trimIndent(),
        )
    }

    private fun withSystemProperty(
        name: String,
        value: String,
        block: () -> Unit,
    ) {
        val previous = System.getProperty(name)
        try {
            System.setProperty(name, value)
            block()
        } finally {
            if (previous == null) {
                System.clearProperty(name)
            } else {
                System.setProperty(name, previous)
            }
        }
    }
}

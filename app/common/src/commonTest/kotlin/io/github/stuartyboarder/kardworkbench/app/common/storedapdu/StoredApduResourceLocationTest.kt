package io.github.stuartyboarder.kardworkbench.app.common.storedapdu

// import io.github.stuartyboarder.kardworkbench.app.common.KardReaderViewModel
// import io.github.stuartyboarder.kardworkbench.app.common.MessageId
// import io.github.stuartyboarder.kardworkbench.app.common.MessageSeverity
// import io.kotest.assertions.assertSoftly
// import io.kotest.matchers.nulls.shouldBeNull
// import io.kotest.matchers.shouldBe
// import kotlinx.coroutines.Dispatchers
// import org.junit.jupiter.api.Test
// import java.nio.file.Files
// import java.nio.file.Path
//
class StoredApduResourceLocationTest {
//    @Test
//    fun `loads stored apdus from the packaged resource directory`() {
//        // given
//        val resources = Files.createTempDirectory("kard-workbench-resources")
//        try {
//            writeStoredApdus(resources.resolve("data"), "BUNDLED APDU")
//
//            withSystemProperty(COMPOSE_RESOURCES_DIR_PROPERTY, resources.toString()) {
//                // when
//                val model = KardReaderViewModel(dispatcher = Dispatchers.Unconfined)
//                try {
//                    // then
//                    model.uiState.value.apduState.storedApduNames shouldBe listOf("BUNDLED APDU")
//                } finally {
//                    model.close()
//                }
//            }
//        } finally {
//            resources.toFile().deleteRecursively()
//        }
//    }
//
//    @Test
//    fun `prefers a user override to bundled stored apdus`() {
//        // given
//        val home = Files.createTempDirectory("kard-workbench-home")
//        val resources = Files.createTempDirectory("kard-workbench-resources")
//        try {
//            writeStoredApdus(home.resolve(".kardworkbench"), "USER APDU")
//            writeStoredApdus(resources.resolve("data"), "BUNDLED APDU")
//
//            withSystemProperty("user.home", home.toString()) {
//                withSystemProperty(COMPOSE_RESOURCES_DIR_PROPERTY, resources.toString()) {
//                    // when
//                    val model = KardReaderViewModel(dispatcher = Dispatchers.Unconfined)
//                    try {
//                        // then
//                        model.uiState.value.apduState.storedApduNames shouldBe listOf("USER APDU")
//                    } finally {
//                        model.close()
//                    }
//                }
//            }
//        } finally {
//            home.toFile().deleteRecursively()
//            resources.toFile().deleteRecursively()
//        }
//    }
//
//    @Test
//    fun `shows a warning when the stored apdu file is malformed`() {
//        // given
//        val home = Files.createTempDirectory("kard-workbench-home")
//        val resources = Files.createTempDirectory("kard-workbench-resources")
//        try {
//            Files.createDirectories(resources.resolve("data"))
//            resources.resolve("data/apdu.json").toFile().writeText("{ not json")
//
//            withSystemProperty("user.home", home.toString()) {
//                withSystemProperty(COMPOSE_RESOURCES_DIR_PROPERTY, resources.toString()) {
//                    // when
//                    val model = KardReaderViewModel(dispatcher = Dispatchers.Unconfined)
//                    try {
//                        // then
//                        val message =
//                            model.uiState.value.messages
//                                .single()
//                        assertSoftly(message) {
//                            id shouldBe MessageId.STORED_APDUS
//                            severity shouldBe MessageSeverity.WARNING
//                        }
//                        model.uiState.value.apduState.storedApduNames shouldBe emptyList()
//                    } finally {
//                        model.close()
//                    }
//                }
//            }
//        } finally {
//            home.toFile().deleteRecursively()
//            resources.toFile().deleteRecursively()
//        }
//    }
//
//    @Test
//    fun `uses a user override when no bundled resource directory is configured`() {
//        // given
//        val home = Files.createTempDirectory("kard-workbench-home")
//        try {
//            writeStoredApdus(home.resolve(".kardworkbench"), "USER APDU")
//
//            // when
//            val resolved = resolveStoredApduFile(userHome = home.toFile(), composeResourcesDir = null)
//
//            // then
//            resolved shouldBe home.resolve(".kardworkbench/apdu.json").toFile()
//        } finally {
//            home.toFile().deleteRecursively()
//        }
//    }
//
//    @Test
//    fun `returns no file when neither an override nor bundled resources exist`() {
//        // given
//        val home = Files.createTempDirectory("kard-workbench-home")
//        try {
//            // when
//            val resolved = resolveStoredApduFile(userHome = home.toFile(), composeResourcesDir = null)
//
//            // then
//            resolved.shouldBeNull()
//        } finally {
//            home.toFile().deleteRecursively()
//        }
//    }
//
//    private fun writeStoredApdus(
//        directory: Path,
//        name: String,
//    ) {
//        Files.createDirectories(directory)
//        directory.resolve("apdu.json").toFile().writeText(
//            """
//            [
//              {
//                "name": "$name",
//                "cla": "00",
//                "ins": "A4",
//                "p1": "00",
//                "p2": "00"
//              }
//            ]
//            """.trimIndent(),
//        )
//    }
//
//    private fun withSystemProperty(
//        name: String,
//        value: String,
//        block: () -> Unit,
//    ) {
//        val previous = System.getProperty(name)
//        try {
//            System.setProperty(name, value)
//            block()
//        } finally {
//            if (previous == null) {
//                System.clearProperty(name)
//            } else {
//                System.setProperty(name, previous)
//            }
//        }
//    }
}

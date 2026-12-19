package io.github.stuartyboarder.kardworkbench

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.architecture.KoArchitectureCreator
import com.lemonappdev.konsist.api.architecture.Layer
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.verify.assertFalse
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.jupiter.api.Test

// TODO either movel this globally or introduce module tests
class ArchitectureKonsistTest {
    @Test
    fun `production code lives in the kardworkbench package`() {
        listOf("core/core", "core/pcsc", "core/android", "app/desktop")
            .flatMap { Konsist.scopeFromProduction(moduleName = it).files }
            .assertTrue(strict = true) { it.hasPackage("io.github.stuartyboarder.kardworkbench..") }
    }

    @Test
    fun `public types live only in api packages`() {
        coreScope
            .classesAndInterfacesAndObjects(includeNested = false, includeLocal = false)
            .filterNot { it.resideInPackage("..api..") }
            .assertFalse(strict = true) { it.hasPublicOrDefaultModifier }
    }

    @Test
    fun `internal packages are isolated by feature`() {
        with(KoArchitectureCreator) {
            architectureFiles.assertArchitecture {
                val core = Layer("Core internal", "io.github.stuartyboarder.kardworkbench.internal..")
                val reader = Layer("Reader internal", "io.github.stuartyboarder.kardworkbench.reader.internal..")
                val emv = Layer("EMV internal", "io.github.stuartyboarder.kardworkbench.emv.internal..")
                val itso = Layer("ITSO internal", "io.github.stuartyboarder.kardworkbench.itso.internal..")
                val iso = Layer("ISO internal", "io.github.stuartyboarder.kardworkbench.iso7816.internal..")
                val script = Layer("Script internal", "io.github.stuartyboarder.kardworkbench.script.internal..")
                val util = Layer("Util", "io.github.stuartyboarder.kardworkbench.util..")

                core.doesNotDependOn(emv, itso, iso, script)
                reader.doesNotDependOn(core, emv, itso, iso, script)
                emv.doesNotDependOn(core, itso, iso, script)
                itso.doesNotDependOn(core, emv, iso, script)
                iso.doesNotDependOn(core, emv, itso, script)
                script.doesNotDependOn(core, emv, itso)
                util.dependsOnNothing()
            }
        }
    }

    @Test
    fun `keeps core independent of UI frameworks`() {
        coreFiles.assertFalse(strict = true) { file ->
            file.hasImport { import ->
                uiFrameworkPrefixes.any { import.hasNameStartingWith(it) }
            }
        }
    }

    @Test
    fun `library public types live only in api packages`() {
        listOf("core/pcsc", "core/android")
            .flatMap {
                Konsist
                    .scopeFromProduction(moduleName = it)
                    .classesAndInterfacesAndObjects(includeNested = false, includeLocal = false)
            }.filterNot { it.resideInPackage("..api..") }
            .assertFalse(strict = true) { it.hasPublicOrDefaultModifier }
    }

    @Test
    fun `confines smartcardio to the pcsc module`() {
        listOf("core/core", "core/android", "app/desktop")
            .flatMap { Konsist.scopeFromProduction(moduleName = it).files }
            .assertFalse(strict = true) { file ->
                file.hasImport { it.hasNameStartingWith("javax.smartcardio") }
            }
        Konsist
            .scopeFromProduction(moduleName = "core/pcsc")
            .files
            .filterNot { it.hasPackage("..pcsc.internal..") }
            .assertFalse(strict = true) { file ->
                file.hasImport { it.hasNameStartingWith("javax.smartcardio") }
            }
    }

    @Test
    fun `confines Android NFC APIs to the android module`() {
        listOf("core/core", "core/pcsc", "app/desktop")
            .flatMap { Konsist.scopeFromProduction(moduleName = it).files }
            .assertFalse(strict = true) { file ->
                file.hasImport { it.hasNameStartingWith("android.nfc") }
            }
    }

    @Test
    fun `keeps EMV application classes out of other internal packages`() {
        coreFiles
            .filterNot { it.hasPackage("..emv.internal..") || it.hasPackage("..emv.api..") }
            .assertFalse(strict = true) { file ->
                file.hasImport { import ->
                    emvApplicationPrefixes.any { import.hasNameStartingWith(it) }
                }
            }
    }

    @Test
    fun `public API does not expose third-party EMV library types`() {
        coreFiles
            .filter { it.hasPackage("..api..") }
            .assertFalse(strict = true) { file ->
                file.hasImport { import ->
                    import.hasNameStartingWith("com.github.devnied") || import.hasNameStartingWith("fr.devnied")
                }
            }
    }

    @Test
    fun `confines BER-TLV parsing to emv and itso internals`() {
        coreFiles
            .filterNot { it.hasPackage("..emv.internal..") || it.hasPackage("..itso.internal..") }
            .assertFalse(strict = true) { file ->
                file.hasImport { it.hasNameStartingWith("com.github.devnied.emvnfccard.iso7816emv") }
            }
    }

    companion object {
        private val coreScope = Konsist.scopeFromProduction(moduleName = "core/core")
        private val coreFiles: List<KoFileDeclaration> = coreScope.files
        private val architectureFiles = coreFiles.filterNot { it.hasPackage("..api..") }
        private val uiFrameworkPrefixes =
            listOf("androidx", "org.jetbrains.compose", "javax.swing", "javafx")
        private val emvApplicationPrefixes =
            listOf(
                "com.github.devnied.emvnfccard.enums",
                "com.github.devnied.emvnfccard.model",
                "com.github.devnied.emvnfccard.parser",
                "fr.devnied",
            )
    }
}

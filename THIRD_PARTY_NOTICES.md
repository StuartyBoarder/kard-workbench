# Third-party notices

Kard Workbench uses the following open-source dependencies. This file covers
the direct dependencies declared in `gradle/libs.versions.toml`; their
transitive dependencies are resolved by Gradle at build time and remain under
their own licenses. The in-app About view is generated from the resolved Gradle
graph, so it also lists transitive dependencies. No third-party source code is
vendored in this repository; the only bundled third-party artifact is the Gradle
wrapper JAR, which contains its own Apache-2.0 license text.

Versions are pinned in `gradle/libs.versions.toml` and
`gradle/wrapper/gradle-wrapper.properties`.

## Runtime dependencies

| Dependency                                            | License                 | Project                                                 |
|-------------------------------------------------------|-------------------------|---------------------------------------------------------|
| AboutLibraries (core, compose)                        | Apache-2.0              | https://github.com/mikepenz/AboutLibraries              |
| Kotlin / Kotlin standard library                      | Apache-2.0              | https://kotlinlang.org                                  |
| Compose Multiplatform (material, foundation, runtime) | Apache-2.0              | https://www.jetbrains.com/lp/compose-multiplatform/     |
| kotlinx.serialization JSON                            | Apache-2.0              | https://github.com/Kotlin/kotlinx.serialization         |
| kotlinx.collections.immutable                         | Apache-2.0              | https://github.com/Kotlin/kotlinx.collections.immutable |
| kotlinx-io ByteString                                 | Apache-2.0              | https://github.com/Kotlin/kotlinx-io                    |
| kotlin-logging                                        | Apache-2.0              | https://github.com/oshai/kotlin-logging                 |
| Logback Classic                                       | EPL-2.0 / LGPL-2.1-only | https://logback.qos.ch                                  |
| Apache Commons Lang                                   | Apache-2.0              | https://commons.apache.org/proper/commons-lang/         |
| emvnfccard                                            | Apache-2.0              | https://github.com/devnied/EMV-NFC-Paycard-Enrollment   |

## Build and test dependencies

| Dependency                          | License    | Project                                             |
|-------------------------------------|------------|-----------------------------------------------------|
| AboutLibraries Gradle plugin        | Apache-2.0 | https://github.com/mikepenz/AboutLibraries          |
| Gradle / Gradle wrapper             | Apache-2.0 | https://gradle.org                                  |
| Kotlin Gradle plugins               | Apache-2.0 | https://kotlinlang.org                              |
| Compose Multiplatform Gradle plugin | Apache-2.0 | https://www.jetbrains.com/lp/compose-multiplatform/ |
| Spotless                            | Apache-2.0 | https://github.com/diffplug/spotless                |
| JUnit Jupiter                       | EPL-2.0    | https://junit.org/junit5/                           |
| Kotest assertions                   | Apache-2.0 | https://kotest.io                                   |
| MockK                               | Apache-2.0 | https://mockk.io                                    |
| Konsist                             | Apache-2.0 | https://github.com/LemonAppDev/konsist              |

License texts:

- Apache License 2.0 — https://www.apache.org/licenses/LICENSE-2.0
- Eclipse Public License 2.0 — https://www.eclipse.org/legal/epl-2.0/
- GNU Lesser General Public License 2.1 — https://www.gnu.org/licenses/old-licenses/lgpl-2.1.html

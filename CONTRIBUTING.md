# Contributing to Kard Workbench

Thanks for your interest in contributing! Kard Workbench is a Kotlin/JVM
desktop app built with Compose Multiplatform, and we welcome bug reports,
fixes, tests and features.

## Ways to contribute

- **Bug reports** — open an issue with steps to reproduce, expected vs actual
  behaviour, your OS/JDK, and (for reader-related bugs) your PC/SC reader and
  card type. Never paste real card secrets/keys. For security vulnerabilities,
  use GitHub's private vulnerability reporting instead of a public issue.
- **Fixes and features** — open a pull request (see below).
- **Docs** — improvements to `README.md` or this guide are welcome too.

## Development setup

1. Install **JDK 25** (CI uses Corretto 25).
2. Clone the repo and use the included Gradle wrapper. No extra local jars
   are required; dependencies come from Maven Central and Google.

```sh
git clone git@github.com:StuartyBoarder/kard-workbench.git
cd kard-workbench
./gradlew build
```

Run the app with `./gradlew :app:run`. See
[README → Building and running](README.md#building-and-running) for details.
The app uses a simulated reader by default, so you don't need hardware to
develop.

## Project layout

The app lives in `app/` under `io.github.stuartyboarder.kardworkbench.ui`,
including stored-APDU loading. It follows MVI: the view sends `KardReaderIntent`s
to `KardReaderViewModel`, which drives the card operations and exposes a single
immutable `KardReaderUiState` for rendering. Smart-card behaviour itself is
kept out of the UI. Keep changes focused and match surrounding style.

## Versioning

The version is defined once in `gradle.properties` as `version`. Gradle generates
a classpath resource from it for the UI, so do not hardcode a version in source.
Release tags use the form `vX.Y.Z`.

## Tests

**Write a failing test first**, then make it pass. Run the whole suite before
submitting:

```sh
./gradlew test            # full test suite
./gradlew spotlessCheck   # formatting/lint
```

or everything at once with `./gradlew build`.

Conventions:

- **JUnit 5** (`@Test`), Kotlin backtick test names describing behaviour as a
  sentence, e.g. `` `rejects a readRecords step with both fid and sfi` `` —
  no `test`/`should` prefixes; **given / when / then** (or **expect**)
  structure.
- **Kotest assertions** (`io.kotest.matchers.*`, e.g. `shouldBe`, `shouldThrow`,
  `shouldContainExactly`) — not JUnit's `Assertions`.
- **MockK** for mocks. One behaviour per test.

## Code style

Formatting is **Spotless + ktlint**, enforced in CI. Run:

```sh
./gradlew spotlessApply   # auto-format
./gradlew spotlessCheck   # verify
```

Match surrounding style. Do not add Javadoc to private/internal members.

## Commit and pull request guidelines

- Branch from up-to-date `main`; keep the diff focused.
- **Conventional Commits**, as in the existing history:
  `feat(ui): …`, `fix(ui): …`, `refactor: …`, `test: …`, `docs: …`.
- Reference related issues; explain *why*, not just *what*.
- A PR should include tests for behaviour changes, keep `spotlessCheck` and
  `test` green, and update `README.md` when user-facing behaviour changes.

## CI

`.github/workflows/build.yml` runs on every push/PR: `spotlessCheck`,
`./gradlew build -x test`, `test` + coverage report, publishes test results
and a JaCoCo coverage report (min 40% overall / 60% changed files on PRs).

## Questions

Open an issue or start a discussion. Be kind; assume good faith.

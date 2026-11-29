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

## Versioning and releases

The version is defined once in `gradle.properties` as `version`. Gradle generates
a classpath resource from it for the UI and sets the packaged version, so do not
hardcode a version in source. Release tags use the form `vX.Y.Z` and must match
that value exactly.

[release-please](https://github.com/googleapis/release-please) manages version
bumps and tags. It reads Conventional Commit messages on `main`; `fix:` produces
a patch release, `feat:` a minor release, and `feat!:`/`BREAKING CHANGE:` a major
release. The first release is pinned to `1.0.0` by `initial-version` in
`release-please-config.json`; later releases are derived from commits.

### Cutting a release

1. Merge the work you want to release into `main`, with tests and formatting
   green. Use Conventional Commit messages, or squash merge PRs to one.
2. The `Release` workflow runs release-please, which opens or updates a release
   PR titled `chore(main): release X.Y.Z`. That PR bumps `version` in
   `gradle.properties`, updates `CHANGELOG.md`, and records the version in
   `.release-please-manifest.json`.
3. Review the proposed version and changelog, then merge the release PR.
4. release-please creates the matching `vX.Y.Z` tag and GitHub Release. The same
   workflow verifies the tag against `gradle.properties`, runs the full checks,
   smoke-checks the distributable's bundled data files, builds Windows and macOS
   packages, and attaches the artifacts plus `SHA256SUMS` to that release.
5. Download each artifact and confirm it launches. The automated smoke check
   verifies packaged resources; GUI verification is still manual.

Do not create release tags manually; let release-please do it so the tag,
`gradle.properties`, package metadata and UI version stay in sync.

If asset upload fails after the GitHub Release has already been created, run the
`Release` workflow manually with the existing `vX.Y.Z` tag. That rebuilds and
attaches the packages without creating another release.

### Signing and notarization

The first release packages are unsigned. Windows users may see SmartScreen, and
macOS users must open the DMG via right-click → Open or clear the quarantine
attribute. Publishing signed or notarized builds later needs a code-signing
certificate for Windows and Apple Developer ID credentials for macOS; configure
those in Compose's native distribution settings and add the corresponding secrets
before enabling signing. Notarization is macOS-only.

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
`.github/workflows/release.yml` runs release-please on `main`; when a release PR
is merged, it builds and publishes the packages as described above.

## Questions

Open an issue or start a discussion. Be kind; assume good faith.

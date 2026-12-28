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
2. Install the **Android SDK** (API 36 and build-tools 36.0.0) for the `:android`
   NFC module; set `ANDROID_HOME` or add `sdk.dir` to `local.properties`.
3. Clone the repo and use the included Gradle wrapper. No extra local jars
   are required; dependencies come from Maven Central and Google.

```sh
git clone git@github.com:StuartyBoarder/kard-workbench.git
cd kard-workbench
./gradlew build
```

Run the app with `./gradlew :app:run`. See
[README → Building and running](README.md#building-and-running) for details.
Turn on the **Simulator** switch to develop without hardware.

## Project layout

The app lives in `desktop` under `io.github.stuartyboarder.kardworkbench.ui`,
including stored-APDU loading. It follows MVI: the view sends `KardReaderIntent`s
to `KardReaderViewModel`, which drives the card operations and exposes a single
immutable `KardReaderUiState` for rendering. Smart-card behaviour itself is
kept out of the UI. Keep changes focused and match surrounding style.

`core/core` owns the reader SPI and the simulated reader
(`simulatedReaderManager()`). Platform readers are passed to the operation
factories through their `readerManager` parameter: `core/pcsc` supplies
`smartCardIOReaderManager()` for desktop and `core/android` supplies
`androidReaderManager()` for NFC. The app switches between the platform reader
and the simulator.

## User-facing messages

Failures and warnings are shown as dismissible notifications in the bottom-right
notification centre. Add a `MessageId` for each operation or condition, then map
the result in `UserMessages` (`desktop`) rather than deciding
wording in a view model or composable. Every message has a `MessageId`, a
`MessageSeverity` and human-readable text.

- Use **ERROR** when the requested operation did not complete, for example an
  unexpected or unrecognised card status, a failed EMV read, or an invalid
  script. Use **WARNING** for a benign or partial outcome, for example no card
  present, no ITSO application, a truncated bulk read, or malformed stored-APDU
  data.
- Keep raw exception text and technical detail out of `UserMessage`. Log it
  through `CardLog`/`LogSink` instead, and make the message say what the user can
  do next.
- Messages stay until the user dismisses them through
  `KardReaderIntent.DismissMessage(message)`. Every result adds a new message,
  even when it repeats an earlier `MessageId`; dismissing removes the exact
  message that was clicked. `KardReaderIntent.DismissAllMessages` clears the
  whole queue.
- The status bar shows a count badge for each severity in the queue. Clicking a
  badge filters the notification centre to that severity; without a selection
  only the latest message is shown, and it hides itself after two seconds. A new
  notification collapses any expanded severity view.
- Do not add an ad-hoc modal dialog for a card, script or reader failure. Use the
  notification centre so the user can keep working; reserve blocking dialogs for
  failures that stop the whole app.
- Test the mapping (including severity), dismissal/replacement and the rendered
  notification before wiring a new failure into a view model.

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
   publishes the core libraries to Maven Central, and then starts two others:
   - `Release Android` attaches the APK, and uploads the
     AAB and R8 deobfuscation mapping to the `internal` track in Google Play.
   - `Release desktop` attaches the Windows and macOS packages. One platform does
     not wait for the other.
5. Download each artifact and confirm it launches. The automated smoke check
   verifies packaged resources; GUI verification is still manual. Review and
   roll out the draft in Google Play Console when ready.

The Maven Central coordinates, required secrets and local publication check are
documented in [docs/publishing.md](docs/publishing.md).

Do not create release tags manually; let release-please do it so the tag,
`gradle.properties`, package metadata and UI version stay in sync.

If packaging or asset upload fails after the GitHub Release has been created, run
`Release Android` or `Release desktop` manually with the existing `vX.Y.Z` tag.
That rebuilds and attaches those packages without creating another release.

### Signing and notarization

The desktop release packages are unsigned. Windows users may see SmartScreen, and
macOS users must allow the app under System Settings > Privacy & Security
(see [install notes](docs/installing.md#macos)). The Android release APK is signed when the
`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` and
`ANDROID_KEY_PASSWORD` secrets are configured (the release workflow decodes the
keystore and passes the `ANDROID_KEYSTORE_*` env vars). Without them the build
produces an unsigned APK. Publishing signed or notarized desktop builds later
needs a code-signing certificate for Windows and Apple Developer ID credentials
for macOS; configure those in Compose's native distribution settings and add the
corresponding secrets before enabling signing. Notarization is macOS-only.

### Crash reporting

The Android app uses Firebase Crashlytics and Google Analytics. Register
`io.github.stuartyboarder.kardworkbench.app.android` in a Firebase project with Google
Analytics enabled and put its `google-services.json` in `app/android/`. The
file is ignored by Git. Release CI reads it from the `GOOGLE_SERVICES_JSON_BASE64`
secret. Builds without the file have no crash reporting.

### Google Play upload

The `GOOGLE_PLAY_SERVICE_ACCOUNT_JSON` secret (service account JSON key with
access to the Play Developer API and release-manager permission in Play Console)
enables the `upload_google_play` job to create a **draft** release on the
`internal` track with the signed AAB and the R8 `mapping.txt` deobfuscation
file. Both files are kept as workflow artifacts only and are not attached to
the public GitHub Release. If the secret is missing, the release workflow fails
this job rather than silently skipping the Play upload.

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
is merged, it publishes the libraries and starts `release-android.yml` and
`release-desktop.yml` as described above.

## Questions

Open an issue or start a discussion. Be kind; assume good faith.

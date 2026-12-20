# Building from source

## Prerequisites

- **JDK 25** (CI builds on Corretto 25).
- **Android SDK** with API 37 and build-tools 37.0.0, needed to build the
  Android modules. Point `ANDROID_HOME` at it or put `sdk.dir=...` in
  `local.properties` (gitignored).
- The Gradle wrapper is included; no separate Gradle install and **no extra
  local jars** are required. A PC/SC smart-card reader is optional.

## Build and run

```sh
git clone git@github.com:StuartyBoarder/kard-workbench.git
cd kard-workbench
./gradlew build
./gradlew :app:desktop:run
```

Run from the repository root. The app loads a bundled `data/apdu.json` (stored
APDUs) from its application resources, and an optional override at
`~/.kardworkbench/apdu.json` takes precedence when present. See
[Stored APDUs](stored-apdus.md).

Launching `MainKt` directly from an IDE does not set Compose's resources-dir
property, so prefer `./gradlew :app:desktop:run`; otherwise pass
`-Dcompose.application.resources.dir=<repo>/app/desktop/appResources/common`.

## Project layout

| Module | Purpose |
| --- | --- |
| `:core:core` | platform-neutral card logic and the reader SPI |
| `:core:pcsc` | desktop PC/SC reader |
| `:core:android` | Android NFC reader adapter |
| `:app:common` | shared UI |
| `:app:desktop` | desktop app |
| `:app:android` | Android app |

## Tests and checks

```sh
./gradlew test            # full test suite
./gradlew spotlessCheck   # ktlint formatting check (Spotless)
./gradlew spotlessApply   # auto-format sources
```

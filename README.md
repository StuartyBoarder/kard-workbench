# Kard Workbench

[![Build](https://img.shields.io/github/actions/workflow/status/StuartyBoarder/kard-workbench/build.yml?branch=main&logo=github)](https://github.com/StuartyBoarder/kard-workbench/actions/workflows/build.yml)
[![Release](https://img.shields.io/github/v/release/StuartyBoarder/kard-workbench?logo=github)](https://github.com/StuartyBoarder/kard-workbench/releases/latest)
[![License: MIT](https://img.shields.io/github/license/StuartyBoarder/kard-workbench)](LICENSE)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![JDK 25](https://img.shields.io/badge/JDK-25-orange?logo=openjdk&logoColor=white)](#prerequisites)
[![Platforms](https://img.shields.io/badge/platform-Windows%20%7C%20macOS-blue)](https://github.com/StuartyBoarder/kard-workbench/releases/latest)

Kard Workbench is a desktop app for working with smart cards. It is designed to work with any PC/SC compliant smart-card reader.

Point it at a card reader, inspect what's on the card, build and send raw
APDUs, run saved APDU scripts, read EMV payment cards and ITSO transit
cards, and watch every exchange in a live log.

## What it does

- **Reader picker** — list available readers, pick one, **CONNECT READER**,
  see reader-ready status.
- **APDU command builder** — assemble ISO 7816 commands (CLA, INS, P1, P2,
  hex `DATA`, `LE`), preview the entered fields, and send them with
  **SEND APDU**. Responses and status words appear in the live log.
- **Stored APDUs** — one-tap fill-ins loaded from a bundled `data/apdu.json`
  (`desktop` in this repo); see [Stored APDUs](#stored-apdus).
- **Quick commands** — one-tap `SELECT FILE`, `READ BINARY`, `READ RECORD`,
  and a file reader for whole binary or record files.
- **APDU scripts** — load a JSON script and **RUN** it end to end or **STEP**
  through it one command at a time; see [APDU scripts](#apdu-scripts).
- **EMV** — read an EMV payment card in one action; a masked PAN (first six and
  last four digits), card type, expiry and applications appear in the Card Details
  panel, and the masked PAN, type and read time are written to the log. Full PANs
  are never shown or logged. EMV reads use a fixed UK transit terminal profile
  (country `GB`, currency `GBP`).
- **ITSO** — read ITSO transit card shell environment and directory data
  (CMD2/CMD7); the ISRN, FVC (as the supported media name), shell expiry and IPE
  directory entries, with short ITSO type names, appear in the Card Details panel.
- **Live log** — every APDU, response, ATR, EMV line and comment in a
  searchable third-column log; per-category log toggles.
- **Notifications** — errors and warnings appear in a dismissible stack at the
  bottom right, with technical detail kept in the live log.

## Reader support

Use the **SIM** / **REAL** buttons in the Reader panel header to switch
between a simulated reader (canned card responses, no hardware required) and
a real PC/SC reader. The app starts in simulated mode. The log, loaded script
and entered values are kept when switching; only the available reader list is
reloaded, and later card operations use the selected backend. The simulated
ITSO card includes three IPE directory entries, so the Card Details rows can be
explored without hardware. Connect to a card with **CONNECT READER** before
sending APDUs or running scripts against real hardware.

## Building and running

### Prerequisites

- **JDK 25** (CI builds on Corretto 25).
- **Android SDK** with API 36 and build-tools 36.0.0, needed to build the
  `:android` NFC library. Point `ANDROID_HOME` at it or put `sdk.dir=...` in
  `local.properties` (gitignored).
- The Gradle wrapper is included; no separate Gradle install and **no extra
  local jars** are required. A PC/SC smart-card reader is optional.

### Build

Clone the repo and build the app:

```sh
git clone git@github.com:StuartyBoarder/kard-workbench.git
cd kard-workbench
./gradlew build
```

`:core` holds the platform-neutral card logic and reader SPI, `:pcsc` provides
the desktop PC/SC reader, `:android` provides the NFC reader adapter, and
`:app` is the desktop UI.

### Run

Launch the app:

```sh
./gradlew :desktop:run
```

Run from the repository root. The app loads a bundled `data/apdu.json` (stored
APDUs) from its application resources. In the repo, both
`desktop` and the example
`desktop` are shipped this way. An optional
override at `~/.kardworkbench/apdu.json` takes precedence when present.

Launching `MainKt` directly from an IDE does not set Compose's resources-dir
property, so prefer `./gradlew :app:run`; otherwise pass
`-Dcompose.application.resources.dir=<repo>/app/appResources/common`.

### Tests and checks

```sh
./gradlew test            # full test suite
./gradlew spotlessCheck   # ktlint formatting check (Spotless)
./gradlew spotlessApply   # auto-format sources
```

## APDU scripts

A script is a JSON array of steps. In the Script panel, **LOAD** opens a file
chooser, **RUN** executes every step in order, and **STEP** executes the
current step then advances to the next (wrapping back to the first after the
last). **RUN** and **STEP** stay disabled until a script has loaded. A
ready-made example lives at `desktop`.

Every step accepts an optional `"label"` string. It appears in the Script
panel's **CURRENT** row and is written to the log as a comment when the step
runs.

| `"type"`        | Fields                                                                                                             | Effect                     |
|-----------------|--------------------------------------------------------------------------------------------------------------------|----------------------------|
| `"apdu"`        | `cla`, `ins`, `p1`, `p2` (one-byte hex strings), optional `data` (hex string), optional `le` (one-byte hex string) | send one APDU              |
| `"reset"`       | —                                                                                                                  | reset the card/reader      |
| `"readRecords"` | exactly one of `fid` (hex string) or `sfi` (integer)                                                               | read all records of a file |
| `"readBinary"`  | `fid` (hex string)                                                                                                 | read a whole binary file   |

All byte values are hex strings without `0x` (for example `"3F00"`); optional
fields may be omitted when they have no value, and whitespace inside `data` is
ignored.

```json
[
  { "type": "apdu", "label": "SELECT MF", "cla": "00", "ins": "A4", "p1": "00", "p2": "00", "data": "3F00", "le": "00" },
  { "type": "reset", "label": "Reset card" },
  { "type": "readRecords", "label": "Records by FID", "fid": "E000" },
  { "type": "readRecords", "label": "Records by SFI", "sfi": 1 },
  { "type": "readBinary", "label": "Read EF", "fid": "3F00" }
]
```

The simulated reader answers only a fixed set of test commands, so a
syntactically valid script may still return no data with it.

## Stored APDUs

Stored APDUs are a JSON array loaded once at startup from a bundled
`data/apdu.json` application resource (`desktop`
in this repo). Packaged apps use that bundled copy automatically. If
`~/.kardworkbench/apdu.json` exists, it is used instead, which lets installed
apps be customised without editing the installation directory. Pick one from
the **STORED** dropdown to fill the APDU builder. If the selected file is
missing or empty, the list is simply empty. If it contains invalid JSON, the
list is empty and a warning appears in the notification centre; the parse error
is written to the live log.

| Field                    | Type                 | Notes                                                                             |
|--------------------------|----------------------|-----------------------------------------------------------------------------------|
| `name`                   | string               | label shown in the dropdown; required                                             |
| `cla`, `ins`, `p1`, `p2` | one-byte hex strings | required                                                                          |
| `data`                   | hex string           | optional command data                                                             |
| `le`                     | one-byte hex string  | optional expected response length                                                 |
| `lc`                     | hex string           | accepted for compatibility but not applied; command length is derived from `data` |

As with scripts, byte values are hex strings without `0x`, and whitespace
inside `data` is ignored. Edit the repository file during development, or place
an override at `~/.kardworkbench/apdu.json`, then restart the app to pick up
changes.

```json
[
  { "name": "GET CHALLENGE", "cla": "00", "ins": "84", "p1": "00", "p2": "00", "le": "08" }
]
```

## Releases

Releases are created by merging the release PR prepared by release-please. It
bumps `version` in `gradle.properties`, then creates the matching `vX.Y.Z` tag
and GitHub Release. The first release is pinned to `1.0.0`; later releases follow
Conventional Commits. Each release includes:

- Windows: an unsigned `.exe` installer
- macOS: an unsigned Apple Silicon `.dmg`

These first packages are unsigned and macOS is not notarized. Windows may show
a SmartScreen warning. On macOS, right-click the DMG and choose **Open**, or
remove its quarantine attribute (replace `<version>` with the release version,
for example `1.4.0`):

```sh
xattr -d com.apple.quarantine ~/Downloads/KardWorkbench-<version>.dmg
```

The copied app can also be quarantined after you move it to `/Applications`.
If macOS still blocks it, remove the app's quarantine attribute:

```sh
xattr -d com.apple.quarantine /Applications/KardWorkbench.desktop
open /Applications/KardWorkbench.desktop
```

Only bypass Gatekeeper for trusted release artifacts; verify `SHA256SUMS` from
the release first. See
[CONTRIBUTING.md](CONTRIBUTING.md#versioning-and-releases) for the release
checklist and signing notes.

## Contributing

Contributions are welcome — see [CONTRIBUTING.md](CONTRIBUTING.md).

## Security

To report a security vulnerability, use GitHub's private vulnerability
reporting from the **Security** tab rather than opening a public issue.
See [SECURITY.md](SECURITY.md).

## License

Kard Workbench is licensed under the [MIT License](LICENSE). Third-party
dependencies are listed in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

Station lookup data (`stations.json`) contains public sector information from the Office of Rail and Road licensed under the [Open Government Licence v3.0](https://www.nationalarchives.gov.uk/doc/open-government-licence/version/3/).

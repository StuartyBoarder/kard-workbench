# Kard Workbench

[![Build](https://img.shields.io/github/actions/workflow/status/StuartyBoarder/kard-workbench/build.yml?branch=main&logo=github)](https://github.com/StuartyBoarder/kard-workbench/actions/workflows/build.yml)
[![Release](https://img.shields.io/github/v/release/StuartyBoarder/kard-workbench?logo=github)](https://github.com/StuartyBoarder/kard-workbench/releases/latest)
[![Maven Central](https://img.shields.io/maven-central/v/io.github.stuartyboarder.kardworkbench/kard-workbench-core.svg)](https://central.sonatype.com/artifact/io.github.stuartyboarder.kardworkbench/kard-workbench-core)
[![License: MIT](https://img.shields.io/github/license/StuartyBoarder/kard-workbench)](LICENSE)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![JDK 25](https://img.shields.io/badge/JDK-25-orange?logo=openjdk&logoColor=white)](docs/building.md#prerequisites)
[![Platforms](https://img.shields.io/badge/platform-Windows%20%7C%20macOS%20%7C%20Android-blue)](https://github.com/StuartyBoarder/kard-workbench/releases/latest)
[![ITSO](https://img.shields.io/badge/ITSO-CMD2%20%7C%20CMD7%20%7C%20CMD12-00805e)](https://www.itso.org.uk)
[![EMV](https://img.shields.io/badge/EMV-Payment%20Cards-d4380d)](https://www.emvco.com)

**A desktop workbench for poking at smart cards.** Plug in any PC/SC reader,
see what's on the card, send raw APDUs, run scripts, and read EMV and ITSO
cards, with every exchange laid out in a live log.

![Kard Workbench showing the reader, APDU builder, quick commands, card details and live log](docs/screenshot.png)

## Why Kard Workbench?

- **No hardware? No problem.** A built-in simulated reader lets you explore the
  whole UI, including a simulated ITSO card, before you plug anything in.
- **See everything.** Every APDU, response, ATR and status word lands in a
  searchable live log, with per-category toggles to cut the noise.
- **Built for UK transit cards.** Read ITSO shell and directory data (ISRN, FVC,
  expiry and IPE entries) and EMV cards in a single click.
- **Safe by default.** Full card numbers are never shown or logged. EMV reads
  display a masked PAN (first six and last four digits).
- **Scriptable.** Chain commands in plain JSON, then run them end to end or step
  through one at a time.
- **Works with any PC/SC reader.**

## Download

Grab the latest build from the
[Releases page](https://github.com/StuartyBoarder/kard-workbench/releases/latest):

| Platform | File |
| --- | --- |
| Windows | `.exe` installer |
| macOS (Apple Silicon) | `.dmg` |
| Android | `.apk` |

The desktop packages are unsigned for now, so Windows may show a SmartScreen
warning and macOS needs an extra step to open the app. The Android APK is signed
when release signing secrets are configured and may require allowing installs
from your browser or file manager. See the
[install notes](docs/installing.md).

## Use the library

The card-reading logic behind the app is published on Maven Central. To build
your own ISO 7816, EMV or ITSO card application:

```kotlin
dependencies {
    implementation("io.github.stuartyboarder.kardworkbench:kard-workbench-core:1.7.0")
    // Add kard-workbench-pcsc or kard-workbench-android for a platform reader.
}
```

Replace `1.7.0` with the latest release, and see
[Library usage](docs/library.md) for reader setup and examples.

## Quick start

1. Launch the app. To try it without hardware, turn on **Simulator**.
2. Press **CONNECT READER**.
3. Press **Read Card**, which detects ITSO (CMD2, CMD7 or CMD12) and EMV cards, and the
   results appear in the **Card Details** panel. Click the shell, an
   IPE, the card or an application there to see the details of just that item.
4. Want real hardware? Turn **Simulator** off, pick your reader and connect.

The **Simulator** switch keeps your log, loaded script and entered values, so you
can prototype on the simulator and move to a card without starting over. The
simulator offers a reader for each card type (ITSO CMD2, ITSO CMD7, ITSO CMD12,
EMV and ISO 7816), and each answers only a fixed set of test commands. The ITSO cards
each hold one IPE of each supported type (TYP 2, 14, 16, 22 and 23).

## Features

- **Reader picker** and a **Simulator** switch
- **APDU builder**: assemble ISO 7816 commands (CLA, INS, P1, P2, `DATA`, `LE`) with a live preview
- **Stored APDUs**: one-tap fill-ins from a JSON file ([format](docs/stored-apdus.md))
- **Quick commands**: `SELECT FILE`, `READ BINARY`, `READ RECORD` and whole-file reads
- **APDU scripts**: **RUN** or **STEP** through a JSON script ([format](docs/scripts.md))
- **EMV**: masked PAN, card type, expiry and applications. Reads use a fixed UK transit terminal profile (`GB`, `GBP`)
- **ITSO**: ISRN, FVC, shell expiry and IPE directory entries via CMD2, CMD7 and CMD12
- **Live log**: searchable, with per-category toggles
- **Notifications** for errors and warnings, with technical detail kept in the log
- **Light and dark themes**

## Building from source

```sh
git clone git@github.com:StuartyBoarder/kard-workbench.git
cd kard-workbench
./gradlew :app:desktop:run
```

You need JDK 25 and the Android SDK. See [docs/building.md](docs/building.md)
for prerequisites, the module layout, tests and formatting checks.

## Contributing

Contributions are welcome, see [CONTRIBUTING.md](CONTRIBUTING.md). Releases are
prepared by release-please; the process is in
[CONTRIBUTING.md](CONTRIBUTING.md#versioning-and-releases).

## Security

To report a security vulnerability, use GitHub's private vulnerability
reporting from the **Security** tab rather than opening a public issue.
See [SECURITY.md](SECURITY.md).

## License

Kard Workbench is licensed under the [MIT License](LICENSE). Third-party
dependencies are listed in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

Station lookup data (`stations.json`) contains public sector information from the Office of Rail and Road licensed under the [Open Government Licence v3.0](https://www.nationalarchives.gov.uk/doc/open-government-licence/version/3/).

Bus stop lookup data (`naptan.tsv`) contains public sector information from the Department for Transport licensed under the [Open Government Licence v3.0](https://www.nationalarchives.gov.uk/doc/open-government-licence/version/3/).

# Installing

Download the latest installer from the
[Releases page](https://github.com/StuartyBoarder/kard-workbench/releases/latest).
Each release includes:

- Windows: an unsigned `.exe` installer
- macOS: an unsigned Apple Silicon `.dmg`

These first packages are unsigned and macOS is not notarized. Only bypass the
warnings below for trusted release artifacts, and verify `SHA256SUMS` from the
release first.

## Windows

Windows may show a SmartScreen warning. Choose **More info**, then **Run anyway**.

## macOS

Right-click the DMG and choose **Open**, or remove its quarantine attribute
(replace `<version>` with the release version, for example `1.4.0`):

```sh
xattr -d com.apple.quarantine ~/Downloads/KardWorkbench-<version>.dmg
```

The copied app can also be quarantined after you move it to `/Applications`.
If macOS still blocks it, remove the app's quarantine attribute:

```sh
xattr -d com.apple.quarantine /Applications/KardWorkbench.desktop
open /Applications/KardWorkbench.desktop
```

For the release checklist and signing notes, see
[CONTRIBUTING.md](../CONTRIBUTING.md#versioning-and-releases).

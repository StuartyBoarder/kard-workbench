# Installing

Download the latest installer from the
[Releases page](https://github.com/StuartyBoarder/kard-workbench/releases/latest).
Each release includes:

- Windows: an unsigned `.exe` installer
- macOS: an unsigned Apple Silicon `.dmg`
- Android: an `.apk` (signed when release signing secrets are configured)

The Windows and macOS packages are unsigned, and macOS is not notarized. The
Android APK is signed with the project's release key when the release signing
secrets are configured, so official releases can be upgraded across versions.
Only bypass the warnings below for trusted release artifacts, and check
that the download matches the SHA256 digest shown beside it on the release page
first.

## Windows

Windows may show a SmartScreen warning. Choose **More info**, then **Run anyway**.

## macOS

1. Open the DMG and drag **KardWorkbench** to **Applications**.
2. Open the app. macOS blocks it because it is not notarized; close the warning.
3. Go to **System Settings > Privacy & Security**, scroll to **Security** and
   click **Open Anyway**. The button is available for about an hour after step 2.
4. Confirm and enter your password. From then on the app opens normally.

If **Open Anyway** does not appear, remove the quarantine attribute in Terminal:

```sh
xattr -dr com.apple.quarantine /Applications/KardWorkbench.app
```

## Android

Download the `.apk` and open it on your device. Android may ask you to allow
installs from your browser or file manager, and may show a Play Protect warning
because the app is sideloaded rather than installed from the Play Store. If you
installed an earlier unsigned/test build signed with a different key, uninstall it
before installing a signed release.

For the release checklist and signing notes, see
[CONTRIBUTING.md](../CONTRIBUTING.md#versioning-and-releases).

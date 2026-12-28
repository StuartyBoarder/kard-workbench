# Kard Workbench privacy policy

Last updated Dec 28, 2026

## Summary

Card data is processed on your own device. It is only sent elsewhere if it is part of a crash report that you have chosen to share. The Android app can send crash reports and usage data, and only if you turn that on. The app has no accounts or adverts.

This policy covers the Kard Workbench app for Android, Windows and macOS. It is developed by Stuart (GitHub: [StuartyBoarder](https://github.com/StuartyBoarder)), based in Scotland, referred to here as “we”.

## Information the app handles

The app reads a card only when you connect a reader or present a card. What it can read depends on the card:

- **Payment (EMV) cards:** card number, card type, expiry date and the applications on the card.
- **Transit (ITSO) cards:** card serial number, expiry, tickets and products, balances and travel transaction records. Some cards also hold a name, date of birth, gender or concession type.
- **Any card:** technical identifiers and the raw commands and responses exchanged with it.
- **Files and input you provide:** commands you type, and script or stored command files you load.

The app uses this only to show it to you and to run the commands you ask for.

### Card numbers

The app masks payment card numbers, showing only the first six and last four digits. The desktop app has a log setting that turns this masking off in the log. Log masking works by pattern matching, so it may not catch every card number in raw data. Treat logs, screenshots and copied text as sensitive before sharing them.

Only read cards that you own or have permission to read.

## Crash reports and usage data (Android)

Both are off unless you turn them on. The app asks when you first open it, and you can change your answer at any time with **Share crash reports and usage data** in Settings. When it is on, the app uses Google's [Firebase Crashlytics](https://firebase.google.com/support/privacy) to send us reports of crashes. A report contains the type of error and its error message, where in the code it happened, details of your device and Android version, the app version, the time, and a random installation identifier. Error messages can sometimes quote data read from a card or typed into the app, which would then be part of the report.

It also uses [Google Analytics for Firebase](https://firebase.google.com/support/privacy) to record usage events, such as the app being opened, a screen being shown and time spent in the app, with device details, approximate location and a random app identifier. These show what happened before a crash. The app does not add card data to usage events and does not collect the advertising ID.

We use this information only to find and fix faults. The legal basis is your consent, which you can withdraw at any time by turning the setting off. Google processes the reports on our behalf, may do so outside the UK, and keeps crash reports for 90 days. Usage data linked to the app identifier is kept for up to 2 months; totals that do not identify you may be kept longer.

## Permissions, storage and sharing

- **NFC (Android):** used to communicate with cards you hold near your device. The app also uses internet and network state access for crash reports and usage data.
- **Storage:** the app does not save card data to files. Card details and the on-screen log are held in memory and are lost when the app closes. Technical diagnostic messages may be written to your device’s system log or console.
- **Backups:** Android backup is switched off for the app.
- **Sharing:** we do not sell your data, and apart from what you turn on, we do not receive it. If you copy or screenshot information, where it goes is up to you.
- **External links:** links in the app open in your browser, and those sites have their own privacy policies.

The store or site you download from, such as Google Play or GitHub, handles data under its own privacy policy.

### Retention and deletion

Apart from the crash reports and usage data described above, we hold no data about you. Closing the app clears card data held in memory. Uninstalling removes the app, but files you created yourself may remain on your device.

## Your rights

UK data protection law gives you rights over personal data an organisation holds about you, including access, correction and deletion. Through the app, we hold only the crash reports and usage data described above. If you contact us, we use what you send only to reply.

You can complain to the [Information Commissioner’s Office](https://ico.org.uk/make-a-complaint/).

## Children

Kard Workbench is a technical tool and is not directed at children.

## Changes to this policy

If the app’s handling of data changes, we will update this page and the date at the top.

## Contact

Send privacy questions through [GitHub issues](https://github.com/StuartyBoarder/kard-workbench/issues). Issues are public, so do not include card data or personal details.

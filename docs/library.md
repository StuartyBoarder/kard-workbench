# Using the core library

The smart-card logic behind Kard Workbench is published on Maven Central, so
you can build your own ISO 7816, EMV or ITSO card application without depending
on the desktop or Android UI.

| Artifact | Purpose |
| --- | --- |
| `kard-workbench-core` | Platform-neutral card operations and the reader SPI |
| `kard-workbench-pcsc` | PC/SC reader for JVM desktop applications |
| `kard-workbench-android` | NFC reader for Android applications |

## Add the dependency

```kotlin
dependencies {
    val kardWorkbench = "1.7.0" // or a later release

    implementation("io.github.stuartyboarder.kardworkbench:kard-workbench-core:$kardWorkbench")
    implementation("io.github.stuartyboarder.kardworkbench:kard-workbench-pcsc:$kardWorkbench")
    // On Android, use kard-workbench-android instead of kard-workbench-pcsc.
}
```

The core library targets the JVM and needs JDK 25. All card data types are
Kotlin classes, so no Java serialization setup is needed.

## Readers and logging

Operations take a `CardLog` and a `ReaderManager`. Pass a platform reader for a
real card, or `simulatedReaderManager()` to try the API without hardware. The
simulator has one reader per card type; `connect` to one to choose the card
(the ITSO CMD2 card is the default):

```kotlin
import io.github.stuartyboarder.kardworkbench.api.CardLog
import io.github.stuartyboarder.kardworkbench.api.LogSink
import io.github.stuartyboarder.kardworkbench.api.ReaderOperations
import io.github.stuartyboarder.kardworkbench.api.types.CardConnectionResult
import io.github.stuartyboarder.kardworkbench.api.types.ReaderWithCardResult
import io.github.stuartyboarder.kardworkbench.pcsc.api.smartCardIOReaderManager

val log = CardLog()
log.setSink(LogSink { println(it) })

val reader = smartCardIOReaderManager()

val readers = ReaderOperations(log = log, readerManager = reader)
val readerName =
    when (val result = readers.readerWithCard) {
        is ReaderWithCardResult.Found -> result.reader
        ReaderWithCardResult.NotFound -> error("Insert a card")
        ReaderWithCardResult.Unavailable -> error("No reader is available")
    }
when (val connection = readers.waitForCardInsert(readerName, 10_000)) {
    is CardConnectionResult.Connected -> println("ATR: ${connection.atr}")
    else -> error("Could not connect: $connection")
}
```

`ReaderManager` is the SPI you can implement yourself for another card
transport. `LogItem.PAN` is disabled by default, and EMV results expose only a
masked PAN.

## ISO 7816 commands

`Iso7816Operations` wraps common ISO 7816 commands and returns result types
instead of throwing for card failures:

```kotlin
import io.github.stuartyboarder.kardworkbench.iso7816.api.Iso7816Operations
import io.github.stuartyboarder.kardworkbench.iso7816.api.SelectResult

val iso = Iso7816Operations(log = log, readerManager = reader)
when (val selected = iso.selectFile("3F00")) {
    is SelectResult.Success -> println(iso.readBinary(offset = 0, length = 16))
    else -> println("Select failed: $selected")
}
```

Use `sendApdu`, `readBinaryFile`, `readRecord` and `readAllRecords` for other
commands. Hex values are strings, matching the APDU builder in the app.

## EMV cards

`EmvOperations.readCard()` runs the same UK transit terminal profile used by
Kard Workbench and returns a masked summary:

```kotlin
import io.github.stuartyboarder.kardworkbench.emv.api.EmvOperations
import io.github.stuartyboarder.kardworkbench.emv.api.ReadEmvCardResult

when (val result = EmvOperations(log = log, readerManager = reader).readCard()) {
    is ReadEmvCardResult.Success -> println(result.card.maskedPan)
    is ReadEmvCardResult.Failure -> println("EMV read failed: ${result.error}")
    ReadEmvCardResult.NotConnected -> println("No card connected")
}
```

## ITSO cards

`ItsoOperations` reads shell and directory data. `readShell()` tries CMD12, CMD2
and then CMD7; use `readShellCmd12()`, `readShellCmd2()` or `readShellCmd7()` to
force one:

```kotlin
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoOperations
import io.github.stuartyboarder.kardworkbench.itso.api.ReadItsoShellResult

when (val result = ItsoOperations(log = log, readerManager = reader).readShell()) {
    is ReadItsoShellResult.Success -> println("ISRN: ${result.shellEnvironment.isrn.value}")
    else -> println("ITSO read failed: $result")
}
```

See [Script format](scripts.md) and [Stored APDUs](stored-apdus.md) for the
JSON formats used by the app; the library operates on the same APDU model.

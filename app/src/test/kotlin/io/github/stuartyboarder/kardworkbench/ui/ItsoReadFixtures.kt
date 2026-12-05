package io.github.stuartyboarder.kardworkbench.ui

import io.github.stuartyboarder.kardworkbench.itso.api.DirectoryInstanceId
import io.github.stuartyboarder.kardworkbench.itso.api.Isrn
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDate
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDirectoryDataGroup
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDirectoryEntry
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoShellEnvironmentDataGroup
import io.github.stuartyboarder.kardworkbench.itso.api.ReadItsoShellResult
import kotlinx.datetime.LocalDate

internal fun successfulItsoRead(
    entries: List<ItsoDirectoryEntry> = emptyList(),
    isrn: Isrn = Isrn(iin = "633597", oid = "0001", issn = "0000001", chd = "4"),
) = ReadItsoShellResult.Success(
    shellEnvironment =
        ItsoShellEnvironmentDataGroup(
            shellLength = 6,
            shellBitMap = 1,
            shellFormatRevision = 1,
            isrn = isrn,
            fvc = "02",
            ksc = "0A",
            kvc = "03",
            expiryDate = ItsoDate.Valid(date = LocalDate(2018, 11, 21), rawBits = 0x1F3A),
            sectorSize = 16,
            sectorCount = 3,
            directoryEntryCount = 3,
            sectorChainTableSize = 4,
            seCrc = "1234",
        ),
    directory =
        ItsoDirectoryDataGroup(
            directoryLength = 0,
            directoryBitMap = 2,
            shellBlocked = false,
            directoryFormatRevision = 1,
            entries = entries,
            sectorChainTable = emptyList(),
            sequenceNumber = 42,
            instanceId = DirectoryInstanceId(5, 3, "01020304"),
            seal = "0011223344556677",
        ),
)

internal fun ipe(
    oid: Int,
    type: Int,
    subType: Int,
    expiryDate: ItsoDate,
) = ItsoDirectoryEntry.Ipe(
    oidExtensionFlag = false,
    oid = oid,
    typ = type,
    ptyp = subType,
    valueGroupPresent = true,
    iinInIpeDataset = false,
    expiryDate = expiryDate,
)

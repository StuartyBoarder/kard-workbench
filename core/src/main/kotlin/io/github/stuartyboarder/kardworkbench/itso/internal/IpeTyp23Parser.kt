package io.github.stuartyboarder.kardworkbench.itso.internal

import io.github.stuartyboarder.kardworkbench.itso.api.IpeTyp23
import io.github.stuartyboarder.kardworkbench.itso.api.ItsoDirectoryEntry
import io.github.stuartyboarder.kardworkbench.util.BitReader
import kotlinx.io.bytestring.ByteString

internal fun parseIpeTyp23(
    entryIndex: Int,
    entry: ItsoDirectoryEntry.Ipe,
    payload: ByteString,
): IpeTyp23 {
    val reader = BitReader(payload)

    val header = reader.readIpeHeader()
    val bitMap = IpeTyp23BitMap.decode(header.bitMap, header.formatRevision)
    require(header.formatRevision in 1..3) { "unsupported IPEFormatRevision ${header.formatRevision}" }

    if (header.formatRevision in 1..2) {
        reader.seek(12)
    } else {
        reader.seek(15)
    }
    val partySizeAdult = reader.readByte().toInt()
    val partySizeChild = reader.readByte().toInt()
    val partySizeConcession = reader.readByte().toInt()

    if (header.formatRevision == 1) {
        reader.seek(27)
    } else if (header.formatRevision == 2) {
        reader.seek(29)
    } else {
        reader.seek(33)
    }
    if (bitMap.optionalGroupPresent) {
        if (header.formatRevision in 1..2) {
            reader.readBytes(6)
        } else {
            reader.readBytes(8)
        }
    }

    val routeCode =
        if (bitMap.routeCodePresent) {
            reader.readBytes(5)
        } else {
            null
        }
    val origin1 =
        if (bitMap.origin1Present) {
            reader.readLoc1()
        } else {
            null
        }
    val destination1 =
        if (bitMap.destination1Present) {
            reader.readLoc1()
        } else {
            null
        }

    val iin = reader.readPaddingAndIin(header.byteLength, bitMap.iinPresent)

    return IpeTyp23(
        entryIndex = entryIndex,
        entry = entry,
        partySizeAdult = partySizeAdult,
        partySizeChild = partySizeChild,
        partySizeConcession = partySizeConcession,
        routeCode = routeCode,
        origin1 = origin1,
        destination1 = destination1,
        iin = iin
    )
}

internal data class IpeTyp23BitMap(
    val iinPresent: Boolean,
    val destination1Present: Boolean,
    val origin1Present: Boolean,
    val routeCodePresent: Boolean,
    val optionalGroupPresent: Boolean,
) {
    companion object {
        internal fun decode(
            raw: Int,
            ifr: Int,
        ) = IpeTyp23BitMap(
            iinPresent = raw and 0x01 != 0,
            destination1Present = raw and 0x02 != 0,
            origin1Present =
                if (ifr == 1) {
                    raw and 0x04 != 0
                } else {
                    raw and 0x02 != 0
                },
            routeCodePresent =
                if (ifr == 1) {
                    false
                } else {
                    raw and 0x02 != 0
                },
            optionalGroupPresent = raw and 0x08 != 0,
        )
    }
}

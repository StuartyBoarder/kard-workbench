@file:UseSerializers(ByteStringHexSerializer::class)

package io.github.stuartyboarder.kardworkbench.itso.api

import io.github.stuartyboarder.kardworkbench.itso.internal.BusStopRepository
import io.github.stuartyboarder.kardworkbench.itso.internal.StationRepository
import kotlinx.io.bytestring.ByteString
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import kotlinx.serialization.UseSerializers

/**
 * Represents an ITSO Location Type 1 (LOC1) data element as defined in ITSO TS 1000.
 *
 * @property locDefType Defines how the [data] payload is encoded and interpreted.
 * @property data The specific location identifier parsed according to [locDefType].
 */
@Serializable
data class Loc1(
    val locDefType: LocDefType,
    val data: LocData,
)

/**
 * An ITSO Location Type 2 (LOC2) data element: the fixed 7 byte form used by transient ticket
 * records (ITSO TS 1000-1:2025-03, clause 4.2.4.2).
 *
 * @property locDefType The LocDefType as stored, including values [LocDefType] does not list.
 * @property data The decoded body. Types without a typed decoding keep all six body bytes.
 */
@Serializable
data class Loc2(
    val locDefType: LocDefType,
    val data: LocData,
)

/**
 * Standard ITSO Location Type indicators used within LOC1 structures.
 */
enum class LocDefType(
    val code: Int,
) {
    BUS_FARE_STAGE_TYPE_1(202),
    SHORT_RAIL_NLC(203),
    ZONAL_BITMAP_ANYWHERE_IN_ZONE(204),
    ZONAL_BITMAP_ZONE_TO_ZONE(205),
    NAPTAN_CODE(206),
    ZONE_NUMBER(207),
    FULL_RAIL_NLC(208),
    BUS_FARE_STAGE_TYPE_2(209),
    SERVICE_NUMBERS(210),
    ATCO_CODE(211),
    MULTIPLE_NAPTAN_CODE(212),
    NULL(255),
    ;

    companion object {
        fun fromCode(code: Int): LocDefType =
            requireNotNull(entries.find { it.code == code }) {
                "Unknown location type: $code"
            }
    }
}

@Serializable
sealed interface LocData {
    @Serializable
    data class BusFareStageType1(
        val machineNumber: ByteString,
        val stageNumber: Byte,
    ) : LocData

    @Serializable
    data class ShortRailNlc(
        val nlc: String,
    ) : LocData {
        val name: String
            get() = StationRepository.getStationName(nlc) ?: "Unknown"
    }

    @Serializable
    data class NaptanCode(
        val busStopCode: String,
    ) : LocData {
        // Resolved on construction, so the lookup file is read while parsing the card, not while drawing the UI.
        @Transient
        val name: String = BusStopRepository.getStopName(busStopCode) ?: "Unknown"
    }

    /** Fallback for raw bit-packed or unparsed hex bytes */
    @Serializable
    data class RawBytes(
        val bytes: ByteString,
    ) : LocData
}

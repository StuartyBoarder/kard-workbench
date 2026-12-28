@file:UseSerializers(ByteStringHexSerializer::class)

package io.github.stuartyboarder.kardworkbench.itso.api

import io.github.stuartyboarder.kardworkbench.itso.internal.StationRepository
import kotlinx.io.bytestring.ByteString
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers

/**
 * Represents an ITSO Location Type 1 (LOC1) data element as defined in ITSO TS 1000.
 *
 * @property locationType Defines how the [locationCode] payload is encoded and interpreted.
 * @property locationCode The specific location identifier parsed according to [locationType].
 * @property supplementaryLocation Optional sub-location, zone, stage, or platform identifier.
 */
@Serializable
data class Loc1(
    val locationType: Loc1Type,
    val locationCode: Loc1Payload,
    val supplementaryLocation: Int? = null,
)

/**
 * An ITSO Location Type 2 (LOC2) data element: the fixed 7 byte form used by transient ticket
 * records (ITSO TS 1000-1:2025-03, clause 4.2.4.2).
 *
 * @property locationTypeCode The LocDefType as stored, including values [Loc1Type] does not list.
 * @property location The decoded body. Types without a typed decoding keep all six body bytes.
 */
@Serializable
data class Loc2(
    val locationTypeCode: Int,
    val location: Loc1Payload,
) {
    val locationType: Loc1Type?
        get() = Loc1Type.entries.find { it.code == locationTypeCode }
}

/**
 * Standard ITSO Location Type indicators used within LOC1 structures.
 */
enum class Loc1Type(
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
        fun fromCode(code: Int): Loc1Type =
            requireNotNull(entries.find { it.code == code }) {
                "Unknown location type: $code"
            }
    }
}

@Serializable
sealed interface Loc1Payload {
    @Serializable
    data class BusFareStageType1(
        val machineNumber: ByteString,
        val stageNumber: Byte,
    ) : Loc1Payload

    @Serializable
    data class ShortRailNlc(
        val nlc: String,
    ) : Loc1Payload {
        val name: String
            get() = StationRepository.getStationName(nlc) ?: "Unknown"
    }

    /** Fallback for raw bit-packed or unparsed hex bytes */
    @Serializable
    data class RawBytes(
        val bytes: ByteString,
    ) : Loc1Payload
}

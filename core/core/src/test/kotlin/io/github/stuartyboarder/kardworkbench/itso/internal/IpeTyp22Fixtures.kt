package io.github.stuartyboarder.kardworkbench.itso.internal

import kotlinx.io.bytestring.ByteString

internal fun typ22IpeEntry() = ipeDirEntry(typ = 22)

// A minimal TYP 22 IFR 1 IPE with no optional elements and no IIN: 24 bytes of mandatory data
// after the 2-byte dataset header, padded to the 4-byte block size, followed by the 16-byte IPE
// trailer that sits outside the IPE data group.
internal fun typ22Ifr1NoOptional(): ByteString =
    ByteString(
        IpeBuilder(44)
            .apply {
                appendBits(7, 6) // IPELength in 4-byte blocks
                appendBits(0, 6) // IPEBitMap
                appendBits(1, 4) // IPEFormatRevision
                appendBits(0x13, 8) // RemoveDate
                appendBits(0x1234, 16) // ProductRetailer
                appendBits(0x0001, 16) // TYP22Flags: Transferable
                appendBits(0, 2) // RFU
                appendBits(15, 6) // PassbackTime
                appendBits(0x03E8, 14) // IssueDate
                appendBits(900, 11) // ExpiryTime
                appendBits(0, 1) // RFU
                appendBits(6, 6) // AutoRenewQuantity1
                appendBits(5, 3) // Class
                appendBits(7, 5) // ValidityCode
                appendBits(1, 24) // ValidityStartDTS
                appendBits(0x22, 8) // PromotionCode
                appendBits(0x3E, 8) // ValidOnDayCode
                appendBits(1, 8) // PartySizeAdult
                appendBits(2, 8) // PartySizeChild
                appendBits(3, 8) // PartySizeConcession
                appendBits(0, 4) // RFU
                appendBits(0x05, 4) // AmountPaidCurrencyCode
                appendBits(0x1234, 16) // AmountPaid
                appendBits(0x01, 4) // AmountPaidMethodOfPayment
                appendBits(0x123, 12) // AmountPaidVATSalesTax
            }.bytes,
    )

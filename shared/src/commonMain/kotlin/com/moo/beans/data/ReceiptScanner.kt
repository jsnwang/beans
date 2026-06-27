package com.moo.beans.data

interface ReceiptScanner {
    /**
     * Parse a receipt image into structured items + (optionally) the receipt's tip and tax.
     * @param jpeg the captured photo as JPEG bytes.
     * @throws ReceiptScanException on network/API/parse failure.
     */
    suspend fun scan(jpeg: ByteArray): ScannedReceipt
}

data class ScannedReceipt(
    val items: List<LineItem>,
    val tip: Double? = null,
    val tax: Double? = null,
    /** Store/restaurant name read off the receipt, or a short guess from the items. */
    val name: String? = null,
)

class ReceiptScanException(message: String, cause: Throwable? = null) : Exception(message, cause)

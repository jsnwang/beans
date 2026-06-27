package com.moo.beans.data

import kotlinx.serialization.Serializable

/** How the line items for a receipt are obtained. */
@Serializable
enum class ReceiptSource {
    /** Capture a photo and OCR the items. */
    Scan,

    /** Type the items by hand. */
    Manual,
}

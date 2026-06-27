package com.moo.beans.viewmodel

import com.moo.beans.data.Receipt

/** Receipts that share a calendar day, under a formatted [dateLabel] like "June 2 2026". */
data class ReceiptGroup(
    val dateLabel: String,
    val receipts: List<Receipt>,
)

data class ReceiptsUiState(
    /** Day groups, newest day first; receipts within a group are newest first. */
    val groups: List<ReceiptGroup> = emptyList(),
) {
    val isEmpty: Boolean get() = groups.isEmpty()
}

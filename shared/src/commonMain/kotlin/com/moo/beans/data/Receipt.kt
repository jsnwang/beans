package com.moo.beans.data

import kotlinx.serialization.Serializable

/**
 * A finalized, persisted receipt. Stores the raw inputs (people, items, tax, tip, split rules);
 * per-person [totals] and [grandTotal] are derived on demand via [computeTotals] so they always
 * reflect the stored inputs and never drift.
 */
@Serializable
data class Receipt(
    val id: String = newId(),
    val name: String,
    val people: List<Person> = emptyList(),
    val items: List<LineItem> = emptyList(),
    val tax: Double = 0.0,
    val tip: Double = 0.0,
    val tipRule: SplitRule = SplitRule.Proportional,
    val taxRule: SplitRule = SplitRule.Proportional,
    val source: ReceiptSource? = null,
    val payerId: String? = null,
    /** Epoch millis the receipt was first saved. 0 = legacy receipt saved before dates existed. */
    val createdAt: Long = 0L,
) {
    val itemsSubtotal: Double get() = items.sumOf { it.price }
    val grandTotal: Double get() = itemsSubtotal + tax + tip
    val peopleCount: Int get() = people.size
    val unassignedItems: List<LineItem> get() = items.filter { it.assignedTo.isEmpty() }
    val totals: List<PersonTotal> get() = computeTotals(items, people, tax, tip, tipRule, taxRule)
}

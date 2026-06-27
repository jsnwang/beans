package com.moo.beans.viewmodel

import com.moo.beans.data.LineItem
import com.moo.beans.data.Person
import com.moo.beans.data.PersonTotal
import com.moo.beans.data.ReceiptSource
import com.moo.beans.data.SplitRule
import com.moo.beans.data.computeTotals

data class WizardUiState(
    val editingId: String? = null,
    /** Original creation time of the receipt being edited; null for a new receipt. */
    val editingCreatedAt: Long? = null,
    val name: String = "",
    val people: List<Person> = emptyList(),
    val payerId: String? = null,
    val savedNames: List<String> = emptyList(),
    val recentNames: List<String> = emptyList(),
    val source: ReceiptSource? = null,
    val items: List<LineItem> = emptyList(),
    val tax: String = "",
    val taxRule: SplitRule = SplitRule.Proportional,
    val taxFromReceipt: Boolean = false,
    val tip: String = "",
    val tipRule: SplitRule = SplitRule.Proportional,
    val tipFromReceipt: Boolean = false,
    /** True while a picked/captured image is being scanned by [com.moo.beans.data.ReceiptScanner]. */
    val scanning: Boolean = false,
    /** Set when the most recent scan failed or returned no items; cleared on retry. */
    val scanError: String? = null,
) {
    val taxValue: Double get() = tax.toDoubleOrNull() ?: 0.0
    val tipValue: Double get() = tip.toDoubleOrNull() ?: 0.0

    /** Items the user has actually entered — excludes the trailing blank editing row. */
    val realItems: List<LineItem>
        get() = items.filter { it.description.isNotBlank() || it.price > 0.0 }

    val itemsSubtotal: Double get() = realItems.sumOf { it.price }
    val unassignedItems: List<LineItem> get() = realItems.filter { it.assignedTo.isEmpty() }
    val totals: List<PersonTotal>
        get() = computeTotals(realItems, people, taxValue, tipValue, tipRule, taxRule)
    val grandTotal: Double get() = itemsSubtotal + taxValue + tipValue
}

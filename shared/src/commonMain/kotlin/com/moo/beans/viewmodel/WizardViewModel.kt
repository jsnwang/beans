package com.moo.beans.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moo.beans.data.LineItem
import com.moo.beans.data.Person
import com.moo.beans.data.Receipt
import com.moo.beans.data.ReceiptScanException
import com.moo.beans.data.ReceiptScanner
import com.moo.beans.data.ReceiptSource
import com.moo.beans.data.ReceiptsRepository
import com.moo.beans.data.ScannedReceipt
import com.moo.beans.data.nowMillis
import com.moo.beans.data.SplitterRepository
import com.moo.beans.util.toFixed2
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class WizardViewModel(
    private val repository: SplitterRepository,
    private val receiptsRepository: ReceiptsRepository,
    private val scanner: ReceiptScanner,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        WizardUiState(
            tipRule = repository.initialDefaultTipRule,
            taxRule = repository.initialDefaultTaxRule,
        )
    )
    val uiState: StateFlow<WizardUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.savedNames.collect { names ->
                _uiState.update { it.copy(savedNames = names) }
            }
        }
        viewModelScope.launch {
            repository.recentNames.collect { names ->
                _uiState.update { it.copy(recentNames = names) }
            }
        }
        viewModelScope.launch {
            repository.defaultTipRule.collect { rule ->
                _uiState.update { it.copy(tipRule = rule) }
            }
        }
        viewModelScope.launch {
            repository.defaultTaxRule.collect { rule ->
                _uiState.update { it.copy(taxRule = rule) }
            }
        }
    }

    // --- People ---

    fun addPerson(name: String) {
        val cleaned = name.trim()
        if (cleaned.isEmpty()) return
        if (_uiState.value.people.any { it.name.equals(cleaned, ignoreCase = true) }) return
        val person = Person(name = cleaned)
        _uiState.update { it.copy(people = it.people + person) }
        // Saved "recents" are intentionally NOT updated here — they persist only when the whole
        // flow completes (see saveAndReset), so the Recent grid stays stable mid-flow.
    }

    fun removePerson(id: String) {
        _uiState.update { state ->
            state.copy(
                people = state.people.filterNot { it.id == id },
                items = state.items.map { it.copy(assignedTo = it.assignedTo - id) },
            )
        }
    }

    fun removeSavedName(name: String) {
        viewModelScope.launch {
            repository.saveNames(
                _uiState.value.savedNames.filterNot { it.equals(name, ignoreCase = true) }
            )
        }
    }

    // --- Source ---

    fun setSource(source: ReceiptSource) {
        _uiState.update { it.copy(source = source) }
    }

    // --- Items ---

    /** Guarantees a trailing blank row so the user always has an empty cell to type into. */
    fun ensureEditableRows() {
        _uiState.update { it.copy(items = withTrailingBlankRow(it.items)) }
    }

    fun setItemDescription(id: String, description: String) {
        _uiState.update { state ->
            val items = state.items.map {
                if (it.id == id) it.copy(description = description) else it
            }
            state.copy(items = items)
        }
    }

    fun setItemPrice(id: String, price: Double) {
        _uiState.update { state ->
            val items = state.items.map {
                if (it.id == id) it.copy(price = price) else it
            }
            state.copy(items = items)
        }
    }

    fun removeItem(id: String) {
        _uiState.update { it.copy(items = it.items.filterNot { item -> item.id == id }) }
    }

    fun addBlankItem() {
        _uiState.update { it.copy(items = it.items + LineItem(description = "", price = 0.0)) }
    }

    /** Drops blank rows and trims descriptions. Called when leaving the Items step. */
    fun commitItems() {
        _uiState.update { state ->
            state.copy(
                items = state.realItems.map { it.copy(description = it.description.trim()) }
            )
        }
    }

    /**
     * Scans a picked/captured JPEG in-place (no dedicated screen): flips [WizardUiState.scanning] on,
     * then ingests the result or surfaces [WizardUiState.scanError]. Used by the Items step so import
     * loading happens inline in the wizard rather than on a separate page.
     */
    fun scanImage(bytes: ByteArray) {
        _uiState.update { it.copy(scanning = true, scanError = null) }
        viewModelScope.launch {
            try {
                val result = scanner.scan(bytes)
                if (result.items.isEmpty()) {
                    _uiState.update {
                        it.copy(scanning = false, scanError = "No items detected — try another photo.")
                    }
                } else {
                    ingestParsedReceipt(result)
                    _uiState.update { it.copy(scanning = false, scanError = null) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: ReceiptScanException) {
                _uiState.update {
                    it.copy(scanning = false, scanError = e.message ?: "Couldn't read that receipt.")
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(scanning = false, scanError = "Couldn't read that receipt.") }
            }
        }
    }

    /** Dismisses a scan error so the user can keep editing items manually. */
    fun clearScanError() {
        _uiState.update { it.copy(scanError = null) }
    }

    /**
     * Ingests a scanned receipt: appends items (dropping the trailing blank row) and pre-fills
     * tip/tax if the model returned values. Overwrites existing tip/tax — a re-scan replaces.
     */
    fun ingestParsedReceipt(receipt: ScannedReceipt) {
        _uiState.update { state ->
            state.copy(
                items = if (receipt.items.isEmpty()) state.items else state.realItems + receipt.items,
                tip = receipt.tip?.toFixed2() ?: state.tip,
                tipFromReceipt = if (receipt.tip != null) true else state.tipFromReceipt,
                tax = receipt.tax?.toFixed2() ?: state.tax,
                taxFromReceipt = if (receipt.tax != null) true else state.taxFromReceipt,
                // Only adopt the scanned name when the user hasn't named the receipt yet.
                name = if (state.name.isBlank()) receipt.name ?: state.name else state.name,
            )
        }
    }

    // --- Assignment ---

    fun toggleAssignment(itemId: String, personId: String) {
        _uiState.update { state ->
            state.copy(items = state.items.map { item ->
                if (item.id != itemId) item
                else item.copy(
                    assignedTo = if (personId in item.assignedTo) item.assignedTo - personId
                    else item.assignedTo + personId
                )
            })
        }
    }

    fun assignItemToAll(itemId: String) {
        _uiState.update { state ->
            val allIds = state.people.map { it.id }.toSet()
            state.copy(items = state.items.map { item ->
                if (item.id == itemId) item.copy(assignedTo = allIds) else item
            })
        }
    }

    fun clearAssignments(itemId: String) {
        _uiState.update { state ->
            state.copy(items = state.items.map { item ->
                if (item.id == itemId) item.copy(assignedTo = emptySet()) else item
            })
        }
    }

    // --- Tax & tip ---

    fun setTax(value: String) {
        if (!isValidMoneyInput(value)) return
        _uiState.update { it.copy(tax = value, taxFromReceipt = it.taxFromReceipt && value == it.tax) }
    }

    fun setTip(value: String) {
        if (!isValidMoneyInput(value)) return
        _uiState.update { it.copy(tip = value, tipFromReceipt = it.tipFromReceipt && value == it.tip) }
    }

    // --- Name ---

    fun setName(name: String) {
        _uiState.update { it.copy(name = name) }
    }

    fun setPayer(id: String?) {
        _uiState.update { it.copy(payerId = id) }
    }

    // --- Lifecycle ---

    /**
     * Seeds the wizard with an existing receipt for editing. No-op for a fresh receipt (null id) or
     * if the same receipt is already loaded, so it's safe to call from a LaunchedEffect on entry.
     */
    fun loadForEdit(id: String?) {
        if (id == null || _uiState.value.editingId == id) return
        viewModelScope.launch {
            val receipt = receiptsRepository.get(id) ?: return@launch
            _uiState.update { state ->
                state.copy(
                    editingId = receipt.id,
                    editingCreatedAt = receipt.createdAt,
                    name = receipt.name,
                    people = receipt.people,
                    payerId = receipt.payerId,
                    items = receipt.items,
                    tax = if (receipt.tax > 0.0) receipt.tax.toFixed2() else "",
                    taxFromReceipt = false,
                    taxRule = receipt.taxRule,
                    tip = if (receipt.tip > 0.0) receipt.tip.toFixed2() else "",
                    tipFromReceipt = false,
                    tipRule = receipt.tipRule,
                    source = receipt.source,
                )
            }
        }
    }

    /**
     * Persists the current receipt (new or, when [WizardUiState.editingId] is set, an update) and
     * clears the wizard, keeping persisted saved names + current default rules. Empty receipts
     * (no people and no items) are discarded without saving.
     */
    fun saveAndReset() {
        val state = _uiState.value
        if (state.people.isNotEmpty() || state.realItems.isNotEmpty()) {
            val base = Receipt(
                name = state.name.ifBlank { "Receipt" },
                people = state.people,
                items = state.realItems,
                tax = state.taxValue,
                tip = state.tipValue,
                tipRule = state.tipRule,
                taxRule = state.taxRule,
                source = state.source,
                payerId = state.payerId,
                // Keep the original date when editing; stamp "now" for a brand-new receipt.
                createdAt = state.editingCreatedAt ?: nowMillis(),
            )
            val receipt = if (state.editingId != null) base.copy(id = state.editingId) else base
            viewModelScope.launch { receiptsRepository.upsert(receipt) }
            if (state.people.isNotEmpty()) {
                val names = state.people.map { it.name }
                viewModelScope.launch {
                    // "Recent" = exactly this receipt's people (replaced each time).
                    repository.saveRecentNames(names)
                    // "People" roster = everyone ever, unioned in and never auto-pruned.
                    repository.saveNames((state.savedNames + names).distinctBy { it.lowercase() })
                }
            }
        }
        _uiState.update {
            WizardUiState(
                savedNames = it.savedNames,
                recentNames = it.recentNames,
                tipRule = repository.initialDefaultTipRule,
                taxRule = repository.initialDefaultTaxRule,
            )
        }
    }

    private fun withTrailingBlankRow(items: List<LineItem>): List<LineItem> {
        val last = items.lastOrNull()
        return if (last == null || last.description.isNotBlank() || last.price > 0.0) {
            items + LineItem(description = "", price = 0.0)
        } else {
            items
        }
    }

    private fun isValidMoneyInput(s: String): Boolean {
        if (s.isEmpty()) return true
        if (s.length > 8) return false
        return s.matches(Regex("""^\d*\.?\d{0,2}$"""))
    }
}

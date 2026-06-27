package com.moo.beans.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moo.beans.data.Receipt
import com.moo.beans.data.ReceiptsRepository
import com.moo.beans.util.formatLongDate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class ReceiptsViewModel(
    private val repository: ReceiptsRepository,
) : ViewModel() {

    private val _receipts = repository.receipts
    val uiState: StateFlow<ReceiptsUiState> = _receipts
        .map { ReceiptsUiState(groups = groupByDay(it)) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ReceiptsUiState(),
        )

    /** Sorts newest-first and groups receipts into one [ReceiptGroup] per local calendar day. */
    private fun groupByDay(receipts: List<Receipt>): List<ReceiptGroup> {
        val zone = TimeZone.currentSystemDefault()
        return receipts
            .sortedByDescending { it.createdAt }
            .groupBy { Instant.fromEpochMilliseconds(it.createdAt).toLocalDateTime(zone).date }
            .map { (date, dayReceipts) -> ReceiptGroup(formatLongDate(date), dayReceipts) }
    }

    fun delete(id: String) {
        viewModelScope.launch {
            repository.delete(id)
        }
    }

    fun restore(receipt: com.moo.beans.data.Receipt) {
        viewModelScope.launch {
            repository.upsert(receipt)
        }
    }
}

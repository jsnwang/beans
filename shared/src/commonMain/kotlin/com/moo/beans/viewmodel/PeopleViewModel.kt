package com.moo.beans.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moo.beans.data.ReceiptsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PeopleViewModel(
    private val repository: ReceiptsRepository,
) : ViewModel() {

    val uiState: StateFlow<PeopleUiState> = combine(
        repository.receipts,
        repository.settledDebts
    ) { receipts, settledSet ->
        // Map of (PersonA, PersonB) -> balance. Positive means A owes B.
        // We ensure PersonA.id < PersonB.id for a stable key.
        val pairBalances = mutableMapOf<Pair<String, String>, Double>()
        // Track the raw contributions for the breakdown
        val pairContributions = mutableMapOf<Pair<String, String>, MutableList<DebtContribution>>()
        val names = mutableMapOf<String, String>()

        receipts.forEach { receipt ->
            val payerId = receipt.payerId ?: return@forEach
            val payer = receipt.people.find { it.id == payerId } ?: return@forEach
            val payerName = payer.name
            names[payerName] = payerName

            receipt.totals.forEach { personTotal ->
                val personName = personTotal.person.name
                names[personName] = personName

                if (personTotal.person.id != payerId) {
                    val isSettled = "${receipt.id}:${personTotal.person.id}" in settledSet
                    if (!isSettled) {
                        val amount = personTotal.total
                        
                        // Define stable pair where name1 < name2
                        val (n1, n2) = if (personName < payerName) personName to payerName else payerName to personName
                        val isFirstDebtor = personName == n1
                        
                        val delta = if (isFirstDebtor) amount else -amount
                        pairBalances[n1 to n2] = (pairBalances[n1 to n2] ?: 0.0) + delta
                        
                        pairContributions.getOrPut(n1 to n2) { mutableListOf() }.add(
                            DebtContribution(
                                receiptId = receipt.id,
                                personId = personTotal.person.id,
                                receiptName = receipt.name,
                                amount = amount,
                                payerId = payerId,
                                payerName = payerName
                            )
                        )
                    }
                }
            }
        }

        val netDebts = pairBalances.mapNotNull { (pair, balance) ->
            if (balance == 0.0) return@mapNotNull null
            
            val (n1, n2) = pair
            val (debtorName, creditorName) = if (balance > 0) n1 to n2 else n2 to n1
            val absAmount = kotlin.math.abs(balance)

            PersonDebt(
                debtorName = debtorName,
                creditorName = creditorName,
                amount = absAmount,
                contributions = pairContributions[pair] ?: emptyList()
            )
        }.sortedByDescending { it.amount }

        PeopleUiState(debts = netDebts)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PeopleUiState()
    )

    fun settleDebt(debt: PersonDebt) {
        viewModelScope.launch {
            debt.contributions.forEach { contribution ->
                // The contribution already has the correct receiptId and personId (debtor) 
                // to settle. Note that if n1 was debtor, personId is n1's ID.
                // If n2 was debtor, balance was negative, but contributions are recorded 
                // from the debtor's perspective relative to THAT receipt.
                // Wait, let's be careful. The contribution records who paid.
                // If A owes B, and A was the personTotal.person, we mark A as settled for that receipt.
                repository.settleDebt(contribution.receiptId, contribution.personId)
            }
        }
    }

    fun restoreDebt(debt: PersonDebt) {
        viewModelScope.launch {
            debt.contributions.forEach { contribution ->
                repository.unsettleDebt(contribution.receiptId, contribution.personId)
            }
        }
    }
}

data class PeopleUiState(
    val debts: List<PersonDebt> = emptyList(),
)

data class PersonDebt(
    val debtorName: String,
    val creditorName: String,
    val amount: Double,
    val contributions: List<DebtContribution>
) {
    val id: String get() = "${debtorName}_${creditorName}"
}

data class DebtContribution(
    val receiptId: String,
    val personId: String,
    val receiptName: String,
    val amount: Double,
    val payerId: String,
    val payerName: String
)

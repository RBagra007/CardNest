package com.cardnest.vault.ui.screens.loans

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cardnest.vault.domain.model.CreditCard
import com.cardnest.vault.domain.model.Loan
import com.cardnest.vault.domain.model.LoanType
import com.cardnest.vault.domain.repository.CardRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LoansUiState(
    val loans: List<Loan> = emptyList(),
    val filteredLoans: List<Loan> = emptyList(),
    val cards: List<CreditCard> = emptyList(),
    val selectedTypeFilter: LoanType? = null,
    val totalMonthlyEmi: Double = 0.0,
    val totalOutstanding: Double = 0.0,
    val activeLoanCount: Int = 0
)

class LoansViewModel(
    private val repository: CardRepository
) : ViewModel() {

    private val _events = MutableSharedFlow<String>()
    val events = _events.asSharedFlow()

    private val _typeFilter = MutableStateFlow<LoanType?>(null)

    val uiState: StateFlow<LoansUiState> = combine(
        repository.observeAllLoans(),
        repository.observeAllCards(),
        _typeFilter
    ) { loans, cards, typeFilter ->
        val active = loans.filterNot { it.isCompleted }
        val filtered = if (typeFilter == null) loans else loans.filter { it.loanType == typeFilter }
        LoansUiState(
            loans = loans,
            filteredLoans = filtered,
            cards = cards,
            selectedTypeFilter = typeFilter,
            totalMonthlyEmi = active.sumOf { it.monthlyEmi },
            totalOutstanding = active.sumOf { it.outstandingBalance },
            activeLoanCount = active.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LoansUiState()
    )

    fun setTypeFilter(type: LoanType?) {
        _typeFilter.value = type
    }

    fun saveLoan(loan: Loan) {
        viewModelScope.launch {
            repository.saveLoan(loan)
            _events.emit(if (loan.id == 0L) "${loan.name} added" else "${loan.name} updated")
        }
    }

    fun deleteLoan(loan: Loan) {
        viewModelScope.launch {
            repository.deleteLoan(loan.id)
            _events.emit("${loan.name} deleted")
        }
    }

    fun markPaid(loan: Loan) {
        viewModelScope.launch {
            repository.markLoanEmiPaid(loan.id)
            _events.emit("${loan.name} EMI marked paid")
        }
    }

    fun markUnpaid(loan: Loan) {
        viewModelScope.launch {
            repository.revertLoanEmiUnpaid(loan.id)
            _events.emit("${loan.name} reverted 1 EMI to unpaid")
        }
    }

    fun resetCompletelyUnpaid(loan: Loan) {
        viewModelScope.launch {
            repository.resetLoanCompletelyUnpaid(loan.id)
            _events.emit("${loan.name} marked completely unpaid (0/${loan.effectiveTotalMonths} paid)")
        }
    }

    fun toggleInstallment(loan: Loan, installmentNumber: Int) {
        viewModelScope.launch {
            repository.toggleLoanInstallment(loan.id, installmentNumber)
        }
    }

    class Factory(private val repository: CardRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LoansViewModel(repository) as T
        }
    }
}

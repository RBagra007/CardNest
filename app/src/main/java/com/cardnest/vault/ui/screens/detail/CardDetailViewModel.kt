package com.cardnest.vault.ui.screens.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cardnest.vault.domain.model.CreditCard
import com.cardnest.vault.domain.model.EmiReminder
import com.cardnest.vault.domain.repository.CardRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CardDetailUiState(
    val card: CreditCard? = null,
    val emis: List<EmiReminder> = emptyList(),
    val isLoading: Boolean = true
)

class CardDetailViewModel(
    private val repository: CardRepository,
    private val cardId: Long
) : ViewModel() {

    private val _events = MutableSharedFlow<String>()
    val events = _events.asSharedFlow()

    val uiState: StateFlow<CardDetailUiState> = combine(
        repository.observeCardById(cardId),
        repository.observeEmisForCard(cardId)
    ) { card, emis ->
        CardDetailUiState(
            card = card,
            emis = emis,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CardDetailUiState()
    )

    fun updateBalances(billed: Double, unbilled: Double) {
        viewModelScope.launch {
            repository.updateBalances(cardId, billed, unbilled)
            _events.emit("Balances updated")
        }
    }

    fun addAnnualSpend(additionalAmount: Double) {
        val current = uiState.value.card ?: return
        if (additionalAmount <= 0.0) return
        viewModelScope.launch {
            val updatedTotal = current.annualSpendProgress + additionalAmount
            repository.updateAnnualSpendProgress(cardId, updatedTotal)
            val ym = java.time.YearMonth.now().toString()
            val updatedMonthly = current.effectiveCurrentMonthSpend + additionalAmount
            repository.updateMonthlySpend(cardId, updatedMonthly, ym)
            _events.emit("Added to annual & monthly spend")
        }
    }

    fun updateAnnualCashback(cashback: Double) {
        viewModelScope.launch {
            repository.updateAnnualCashback(cardId, cashback.coerceAtLeast(0.0))
            _events.emit("Annual cashback updated")
        }
    }

    fun adjustDomesticLounge(delta: Int) {
        val card = uiState.value.card ?: return
        val next = (card.domesticLoungeUsed + delta).coerceIn(0, card.domesticLoungeTotal.coerceAtLeast(99))
        viewModelScope.launch {
            repository.updateLoungeUsed(cardId, next, card.intlLoungeUsed)
        }
    }

    fun adjustIntlLounge(delta: Int) {
        val card = uiState.value.card ?: return
        val next = (card.intlLoungeUsed + delta).coerceIn(0, card.intlLoungeTotal.coerceAtLeast(99))
        viewModelScope.launch {
            repository.updateLoungeUsed(cardId, card.domesticLoungeUsed, next)
        }
    }

    fun resetLoungeCounts() {
        viewModelScope.launch {
            repository.updateLoungeUsed(cardId, 0, 0)
            _events.emit("Lounge visit counters reset")
        }
    }

    fun updateRewardPoints(points: Long) {
        viewModelScope.launch {
            repository.updateRewardPoints(cardId, points.coerceAtLeast(0L))
            _events.emit("Reward points updated")
        }
    }

    fun markBillPaid() {
        viewModelScope.launch {
            val updated = repository.markBillPaidAndAdvanceCycle(cardId)
            if (updated != null) {
                _events.emit("Bill marked paid • Advanced to ${updated.nextDueDate}")
            }
        }
    }

    fun revertBillToUnpaid() {
        viewModelScope.launch {
            val restored = repository.revertBillToUnpaid(cardId)
            if (restored != null) {
                _events.emit("Bill reverted to unpaid • Due ${restored.nextDueDate}")
            }
        }
    }

    fun markBillCompletelyUnpaid(dueDate: java.time.LocalDate, billedBalance: Double) {
        viewModelScope.launch {
            val restored = repository.markBillCompletelyUnpaid(cardId, dueDate, billedBalance)
            if (restored != null) {
                _events.emit("Bill marked completely unpaid • Due ${restored.nextDueDate}")
            }
        }
    }

    fun saveEmi(emi: EmiReminder) {
        if (emi.name.isBlank() || emi.monthlyAmount <= 0.0) return
        viewModelScope.launch {
            repository.saveEmi(emi.copy(cardId = cardId))
            _events.emit(if (emi.id == 0L) "EMI added" else "EMI updated")
        }
    }

    fun markEmiPaid(emi: EmiReminder) {
        viewModelScope.launch {
            repository.markEmiPaid(emi.id)
            _events.emit("${emi.name} marked paid for this month")
        }
    }

    fun revertEmiUnpaid(emi: EmiReminder) {
        viewModelScope.launch {
            repository.revertEmiUnpaid(emi.id)
            _events.emit("${emi.name} reverted 1 EMI to unpaid")
        }
    }

    fun resetEmiCompletelyUnpaid(emi: EmiReminder) {
        viewModelScope.launch {
            repository.resetEmiCompletelyUnpaid(emi.id)
            _events.emit("${emi.name} marked completely unpaid (0/${emi.effectiveTotalMonths} paid)")
        }
    }

    fun toggleEmiInstallment(emi: EmiReminder, installmentNumber: Int) {
        viewModelScope.launch {
            repository.toggleEmiInstallment(emi.id, installmentNumber)
        }
    }

    fun deleteEmi(emiId: Long) {
        viewModelScope.launch {
            repository.deleteEmi(emiId)
            _events.emit("EMI removed")
        }
    }

    fun deleteCard(onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteCard(cardId)
            onDeleted()
        }
    }

    class Factory(
        private val repository: CardRepository,
        private val cardId: Long
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CardDetailViewModel(repository, cardId) as T
        }
    }
}

package com.cardnest.vault.ui.screens.subscriptions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cardnest.vault.domain.model.CreditCard
import com.cardnest.vault.domain.model.Subscription
import com.cardnest.vault.domain.repository.CardRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SubscriptionsUiState(
    val subscriptions: List<Subscription> = emptyList(),
    val cards: List<CreditCard> = emptyList(),
    val totalMonthlyCost: Double = 0.0,
    val totalYearlyCost: Double = 0.0,
    val activeCount: Int = 0
)

class SubscriptionsViewModel(
    private val repository: CardRepository
) : ViewModel() {

    private val _messages = MutableSharedFlow<String>()
    val messages = _messages.asSharedFlow()

    val uiState: StateFlow<SubscriptionsUiState> = combine(
        repository.observeAllSubscriptions(),
        repository.observeAllCards()
    ) { subs, cards ->
        val active = subs.filter { it.isActive }
        val monthly = active.sumOf { it.monthlyEquivalent }
        SubscriptionsUiState(
            subscriptions = subs,
            cards = cards,
            totalMonthlyCost = monthly,
            totalYearlyCost = monthly * 12.0,
            activeCount = active.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SubscriptionsUiState()
    )

    fun saveSubscription(sub: Subscription) {
        viewModelScope.launch {
            repository.saveSubscription(sub)
            _messages.emit("Saved ${sub.name}")
        }
    }

    fun deleteSubscription(sub: Subscription) {
        viewModelScope.launch {
            repository.deleteSubscription(sub.id)
            _messages.emit("Deleted ${sub.name}")
        }
    }

    fun markRenewed(sub: Subscription) {
        viewModelScope.launch {
            repository.markSubscriptionRenewed(sub.id)
            _messages.emit("${sub.name} marked renewed")
        }
    }

    fun toggleActive(sub: Subscription) {
        viewModelScope.launch {
            repository.setSubscriptionActive(sub.id, !sub.isActive)
            _messages.emit(if (!sub.isActive) "${sub.name} resumed" else "${sub.name} paused")
        }
    }

    class Factory(private val repository: CardRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SubscriptionsViewModel(repository) as T
        }
    }
}

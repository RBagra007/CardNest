package com.cardnest.vault.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cardnest.vault.domain.model.BankGroupSummary
import com.cardnest.vault.domain.model.BillingCycleCalculator
import com.cardnest.vault.domain.model.CreditCard
import com.cardnest.vault.domain.model.EmiReminder
import com.cardnest.vault.domain.model.Loan
import com.cardnest.vault.domain.model.UtilizationSummary
import com.cardnest.vault.domain.repository.CardRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class CardFilter(val label: String) {
    ALL("All"),
    LTF("Lifetime Free"),
    ANNUAL_FEE("Annual Fee"),
    DUE_SOON("Due ≤7d")
}

enum class DashboardViewMode(val label: String) {
    STACKED("Cards"),
    BY_BANK("By Bank")
}

data class DashboardEmiItem(
    val emi: EmiReminder,
    val parentCard: CreditCard,
    val daysUntilDue: Long
) {
    val totalRemainingPayable: Double
        get() = (emi.monthlyAmount * emi.remainingMonths.coerceAtLeast(0)).coerceAtLeast(0.0)
}

sealed interface HomeSnackbarEvent {
    data class Message(val text: String) : HomeSnackbarEvent
    data class BillMarkedPaid(val cardId: Long, val text: String) : HomeSnackbarEvent
    data class EmiMarkedPaid(val emiId: Long, val text: String) : HomeSnackbarEvent
}

data class HomeUiState(
    val cards: List<CreditCard> = emptyList(),
    val filteredCards: List<CreditCard> = emptyList(),
    val bankGroups: List<BankGroupSummary> = emptyList(),
    val upcomingBills: List<CreditCard> = emptyList(),
    val dashboardEmis: List<DashboardEmiItem> = emptyList(),
    val activeLoans: List<Loan> = emptyList(),
    val totalMonthlyLoanEmi: Double = 0.0,
    val totalLoanOutstanding: Double = 0.0,
    val nextLoanDue: Loan? = null,
    val bestCardToday: CreditCard? = null,
    val utilizationSummary: UtilizationSummary = UtilizationSummary(0.0, 0.0, 0.0),
    val ltfCount: Int = 0,
    val annualFeeCount: Int = 0,
    val activeEmiCount: Int = 0,
    val totalMonthlyEmi: Double = 0.0,
    val expiringSoonCount: Int = 0,
    val searchQuery: String = "",
    val activeFilter: CardFilter = CardFilter.ALL,
    val viewMode: DashboardViewMode = DashboardViewMode.STACKED,
    val isLoading: Boolean = true
)

class HomeViewModel(
    private val repository: CardRepository
) : ViewModel() {

    private val _events = MutableSharedFlow<HomeSnackbarEvent>()
    val events = _events.asSharedFlow()

    private val _searchQuery = MutableStateFlow("")
    private val _activeFilter = MutableStateFlow(CardFilter.ALL)
    private val _viewMode = MutableStateFlow(DashboardViewMode.STACKED)

    init {
        viewModelScope.launch {
            repository.ensureDefaultBanksSeeded()
        }
    }

    private data class FilterState(
        val query: String,
        val filter: CardFilter,
        val viewMode: DashboardViewMode
    )

    private val filterFlow = combine(_searchQuery, _activeFilter, _viewMode) { q, f, v ->
        FilterState(q, f, v)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeAllCards(),
        repository.observeAllEmis(),
        repository.observeAllLoans(),
        filterFlow
    ) { cards, emis, loans, filterState ->
        val normalizedQuery = filterState.query.trim().lowercase()
        val cardsById = cards.associateBy { it.id }

        val filtered = cards.filter { card ->
            val matchesFilter = when (filterState.filter) {
                CardFilter.ALL -> true
                CardFilter.LTF -> card.isLifetimeFree
                CardFilter.ANNUAL_FEE -> !card.isLifetimeFree
                CardFilter.DUE_SOON -> card.daysUntilDue <= 7L
            }
            val matchesQuery = normalizedQuery.isEmpty() ||
                card.nickname.lowercase().contains(normalizedQuery) ||
                card.bankName.lowercase().contains(normalizedQuery) ||
                card.variantName.lowercase().contains(normalizedQuery) ||
                card.lastFour.contains(normalizedQuery)
            matchesFilter && matchesQuery
        }

        val bankGroups = filtered
            .groupBy { it.bankName.ifBlank { "Other Bank" } }
            .entries
            .sortedBy { it.key.lowercase() }
            .map { (bankName, bankCards) ->
                BankGroupSummary(
                    bankName = bankName,
                    cards = bankCards.sortedBy { it.daysUntilDue },
                    colorPreset = bankCards.first().colorPreset
                )
            }

        val activeEmis = emis.filterNot { it.isCompleted }
        val dashboardEmis = emis
            .filter { !it.isCompleted || it.isPaidForCurrentMonth }
            .mapNotNull { emi ->
                val parent = cardsById[emi.cardId] ?: return@mapNotNull null
                DashboardEmiItem(
                    emi = emi,
                    parentCard = parent,
                    daysUntilDue = BillingCycleCalculator.daysUntil(emi.nextDueDate)
                )
            }
            .sortedWith(compareBy<DashboardEmiItem> { it.emi.isPaidForCurrentMonth }.thenBy { it.daysUntilDue })

        val activeLoans = loans.filterNot { it.isCompleted }
        val nextLoanDue = activeLoans.minByOrNull { it.daysUntilDue }

        val activeCards = cards.filter { it.isActive }
        val bestCardToday = activeCards.maxByOrNull { it.interestFreeDaysToday }

        HomeUiState(
            cards = cards,
            filteredCards = filtered,
            bankGroups = bankGroups,
            upcomingBills = cards.sortedBy { it.daysUntilDue }.take(5),
            dashboardEmis = dashboardEmis,
            activeLoans = activeLoans,
            totalMonthlyLoanEmi = activeLoans.sumOf { it.monthlyEmi },
            totalLoanOutstanding = activeLoans.sumOf { it.outstandingBalance },
            nextLoanDue = nextLoanDue,
            bestCardToday = bestCardToday,
            utilizationSummary = UtilizationSummary.fromCards(cards),
            ltfCount = cards.count { it.isLifetimeFree },
            annualFeeCount = cards.count { !it.isLifetimeFree },
            activeEmiCount = activeEmis.size,
            totalMonthlyEmi = activeEmis.sumOf(EmiReminder::monthlyAmount),
            expiringSoonCount = cards.count { it.daysUntilExpiry in 0..60 },
            searchQuery = filterState.query,
            activeFilter = filterState.filter,
            viewMode = filterState.viewMode,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilter(filter: CardFilter) {
        _activeFilter.value = filter
    }

    fun setViewMode(mode: DashboardViewMode) {
        _viewMode.value = mode
    }

    fun markBillPaid(card: CreditCard) {
        viewModelScope.launch {
            val updated = repository.markBillPaidAndAdvanceCycle(card.id)
            if (updated != null) {
                _events.emit(
                    HomeSnackbarEvent.BillMarkedPaid(
                        cardId = card.id,
                        text = "${card.nickname} marked paid • Next due ${updated.nextDueDate}"
                    )
                )
            }
        }
    }

    fun revertBillToUnpaid(cardId: Long) {
        viewModelScope.launch {
            val restored = repository.revertBillToUnpaid(cardId)
            if (restored != null) {
                _events.emit(
                    HomeSnackbarEvent.Message(
                        "${restored.nickname} reverted to unpaid • Due ${restored.nextDueDate}"
                    )
                )
            }
        }
    }

    fun markEmiPaid(emi: EmiReminder) {
        viewModelScope.launch {
            repository.markEmiPaid(emi.id)
            _events.emit(
                HomeSnackbarEvent.EmiMarkedPaid(
                    emiId = emi.id,
                    text = "${emi.name} EMI marked paid"
                )
            )
        }
    }

    fun revertEmiUnpaid(emiId: Long) {
        viewModelScope.launch {
            repository.revertEmiUnpaid(emiId)
            _events.emit(HomeSnackbarEvent.Message("EMI reverted 1 month to unpaid"))
        }
    }

    fun resetEmiCompletelyUnpaid(emi: EmiReminder) {
        viewModelScope.launch {
            repository.resetEmiCompletelyUnpaid(emi.id)
            _events.emit(
                HomeSnackbarEvent.Message("${emi.name} marked completely unpaid (0/${emi.effectiveTotalMonths} paid)")
            )
        }
    }

    fun markBillCompletelyUnpaid(cardId: Long, dueDate: java.time.LocalDate, billedBalance: Double) {
        viewModelScope.launch {
            val restored = repository.markBillCompletelyUnpaid(cardId, dueDate, billedBalance)
            if (restored != null) {
                _events.emit(
                    HomeSnackbarEvent.Message("${restored.nickname} marked completely unpaid • Due ${restored.nextDueDate}")
                )
            }
        }
    }

    class Factory(private val repository: CardRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(repository) as T
        }
    }
}

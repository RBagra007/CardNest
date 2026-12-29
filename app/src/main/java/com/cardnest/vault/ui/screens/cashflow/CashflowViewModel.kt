package com.cardnest.vault.ui.screens.cashflow

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cardnest.vault.domain.model.BankSmsParser
import com.cardnest.vault.domain.model.CreditCard
import com.cardnest.vault.domain.model.ParsedBankSms
import com.cardnest.vault.domain.model.PaymentItemType
import com.cardnest.vault.domain.model.PaymentRecord
import com.cardnest.vault.domain.repository.CardRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class OutflowItem(
    val id: String,
    val type: PaymentItemType,
    val title: String,
    val subtitle: String,
    val amount: Double,
    val dueDate: LocalDate,
    val daysUntilDue: Long,
    val linkedCardId: Long? = null
)

data class CashflowUiState(
    val upcomingOutflows: List<OutflowItem> = emptyList(),
    val dueNext7DaysTotal: Double = 0.0,
    val dueNext30DaysTotal: Double = 0.0,
    val paymentHistory: List<PaymentRecord> = emptyList(),
    val cards: List<CreditCard> = emptyList(),
    val cardsByCategory: Map<String, List<CreditCard>> = emptyMap(),
    val totalRewardValueInr: Double = 0.0
)

class CashflowViewModel(
    private val repository: CardRepository
) : ViewModel() {

    private val _events = MutableSharedFlow<String>()
    val events = _events.asSharedFlow()

    val uiState: StateFlow<CashflowUiState> = combine(
        repository.observeAllCards(),
        repository.observeAllActiveEmis(),
        repository.observeAllLoans(),
        repository.observePaymentHistory(),
        repository.observeAllSubscriptions()
    ) { cards, emis, loans, history, subs ->
        val cardsById = cards.associateBy { it.id }
        val outflows = mutableListOf<OutflowItem>()

        cards.forEach { card ->
            if (card.billedBalance > 0.0 || card.daysUntilDue <= 35L) {
                outflows.add(
                    OutflowItem(
                        id = "bill_${card.id}",
                        type = PaymentItemType.BILL,
                        title = "${card.nickname} Bill",
                        subtitle = "${card.bankName} ••${card.lastFour}",
                        amount = card.billedBalance,
                        dueDate = card.nextDueDate,
                        daysUntilDue = card.daysUntilDue,
                        linkedCardId = card.id
                    )
                )
            }
        }

        emis.filterNot { it.isCompleted || it.isPaidForCurrentMonth }.forEach { emi ->
            val parent = cardsById[emi.cardId]
            val days = com.cardnest.vault.domain.model.BillingCycleCalculator.daysUntil(emi.nextDueDate)
            outflows.add(
                OutflowItem(
                    id = "emi_${emi.id}",
                    type = PaymentItemType.EMI,
                    title = "${emi.name} (EMI)",
                    subtitle = parent?.let { "${it.nickname} ••${it.lastFour} • ${emi.remainingMonths} mo left" } ?: "${emi.remainingMonths} mo left",
                    amount = emi.monthlyAmount,
                    dueDate = emi.nextDueDate,
                    daysUntilDue = days,
                    linkedCardId = emi.cardId
                )
            )
        }

        loans.filterNot { it.isCompleted || it.isPaidForCurrentMonth }.forEach { loan ->
            outflows.add(
                OutflowItem(
                    id = "loan_${loan.id}",
                    type = PaymentItemType.LOAN,
                    title = loan.name,
                    subtitle = "${loan.lenderName} • ${loan.loanType.displayName}",
                    amount = loan.monthlyEmi,
                    dueDate = loan.nextDueDate,
                    daysUntilDue = loan.daysUntilDue,
                    linkedCardId = loan.linkedCardId
                )
            )
        }

        subs.filter { it.isActive && it.daysUntilRenewal <= 35L }.forEach { sub ->
            outflows.add(
                OutflowItem(
                    id = "sub_${sub.id}",
                    type = PaymentItemType.BILL,
                    title = "${sub.name} (Sub)",
                    subtitle = "${sub.category} • ${sub.billingCycle.label}",
                    amount = sub.amount,
                    dueDate = sub.nextRenewalDate,
                    daysUntilDue = sub.daysUntilRenewal,
                    linkedCardId = sub.linkedCardId
                )
            )
        }

        val sortedOutflows = outflows.sortedBy { it.dueDate }
        val next7Total = sortedOutflows.filter { it.daysUntilDue in -30..7 }.sumOf { it.amount }
        val next30Total = sortedOutflows.filter { it.daysUntilDue in -30..30 }.sumOf { it.amount }

        val byCategory = cards
            .filter { it.isActive }
            .groupBy { it.bestCategory.ifBlank { "General" } }
            .toSortedMap(String.CASE_INSENSITIVE_ORDER)

        CashflowUiState(
            upcomingOutflows = sortedOutflows,
            dueNext7DaysTotal = next7Total,
            dueNext30DaysTotal = next30Total,
            paymentHistory = history,
            cards = cards,
            cardsByCategory = byCategory,
            totalRewardValueInr = cards.sumOf { it.rewardValueInr }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CashflowUiState()
    )

    fun parseSms(raw: String): ParsedBankSms = BankSmsParser.parse(raw)

    fun applyParsedSmsToCard(parsed: ParsedBankSms, card: CreditCard) {
        val newAmount = parsed.amount ?: return
        viewModelScope.launch {
            if (parsed.isBillStatement) {
                repository.updateBalances(card.id, newAmount, card.unbilledBalance)
                _events.emit("Updated ${card.nickname} billed balance from SMS")
            } else {
                repository.updateBalances(card.id, card.billedBalance, card.unbilledBalance + newAmount)
                _events.emit("Added spend to ${card.nickname} unbilled balance")
            }
        }
    }

    class Factory(private val repository: CardRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CashflowViewModel(repository) as T
        }
    }
}

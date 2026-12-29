package com.cardnest.vault.ui.screens.addedit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cardnest.vault.domain.model.BankCardVariant
import com.cardnest.vault.domain.model.BankProfile
import com.cardnest.vault.domain.model.BillingCycleCalculator
import com.cardnest.vault.domain.model.CardColorPreset
import com.cardnest.vault.domain.model.CardNetwork
import com.cardnest.vault.domain.model.CreditCard
import com.cardnest.vault.domain.repository.CardRepository
import com.cardnest.vault.domain.scanner.CardTextParser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Form state for adding or editing a credit card.
 *
 * `cvv` is strictly optional, encrypted inside SQLCipher AES-256 locally, masked by default,
 * and never scanned from camera images by OCR.
 */
data class AddEditCardUiState(
    val cardId: Long = 0L,
    val nickname: String = "",
    val bankName: String = "",
    val variantName: String = "",
    val network: CardNetwork = CardNetwork.VISA,
    val cardholderName: String = "",
    val cardNumber: String = "", // Digits only
    val cvv: String = "", // Optional 3–4 digits, encrypted locally
    val expiryMonthYear: String = "", // MMYY digits
    val statementDay: String = "1",
    val graceDaysAfterStatement: String = "20",
    val autoCalcDueDate: Boolean = true,
    val dueDay: String = "21",
    val creditLimit: String = "",
    val billedBalance: String = "0",
    val unbilledBalance: String = "0",
    val isLifetimeFree: Boolean = false,
    val annualFee: String = "0",
    val annualFeeDateText: String = "", // YYYY-MM-DD optional
    val feeWaiverTarget: String = "0",
    val annualSpendProgress: String = "0",
    val colorPreset: CardColorPreset = CardColorPreset.HDFC_BLUE,
    val loungeAccessNotes: String = "",
    val benefitsNotes: String = "",
    val rewardMilestones: String = "",
    val customerCareNumber: String = "",
    val bestCategory: String = "General",
    val rewardPoints: String = "0",
    val pointValueInr: String = "0.25",
    val rewardExpiryDateText: String = "",
    val domesticLoungeTotal: String = "0",
    val intlLoungeTotal: String = "0",
    val loungeResetPeriod: String = "Quarterly",
    val forexMarkupPercent: String = "3.5",
    val monthlySpendCap: String = "0",
    val annualCashbackEarned: String = "0",
    val domesticLoungeValueInr: String = "1000",
    val intlLoungeValueInr: String = "2500",
    val luhnWarning: Boolean = false,
    val errorMessage: String? = null,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false
) {
    val isEditing: Boolean get() = cardId > 0L

    val previewLastFour: String
        get() = cardNumber.filter(Char::isDigit).takeLast(4).padStart(4, '•')

    val previewExpiry: String
        get() = when (expiryMonthYear.length) {
            0 -> "MM/YY"
            1, 2 -> expiryMonthYear
            else -> "${expiryMonthYear.take(2)}/${expiryMonthYear.drop(2)}"
        }

    val computedNextDueDate: LocalDate
        get() {
            val sDay = statementDay.toIntOrNull()?.coerceIn(1, 31) ?: 1
            val gDays = graceDaysAfterStatement.toIntOrNull()?.coerceIn(1, 60) ?: 20
            return if (autoCalcDueDate) {
                BillingCycleCalculator.computeDueDateFromStatement(sDay, gDays)
            } else {
                BillingCycleCalculator.computeUpcomingDueDate(dueDay.toIntOrNull()?.coerceIn(1, 31) ?: 20)
            }
        }

    val daysUntilNextDue: Long
        get() = BillingCycleCalculator.daysUntil(computedNextDueDate)

    val interestFreeDaysIfSpentToday: Long
        get() {
            val sDay = statementDay.toIntOrNull()?.coerceIn(1, 31) ?: 1
            val gDays = graceDaysAfterStatement.toIntOrNull()?.coerceIn(1, 60) ?: 20
            return BillingCycleCalculator.interestFreeDaysIfSpentToday(sDay, gDays)
        }
}

class AddEditCardViewModel(
    private val repository: CardRepository,
    cardId: Long?
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddEditCardUiState())
    val uiState: StateFlow<AddEditCardUiState> = _uiState.asStateFlow()

    val savedBanks: StateFlow<List<BankProfile>> = repository.observeBanksWithVariants()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    init {
        viewModelScope.launch {
            repository.ensureDefaultBanksSeeded()
        }

        if (cardId != null && cardId > 0L) {
            viewModelScope.launch {
                val card = repository.getCardById(cardId) ?: return@launch
                _uiState.value = AddEditCardUiState(
                    cardId = card.id,
                    nickname = card.nickname,
                    bankName = card.bankName,
                    variantName = card.variantName,
                    network = card.network,
                    cardholderName = card.cardholderName,
                    cardNumber = card.cardNumber,
                    cvv = card.cvv,
                    expiryMonthYear = "%02d%02d".format(card.expiryMonth, card.expiryYear % 100),
                    statementDay = card.statementDay.toString(),
                    graceDaysAfterStatement = card.graceDaysAfterStatement.toString(),
                    autoCalcDueDate = card.autoCalcDueDate,
                    dueDay = card.dueDay.toString(),
                    creditLimit = stripZeroDecimal(card.creditLimit),
                    billedBalance = stripZeroDecimal(card.billedBalance),
                    unbilledBalance = stripZeroDecimal(card.unbilledBalance),
                    isLifetimeFree = card.isLifetimeFree,
                    annualFee = stripZeroDecimal(card.annualFee),
                    annualFeeDateText = card.annualFeeDate?.format(DateTimeFormatter.ISO_LOCAL_DATE).orEmpty(),
                    feeWaiverTarget = stripZeroDecimal(card.feeWaiverTarget),
                    annualSpendProgress = stripZeroDecimal(card.annualSpendProgress),
                    colorPreset = card.colorPreset,
                    loungeAccessNotes = card.loungeAccessNotes,
                    benefitsNotes = card.benefitsNotes,
                    rewardMilestones = card.rewardMilestones,
                    customerCareNumber = card.customerCareNumber,
                    bestCategory = card.bestCategory,
                    rewardPoints = card.rewardPoints.toString(),
                    pointValueInr = card.pointValueInr.toString(),
                    rewardExpiryDateText = card.rewardExpiryDate?.format(DateTimeFormatter.ISO_LOCAL_DATE).orEmpty(),
                    domesticLoungeTotal = card.domesticLoungeTotal.toString(),
                    intlLoungeTotal = card.intlLoungeTotal.toString(),
                    loungeResetPeriod = card.loungeResetPeriod,
                    forexMarkupPercent = card.forexMarkupPercent.toString(),
                    monthlySpendCap = stripZeroDecimal(card.monthlySpendCap),
                    annualCashbackEarned = stripZeroDecimal(card.annualCashbackEarned),
                    domesticLoungeValueInr = stripZeroDecimal(card.domesticLoungeValueInr),
                    intlLoungeValueInr = stripZeroDecimal(card.intlLoungeValueInr)
                )
            }
        }
    }

    fun selectSavedBank(bank: BankProfile) {
        _uiState.update { current ->
            val sDay = current.statementDay.toIntOrNull()?.coerceIn(1, 31) ?: 1
            val suggestedDue = BillingCycleCalculator.suggestedDueDay(sDay, bank.defaultGraceDays)
            current.copy(
                bankName = bank.name,
                variantName = "",
                graceDaysAfterStatement = bank.defaultGraceDays.toString(),
                dueDay = if (current.autoCalcDueDate) suggestedDue.toString() else current.dueDay,
                colorPreset = bank.colorPreset,
                customerCareNumber = current.customerCareNumber.ifBlank { bank.customerCareNumber },
                errorMessage = null
            )
        }
    }

    fun selectSavedVariant(variant: BankCardVariant) {
        _uiState.update { current ->
            current.copy(
                variantName = variant.variantName,
                nickname = current.nickname.ifBlank { variant.variantName },
                network = variant.defaultNetwork,
                isLifetimeFree = variant.defaultIsLifetimeFree,
                annualFee = if (variant.defaultIsLifetimeFree) "0" else stripZeroDecimal(variant.defaultAnnualFee),
                feeWaiverTarget = if (variant.defaultIsLifetimeFree) "0" else stripZeroDecimal(variant.defaultWaiverTarget),
                errorMessage = null
            )
        }
    }

    fun applyScannedResult(cardNumber: String?, expiryMonth: Int?, expiryYear: Int?) {
        _uiState.update { current ->
            val digits = cardNumber?.filter(Char::isDigit) ?: current.cardNumber
            val detectedNetwork = if (!cardNumber.isNullOrBlank()) {
                CardNetwork.detectFromNumber(digits)
            } else {
                current.network
            }
            val mmYy = if (expiryMonth != null && expiryYear != null) {
                "%02d%02d".format(expiryMonth.coerceIn(1, 12), expiryYear % 100)
            } else {
                current.expiryMonthYear
            }
            current.copy(
                cardNumber = digits,
                network = detectedNetwork,
                expiryMonthYear = mmYy,
                luhnWarning = digits.length >= 13 && !CardTextParser.passesLuhnCheck(digits),
                errorMessage = null
            )
        }
    }

    fun updateNickname(value: String) = _uiState.update { it.copy(nickname = value, errorMessage = null) }
    fun updateBankName(value: String) = _uiState.update { it.copy(bankName = value, errorMessage = null) }
    fun updateVariantName(value: String) = _uiState.update { it.copy(variantName = value) }
    fun updateNetwork(network: CardNetwork) = _uiState.update { it.copy(network = network) }
    fun updateCardholderName(value: String) = _uiState.update { it.copy(cardholderName = value) }

    fun updateCardNumber(raw: String) {
        val digits = raw.filter(Char::isDigit).take(19)
        val detected = if (digits.isNotEmpty()) CardNetwork.detectFromNumber(digits) else _uiState.value.network
        val invalidChecksum = digits.length >= 13 && !CardTextParser.passesLuhnCheck(digits)
        _uiState.update {
            it.copy(
                cardNumber = digits,
                network = if (digits.length >= 2) detected else it.network,
                luhnWarning = invalidChecksum,
                errorMessage = null
            )
        }
    }

    fun updateCvv(raw: String) {
        _uiState.update { it.copy(cvv = raw.filter(Char::isDigit).take(4), errorMessage = null) }
    }

    fun updateExpiry(raw: String) {
        val digits = raw.filter(Char::isDigit).take(4)
        _uiState.update { it.copy(expiryMonthYear = digits, errorMessage = null) }
    }

    fun updateStatementDay(raw: String) {
        val cleaned = raw.filter(Char::isDigit).take(2)
        _uiState.update { state ->
            val sDay = cleaned.toIntOrNull()?.coerceIn(1, 31) ?: 1
            val gDays = state.graceDaysAfterStatement.toIntOrNull()?.coerceIn(1, 60) ?: 20
            val due = BillingCycleCalculator.suggestedDueDay(sDay, gDays)
            state.copy(
                statementDay = cleaned,
                dueDay = if (state.autoCalcDueDate) due.toString() else state.dueDay
            )
        }
    }

    fun updateGraceDays(raw: String) {
        val cleaned = raw.filter(Char::isDigit).take(2)
        _uiState.update { state ->
            val sDay = state.statementDay.toIntOrNull()?.coerceIn(1, 31) ?: 1
            val gDays = cleaned.toIntOrNull()?.coerceIn(1, 60) ?: 20
            val due = BillingCycleCalculator.suggestedDueDay(sDay, gDays)
            state.copy(
                graceDaysAfterStatement = cleaned,
                dueDay = if (state.autoCalcDueDate) due.toString() else state.dueDay
            )
        }
    }

    fun updateAutoCalcDueDate(enabled: Boolean) {
        _uiState.update { state ->
            val sDay = state.statementDay.toIntOrNull()?.coerceIn(1, 31) ?: 1
            val gDays = state.graceDaysAfterStatement.toIntOrNull()?.coerceIn(1, 60) ?: 20
            state.copy(
                autoCalcDueDate = enabled,
                dueDay = if (enabled) BillingCycleCalculator.suggestedDueDay(sDay, gDays).toString() else state.dueDay
            )
        }
    }

    fun updateDueDay(raw: String) = _uiState.update { it.copy(dueDay = raw.filter(Char::isDigit).take(2)) }
    fun updateCreditLimit(raw: String) = _uiState.update { it.copy(creditLimit = raw.filter { c -> c.isDigit() || c == '.' }) }
    fun updateBilledBalance(raw: String) = _uiState.update { it.copy(billedBalance = raw.filter { c -> c.isDigit() || c == '.' }) }
    fun updateUnbilledBalance(raw: String) = _uiState.update { it.copy(unbilledBalance = raw.filter { c -> c.isDigit() || c == '.' }) }
    fun updateIsLifetimeFree(ltf: Boolean) = _uiState.update { it.copy(isLifetimeFree = ltf, errorMessage = null) }
    fun updateAnnualFee(raw: String) = _uiState.update { it.copy(annualFee = raw.filter { c -> c.isDigit() || c == '.' }) }
    fun updateAnnualFeeDateText(raw: String) = _uiState.update { it.copy(annualFeeDateText = raw, errorMessage = null) }
    fun updateFeeWaiverTarget(raw: String) = _uiState.update { it.copy(feeWaiverTarget = raw.filter { c -> c.isDigit() || c == '.' }) }
    fun updateAnnualSpendProgress(raw: String) = _uiState.update { it.copy(annualSpendProgress = raw.filter { c -> c.isDigit() || c == '.' }) }
    fun updateColorPreset(preset: CardColorPreset) = _uiState.update { it.copy(colorPreset = preset) }
    fun updateLoungeNotes(value: String) = _uiState.update { it.copy(loungeAccessNotes = value) }
    fun updateBenefitsNotes(value: String) = _uiState.update { it.copy(benefitsNotes = value) }
    fun updateRewardMilestones(value: String) = _uiState.update { it.copy(rewardMilestones = value) }
    fun updateCustomerCare(value: String) = _uiState.update { it.copy(customerCareNumber = value) }
    fun updateBestCategory(value: String) = _uiState.update { it.copy(bestCategory = value) }
    fun updateRewardPoints(raw: String) = _uiState.update { it.copy(rewardPoints = raw.filter(Char::isDigit)) }
    fun updatePointValueInr(raw: String) = _uiState.update { it.copy(pointValueInr = raw.filter { c -> c.isDigit() || c == '.' }) }
    fun updateRewardExpiryDate(raw: String) = _uiState.update { it.copy(rewardExpiryDateText = raw) }
    fun updateDomesticLoungeTotal(raw: String) = _uiState.update { it.copy(domesticLoungeTotal = raw.filter(Char::isDigit).take(2)) }
    fun updateIntlLoungeTotal(raw: String) = _uiState.update { it.copy(intlLoungeTotal = raw.filter(Char::isDigit).take(2)) }
    fun updateLoungeResetPeriod(value: String) = _uiState.update { it.copy(loungeResetPeriod = value) }
    fun updateForexMarkup(raw: String) = _uiState.update { it.copy(forexMarkupPercent = raw.filter { c -> c.isDigit() || c == '.' }) }
    fun updateMonthlySpendCap(raw: String) = _uiState.update { it.copy(monthlySpendCap = raw.filter { c -> c.isDigit() || c == '.' }) }
    fun updateAnnualCashbackEarned(raw: String) = _uiState.update { it.copy(annualCashbackEarned = raw.filter { c -> c.isDigit() || c == '.' }) }
    fun updateDomesticLoungeValue(raw: String) = _uiState.update { it.copy(domesticLoungeValueInr = raw.filter { c -> c.isDigit() || c == '.' }) }
    fun updateIntlLoungeValue(raw: String) = _uiState.update { it.copy(intlLoungeValueInr = raw.filter { c -> c.isDigit() || c == '.' }) }

    fun saveCard() {
        val state = _uiState.value
        val nickname = state.nickname.trim()
        val bankName = state.bankName.trim()
        val variantName = state.variantName.trim()
        val digits = state.cardNumber.filter(Char::isDigit)

        if (bankName.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Please select or enter a bank name.") }
            return
        }
        if (nickname.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Please enter a card nickname.") }
            return
        }
        if (digits.length < 13) {
            _uiState.update { it.copy(errorMessage = "Enter a valid card number (13–19 digits).") }
            return
        }
        if (state.expiryMonthYear.length != 4) {
            _uiState.update { it.copy(errorMessage = "Enter expiry date as MM/YY.") }
            return
        }

        val month = state.expiryMonthYear.take(2).toIntOrNull() ?: 0
        val yearShort = state.expiryMonthYear.drop(2).toIntOrNull() ?: -1
        if (month !in 1..12 || yearShort < 0) {
            _uiState.update { it.copy(errorMessage = "Invalid expiry month or year.") }
            return
        }

        val statementDay = state.statementDay.toIntOrNull()?.coerceIn(1, 31) ?: 1
        val graceDays = state.graceDaysAfterStatement.toIntOrNull()?.coerceIn(1, 60) ?: 20
        val computedDueDate = if (state.autoCalcDueDate) {
            BillingCycleCalculator.computeDueDateFromStatement(statementDay, graceDays)
        } else {
            BillingCycleCalculator.computeUpcomingDueDate(state.dueDay.toIntOrNull()?.coerceIn(1, 31) ?: 20)
        }
        val effectiveDueDay = if (state.autoCalcDueDate) computedDueDate.dayOfMonth else (state.dueDay.toIntOrNull()?.coerceIn(1, 31) ?: 20)

        val limit = state.creditLimit.toDoubleOrNull() ?: 0.0
        if (limit <= 0.0) {
            _uiState.update { it.copy(errorMessage = "Please enter a positive credit limit.") }
            return
        }

        val feeDate: LocalDate? = if (state.isLifetimeFree) {
            null
        } else {
            state.annualFeeDateText.trim().takeIf { it.isNotEmpty() }?.let { raw ->
                runCatching { LocalDate.parse(raw, DateTimeFormatter.ISO_LOCAL_DATE) }.getOrElse {
                    _uiState.update { it.copy(errorMessage = "Annual fee date must use YYYY-MM-DD format.") }
                    return
                }
            }
        }

        if (state.cvv.isNotEmpty() && state.cvv.length !in 3..4) {
            _uiState.update { it.copy(errorMessage = "Optional CVV must be 3 or 4 digits (or leave blank).") }
            return
        }

        _uiState.update { it.copy(isSaving = true, errorMessage = null) }

        viewModelScope.launch {
            val existing = if (state.isEditing) repository.getCardById(state.cardId) else null

            // Automatically save custom bank + variant into the reusable saved master list!
            val bankId = repository.saveBank(
                BankProfile(
                    id = savedBanks.value.firstOrNull { it.name.equals(bankName, ignoreCase = true) }?.id ?: 0L,
                    name = bankName,
                    defaultGraceDays = graceDays,
                    colorPreset = state.colorPreset,
                    customerCareNumber = state.customerCareNumber
                )
            )
            if (bankId > 0L && variantName.isNotEmpty()) {
                repository.saveVariant(
                    BankCardVariant(
                        bankId = bankId,
                        variantName = variantName,
                        defaultNetwork = state.network,
                        defaultIsLifetimeFree = state.isLifetimeFree,
                        defaultAnnualFee = state.annualFee.toDoubleOrNull() ?: 0.0,
                        defaultWaiverTarget = state.feeWaiverTarget.toDoubleOrNull() ?: 0.0
                    )
                )
            }

            val card = CreditCard(
                id = state.cardId,
                nickname = nickname,
                bankName = bankName,
                variantName = variantName,
                network = state.network,
                cardholderName = state.cardholderName.trim(),
                cardNumber = digits,
                lastFour = digits.takeLast(4),
                cvv = state.cvv.filter(Char::isDigit).take(4),
                expiryMonth = month,
                expiryYear = 2000 + yearShort,
                statementDay = statementDay,
                graceDaysAfterStatement = graceDays,
                autoCalcDueDate = state.autoCalcDueDate,
                dueDay = effectiveDueDay,
                nextDueDate = if (existing != null && !state.autoCalcDueDate && existing.dueDay == effectiveDueDay) {
                    existing.nextDueDate
                } else {
                    computedDueDate
                },
                lastPaidDate = existing?.lastPaidDate,
                previousDueDate = existing?.previousDueDate,
                previousBilledBalance = existing?.previousBilledBalance,
                creditLimit = limit,
                billedBalance = state.billedBalance.toDoubleOrNull() ?: 0.0,
                unbilledBalance = state.unbilledBalance.toDoubleOrNull() ?: 0.0,
                isLifetimeFree = state.isLifetimeFree,
                annualFee = if (state.isLifetimeFree) 0.0 else (state.annualFee.toDoubleOrNull() ?: 0.0),
                annualFeeDate = feeDate,
                feeWaiverTarget = if (state.isLifetimeFree) 0.0 else (state.feeWaiverTarget.toDoubleOrNull() ?: 0.0),
                annualSpendProgress = if (state.isLifetimeFree) 0.0 else (state.annualSpendProgress.toDoubleOrNull() ?: 0.0),
                isActive = existing?.isActive ?: true,
                colorPreset = state.colorPreset,
                loungeAccessNotes = state.loungeAccessNotes,
                benefitsNotes = state.benefitsNotes,
                rewardMilestones = state.rewardMilestones,
                customerCareNumber = state.customerCareNumber,
                bestCategory = state.bestCategory,
                rewardPoints = state.rewardPoints.toLongOrNull() ?: 0L,
                pointValueInr = state.pointValueInr.toDoubleOrNull() ?: 0.25,
                rewardExpiryDate = state.rewardExpiryDateText.trim().takeIf { it.isNotEmpty() }?.let {
                    runCatching { LocalDate.parse(it, DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull()
                },
                domesticLoungeTotal = state.domesticLoungeTotal.toIntOrNull() ?: 0,
                domesticLoungeUsed = existing?.domesticLoungeUsed ?: 0,
                intlLoungeTotal = state.intlLoungeTotal.toIntOrNull() ?: 0,
                intlLoungeUsed = existing?.intlLoungeUsed ?: 0,
                loungeResetPeriod = state.loungeResetPeriod,
                forexMarkupPercent = state.forexMarkupPercent.toDoubleOrNull()?.coerceIn(0.0, 10.0) ?: 3.5,
                monthlySpendCap = state.monthlySpendCap.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                currentMonthSpend = existing?.currentMonthSpend ?: 0.0,
                spendCapYearMonth = existing?.spendCapYearMonth.orEmpty(),
                annualCashbackEarned = state.annualCashbackEarned.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                domesticLoungeValueInr = state.domesticLoungeValueInr.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 1000.0,
                intlLoungeValueInr = state.intlLoungeValueInr.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 2500.0
            )

            repository.saveCard(card)
            _uiState.update { it.copy(isSaving = false, isSaved = true) }
        }
    }

    private fun stripZeroDecimal(value: Double): String {
        return if (value == value.toLong().toDouble()) {
            value.toLong().toString()
        } else {
            value.toString()
        }
    }

    class Factory(
        private val repository: CardRepository,
        private val cardId: Long?
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AddEditCardViewModel(repository, cardId) as T
        }
    }
}

package com.cardnest.vault.data.repository

import com.cardnest.vault.data.dao.BankDao
import com.cardnest.vault.data.dao.BankWithVariantsRelation
import com.cardnest.vault.data.dao.CreditCardDao
import com.cardnest.vault.data.dao.EmiReminderDao
import com.cardnest.vault.data.dao.LoanDao
import com.cardnest.vault.data.dao.PaymentHistoryDao
import com.cardnest.vault.data.dao.SubscriptionDao
import com.cardnest.vault.data.entity.BankEntity
import com.cardnest.vault.data.entity.BankVariantEntity
import com.cardnest.vault.data.entity.CreditCardEntity
import com.cardnest.vault.data.entity.EmiReminderEntity
import com.cardnest.vault.data.entity.LoanEntity
import com.cardnest.vault.data.entity.PaymentHistoryEntity
import com.cardnest.vault.data.entity.SubscriptionEntity
import com.cardnest.vault.domain.model.BankCardVariant
import com.cardnest.vault.domain.model.BankProfile
import com.cardnest.vault.domain.model.BillingCycleCalculator
import com.cardnest.vault.domain.model.CardColorPreset
import com.cardnest.vault.domain.model.CardNetwork
import com.cardnest.vault.domain.model.CreditCard
import com.cardnest.vault.domain.model.EmiReminder
import com.cardnest.vault.domain.model.FinanceCalculators
import com.cardnest.vault.domain.model.Loan
import com.cardnest.vault.domain.model.LoanType
import com.cardnest.vault.domain.model.PaymentItemType
import com.cardnest.vault.domain.model.PaymentRecord
import com.cardnest.vault.domain.model.Subscription
import com.cardnest.vault.domain.model.SubscriptionCycle
import com.cardnest.vault.domain.repository.CardRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.YearMonth

class CardRepositoryImpl(
    private val cardDao: CreditCardDao,
    private val emiDao: EmiReminderDao,
    private val bankDao: BankDao,
    private val loanDao: LoanDao,
    private val historyDao: PaymentHistoryDao,
    private val subscriptionDao: SubscriptionDao
) : CardRepository {

    override fun observeAllCards(): Flow<List<CreditCard>> {
        return cardDao.observeAllCards().map { list -> list.map { it.toDomain() } }
    }

    override suspend fun getAllCardsOnce(): List<CreditCard> {
        return cardDao.getAllCardsOnce().map { it.toDomain() }
    }

    override fun observeCardById(cardId: Long): Flow<CreditCard?> {
        return cardDao.observeCardById(cardId).map { it?.toDomain() }
    }

    override suspend fun getCardById(cardId: Long): CreditCard? {
        return cardDao.getCardById(cardId)?.toDomain()
    }

    override suspend fun saveCard(card: CreditCard): Long {
        val sanitizedDigits = card.cardNumber.filter(Char::isDigit)
        val sanitizedCvv = card.cvv.filter(Char::isDigit).take(4)
        val lastFour = sanitizedDigits.takeLast(4).padStart(4, '0')
        val effectiveDueDate = if (card.autoCalcDueDate) {
            BillingCycleCalculator.computeDueDateFromStatement(
                statementDay = card.statementDay,
                graceDaysAfterStatement = card.graceDaysAfterStatement
            )
        } else {
            card.nextDueDate
        }
        val entity = card.copy(
            cardNumber = sanitizedDigits,
            cvv = sanitizedCvv,
            lastFour = lastFour,
            dueDay = if (card.autoCalcDueDate) effectiveDueDate.dayOfMonth else card.dueDay,
            nextDueDate = effectiveDueDate,
            annualFee = if (card.isLifetimeFree) 0.0 else card.annualFee,
            annualFeeDate = if (card.isLifetimeFree) null else card.annualFeeDate,
            feeWaiverTarget = if (card.isLifetimeFree) 0.0 else card.feeWaiverTarget
        ).toEntity()
        return if (entity.id == 0L) {
            cardDao.insertCard(entity)
        } else {
            cardDao.updateCard(entity)
            entity.id
        }
    }

    override suspend fun deleteCard(cardId: Long) {
        cardDao.deleteCardById(cardId)
    }

    override suspend fun updateBalances(
        cardId: Long,
        billedBalance: Double,
        unbilledBalance: Double
    ) {
        cardDao.updateBalances(
            cardId = cardId,
            billedBalance = billedBalance.coerceAtLeast(0.0),
            unbilledBalance = unbilledBalance.coerceAtLeast(0.0)
        )
    }

    override suspend fun updateAnnualSpendProgress(cardId: Long, annualSpend: Double) {
        cardDao.updateAnnualSpendProgress(
            cardId = cardId,
            annualSpend = annualSpend.coerceAtLeast(0.0)
        )
    }

    override suspend fun updateMonthlySpend(cardId: Long, monthSpend: Double, yearMonth: String) {
        cardDao.updateMonthlySpend(
            cardId = cardId,
            monthSpend = monthSpend.coerceAtLeast(0.0),
            yearMonth = yearMonth
        )
    }

    override suspend fun updateAnnualCashback(cardId: Long, cashback: Double) {
        cardDao.updateAnnualCashback(
            cardId = cardId,
            cashback = cashback.coerceAtLeast(0.0)
        )
    }

    override suspend fun updateLoungeUsed(cardId: Long, domesticUsed: Int, intlUsed: Int) {
        cardDao.updateLoungeUsed(
            cardId = cardId,
            domesticUsed = domesticUsed.coerceAtLeast(0),
            intlUsed = intlUsed.coerceAtLeast(0)
        )
    }

    override suspend fun updateRewardPoints(cardId: Long, points: Long) {
        cardDao.updateRewardPoints(
            cardId = cardId,
            points = points.coerceAtLeast(0L)
        )
    }

    override suspend fun markBillPaidAndAdvanceCycle(cardId: Long): CreditCard? {
        val existing = cardDao.getCardById(cardId) ?: return null
        val today = LocalDate.now()
        val currentDue = LocalDate.ofEpochDay(existing.nextDueEpochDay)
        val baseDate = if (currentDue.isBefore(today)) today else currentDue
        val advancedDue = if (existing.autoCalcDueDate) {
            BillingCycleCalculator.computeDueDateFromStatement(
                statementDay = existing.statementDay,
                graceDaysAfterStatement = existing.graceDaysAfterStatement,
                fromDate = baseDate.plusDays(1)
            )
        } else {
            BillingCycleCalculator.advanceToNextCycle(baseDate, existing.dueDay)
        }

        cardDao.markBillPaidAndAdvanceCycle(
            cardId = cardId,
            nextDueEpochDay = advancedDue.toEpochDay(),
            paidEpochDay = today.toEpochDay()
        )
        historyDao.insert(
            PaymentHistoryEntity(
                itemType = PaymentItemType.BILL.name,
                refId = cardId,
                title = existing.nickname,
                subtitle = "${existing.bankName} ••${existing.lastFour}",
                amount = existing.billedBalance,
                paidEpochDay = today.toEpochDay(),
                dueEpochDay = existing.nextDueEpochDay,
                wasOnTime = !today.isAfter(currentDue)
            )
        )
        return cardDao.getCardById(cardId)?.toDomain()
    }

    override suspend fun revertBillToUnpaid(cardId: Long): CreditCard? {
        val existing = cardDao.getCardById(cardId) ?: return null
        val currentDue = LocalDate.ofEpochDay(existing.nextDueEpochDay)
        val recordedPrevDue = existing.previousDueEpochDay?.let { LocalDate.ofEpochDay(it) }
        if (!BillingCycleCalculator.canStepBillUnpaid(currentDue, existing.dueDay, recordedPrevDue)) {
            return null
        }
        val targetDue = if (recordedPrevDue != null && recordedPrevDue.isBefore(currentDue)) {
            recordedPrevDue
        } else {
            BillingCycleCalculator.previousCycleDate(currentDue, existing.dueDay)
        }
        val targetBilled = existing.previousBilledBalance ?: existing.billedBalance
        cardDao.revertBillToUnpaid(
            cardId = cardId,
            restoredDueEpochDay = targetDue.toEpochDay(),
            restoredBilledBalance = targetBilled
        )
        historyDao.deleteLatestForRef(PaymentItemType.BILL.name, cardId)
        return cardDao.getCardById(cardId)?.toDomain()
    }

    override suspend fun markBillCompletelyUnpaid(
        cardId: Long,
        dueDate: LocalDate,
        billedBalance: Double
    ): CreditCard? {
        cardDao.getCardById(cardId) ?: return null
        cardDao.revertBillToUnpaid(
            cardId = cardId,
            restoredDueEpochDay = dueDate.toEpochDay(),
            restoredBilledBalance = billedBalance.coerceAtLeast(0.0)
        )
        historyDao.deleteAllForRef(PaymentItemType.BILL.name, cardId)
        return cardDao.getCardById(cardId)?.toDomain()
    }

    override fun observeEmisForCard(cardId: Long): Flow<List<EmiReminder>> {
        return emiDao.observeEmisForCard(cardId).map { list -> list.map { it.toDomain() } }
    }

    override fun observeAllActiveEmis(): Flow<List<EmiReminder>> {
        return emiDao.observeAllActiveEmis().map { list -> list.map { it.toDomain() } }
    }

    override fun observeAllEmis(): Flow<List<EmiReminder>> {
        return emiDao.observeAllEmis().map { list -> list.map { it.toDomain() } }
    }

    override suspend fun getAllActiveEmisOnce(): List<EmiReminder> {
        return emiDao.getAllActiveEmisOnce().map { it.toDomain() }
    }

    override suspend fun saveEmi(emi: EmiReminder): Long {
        val entity = emi.toEntity()
        return if (entity.id == 0L) {
            emiDao.insertEmi(entity)
        } else {
            emiDao.updateEmi(entity)
            entity.id
        }
    }

    override suspend fun deleteEmi(emiId: Long) {
        emiDao.deleteEmiById(emiId)
        historyDao.deleteAllForRef(PaymentItemType.EMI.name, emiId)
    }

    override suspend fun markEmiPaid(emiId: Long) {
        val existing = emiDao.getEmiById(emiId)
        emiDao.markEmiPaid(emiId, YearMonth.now().toString())
        if (existing != null) {
            historyDao.insert(
                PaymentHistoryEntity(
                    itemType = PaymentItemType.EMI.name,
                    refId = emiId,
                    title = existing.name,
                    subtitle = "Card EMI",
                    amount = existing.monthlyAmount,
                    paidEpochDay = LocalDate.now().toEpochDay(),
                    dueEpochDay = null,
                    wasOnTime = true
                )
            )
        }
    }

    override suspend fun revertEmiUnpaid(emiId: Long) {
        emiDao.revertEmiUnpaid(emiId)
        historyDao.deleteLatestForRef(PaymentItemType.EMI.name, emiId)
    }

    override suspend fun resetEmiCompletelyUnpaid(emiId: Long) {
        emiDao.resetEmiCompletelyUnpaid(emiId)
        historyDao.deleteAllForRef(PaymentItemType.EMI.name, emiId)
    }

    override suspend fun toggleEmiInstallment(emiId: Long, installmentNumber: Int) {
        val existing = emiDao.getEmiById(emiId) ?: return
        val total = maxOf(1, existing.totalMonths, existing.paidMonths + existing.remainingMonths)
        if (installmentNumber !in 1..total) return

        val currentSet = FinanceCalculators.parsePaidInstallmentsCsv(existing.paidInstallmentsCsv).ifEmpty {
            (1..existing.paidMonths.coerceIn(0, total)).toSet()
        }.toMutableSet()

        val wasPaid = currentSet.contains(installmentNumber)
        if (wasPaid) {
            currentSet.remove(installmentNumber)
        } else {
            currentSet.add(installmentNumber)
        }
        val paidCount = currentSet.size.coerceIn(0, total)
        val remaining = (total - paidCount).coerceAtLeast(0)
        val ym = YearMonth.now().toString()
        emiDao.updateInstallmentState(
            emiId = emiId,
            paidMonths = paidCount,
            remainingMonths = remaining,
            paidCsv = FinanceCalculators.formatPaidInstallmentsCsv(currentSet),
            lastPaidYm = if (!wasPaid) ym else existing.lastPaidYearMonth
        )
        if (!wasPaid) {
            historyDao.insert(
                PaymentHistoryEntity(
                    itemType = PaymentItemType.EMI.name,
                    refId = emiId,
                    title = "${existing.name} (#$installmentNumber/$total)",
                    subtitle = "Card EMI",
                    amount = existing.monthlyAmount,
                    paidEpochDay = LocalDate.now().toEpochDay(),
                    dueEpochDay = null,
                    wasOnTime = true
                )
            )
        }
    }

    // ---- Saved Banks & Card Variants Master List ----

    override suspend fun ensureDefaultBanksSeeded() {
        if (bankDao.getBankCount() > 0) return

        val defaults = listOf(
            SeedBank(
                name = "HDFC Bank",
                graceDays = 20,
                colorKey = CardColorPreset.HDFC_BLUE.key,
                careNumber = "1800 1600",
                variants = listOf(
                    SeedVariant("Infinia Metal", CardNetwork.VISA, false, 12500.0, 1000000.0),
                    SeedVariant("Regalia Gold", CardNetwork.VISA, false, 2500.0, 400000.0),
                    SeedVariant("Millennia", CardNetwork.VISA, false, 1000.0, 100000.0),
                    SeedVariant("Tata Neu Infinity", CardNetwork.RUPAY, false, 1499.0, 300000.0),
                    SeedVariant("MoneyBack+", CardNetwork.VISA, false, 500.0, 50000.0)
                )
            ),
            SeedBank(
                name = "SBI Card",
                graceDays = 20,
                colorKey = CardColorPreset.SBI_CRIMSON.key,
                careNumber = "1860 180 1290",
                variants = listOf(
                    SeedVariant("Cashback SBI", CardNetwork.VISA, false, 999.0, 200000.0),
                    SeedVariant("SimplyCLICK", CardNetwork.VISA, false, 499.0, 100000.0),
                    SeedVariant("SimplySAVE", CardNetwork.RUPAY, false, 499.0, 100000.0),
                    SeedVariant("SBI Prime", CardNetwork.VISA, false, 2999.0, 300000.0),
                    SeedVariant("SBI Elite", CardNetwork.MASTERCARD, false, 4999.0, 1000000.0)
                )
            ),
            SeedBank(
                name = "ICICI Bank",
                graceDays = 18,
                colorKey = CardColorPreset.ICICI_CORAL.key,
                careNumber = "1800 1080",
                variants = listOf(
                    SeedVariant("Amazon Pay ICICI", CardNetwork.VISA, true, 0.0, 0.0),
                    SeedVariant("Coral", CardNetwork.RUPAY, false, 500.0, 150000.0),
                    SeedVariant("Rubyx", CardNetwork.MASTERCARD, false, 2000.0, 300000.0),
                    SeedVariant("Sapphiro", CardNetwork.MASTERCARD, false, 3500.0, 600000.0),
                    SeedVariant("Emeralde Private", CardNetwork.VISA, false, 12499.0, 1000000.0)
                )
            ),
            SeedBank(
                name = "Axis Bank",
                graceDays = 20,
                colorKey = CardColorPreset.AXIS_BURGUNDY.key,
                careNumber = "1860 419 5555",
                variants = listOf(
                    SeedVariant("Axis Ace", CardNetwork.VISA, false, 499.0, 200000.0),
                    SeedVariant("Flipkart Axis", CardNetwork.VISA, false, 500.0, 350000.0),
                    SeedVariant("Airtel Axis", CardNetwork.MASTERCARD, false, 500.0, 200000.0),
                    SeedVariant("Axis Atlas", CardNetwork.VISA, false, 5000.0, 0.0),
                    SeedVariant("Axis Neo", CardNetwork.MASTERCARD, true, 0.0, 0.0)
                )
            ),
            SeedBank(
                name = "Kotak Mahindra",
                graceDays = 18,
                colorKey = CardColorPreset.KOTAK_RED.key,
                careNumber = "1860 266 2666",
                variants = listOf(
                    SeedVariant("League Platinum", CardNetwork.VISA, true, 0.0, 0.0),
                    SeedVariant("Zen Signature", CardNetwork.VISA, false, 1500.0, 150000.0),
                    SeedVariant("811 #DreamDifferent", CardNetwork.VISA, true, 0.0, 0.0),
                    SeedVariant("Myntra Kotak", CardNetwork.MASTERCARD, false, 500.0, 200000.0)
                )
            ),
            SeedBank(
                name = "IDFC FIRST Bank",
                graceDays = 18,
                colorKey = CardColorPreset.EMERALD_TEAL.key,
                careNumber = "1800 10888",
                variants = listOf(
                    SeedVariant("FIRST Classic", CardNetwork.VISA, true, 0.0, 0.0),
                    SeedVariant("FIRST Millennia", CardNetwork.VISA, true, 0.0, 0.0),
                    SeedVariant("FIRST Select", CardNetwork.VISA, true, 0.0, 0.0),
                    SeedVariant("FIRST Wealth", CardNetwork.VISA, true, 0.0, 0.0)
                )
            ),
            SeedBank(
                name = "IndusInd Bank",
                graceDays = 20,
                colorKey = CardColorPreset.MIDNIGHT_VAULT.key,
                careNumber = "1860 267 7777",
                variants = listOf(
                    SeedVariant("Legend", CardNetwork.VISA, true, 0.0, 0.0),
                    SeedVariant("Tiger", CardNetwork.VISA, true, 0.0, 0.0),
                    SeedVariant("EazyDiner Signature", CardNetwork.VISA, false, 1999.0, 0.0),
                    SeedVariant("Pinnacle", CardNetwork.MASTERCARD, false, 12999.0, 0.0)
                )
            ),
            SeedBank(
                name = "American Express",
                graceDays = 15,
                colorKey = CardColorPreset.AMEX_PLATINUM.key,
                careNumber = "1800 419 2122",
                variants = listOf(
                    SeedVariant("SmartEarn", CardNetwork.AMEX, false, 495.0, 40000.0),
                    SeedVariant("MRCC", CardNetwork.AMEX, false, 4500.0, 150000.0),
                    SeedVariant("Platinum Travel", CardNetwork.AMEX, false, 5000.0, 0.0),
                    SeedVariant("Gold Charge", CardNetwork.AMEX, false, 4500.0, 0.0)
                )
            )
        )

        defaults.forEach { seed ->
            val insertedId = bankDao.insertBank(
                BankEntity(
                    name = seed.name,
                    defaultGraceDays = seed.graceDays,
                    colorPresetKey = seed.colorKey,
                    customerCareNumber = seed.careNumber
                )
            )
            val bankId = if (insertedId > 0L) insertedId else bankDao.getBankByName(seed.name)?.id ?: return@forEach
            bankDao.insertVariants(
                seed.variants.map { v ->
                    BankVariantEntity(
                        bankId = bankId,
                        variantName = v.name,
                        defaultNetwork = v.network.name,
                        defaultIsLifetimeFree = v.isLtf,
                        defaultAnnualFee = v.annualFee,
                        defaultWaiverTarget = v.waiverTarget
                    )
                }
            )
        }
    }

    override fun observeBanksWithVariants(): Flow<List<BankProfile>> {
        return bankDao.observeBanksWithVariants().map { list -> list.map { it.toDomain() } }
    }

    override suspend fun getBanksWithVariantsOnce(): List<BankProfile> {
        return bankDao.getBanksWithVariantsOnce().map { it.toDomain() }
    }

    override suspend fun saveBank(bank: BankProfile): Long {
        val entity = BankEntity(
            id = bank.id,
            name = bank.name.trim(),
            defaultGraceDays = bank.defaultGraceDays.coerceIn(1, 60),
            colorPresetKey = bank.colorPreset.key,
            customerCareNumber = bank.customerCareNumber.trim()
        )
        return if (entity.id == 0L) {
            val inserted = bankDao.insertBank(entity)
            if (inserted > 0L) inserted else bankDao.getBankByName(entity.name)?.id ?: 0L
        } else {
            bankDao.updateBank(entity)
            entity.id
        }
    }

    override suspend fun deleteBank(bankId: Long) {
        bankDao.deleteBankById(bankId)
    }

    override suspend fun saveVariant(variant: BankCardVariant): Long {
        val entity = BankVariantEntity(
            id = variant.id,
            bankId = variant.bankId,
            variantName = variant.variantName.trim(),
            defaultNetwork = variant.defaultNetwork.name,
            defaultIsLifetimeFree = variant.defaultIsLifetimeFree,
            defaultAnnualFee = if (variant.defaultIsLifetimeFree) 0.0 else variant.defaultAnnualFee.coerceAtLeast(0.0),
            defaultWaiverTarget = if (variant.defaultIsLifetimeFree) 0.0 else variant.defaultWaiverTarget.coerceAtLeast(0.0)
        )
        return if (entity.id == 0L) {
            bankDao.insertVariant(entity)
        } else {
            bankDao.updateVariant(entity)
            entity.id
        }
    }

    override suspend fun deleteVariant(variantId: Long) {
        bankDao.deleteVariantById(variantId)
    }

    // ---- Loans ----

    override fun observeAllLoans(): Flow<List<Loan>> {
        return loanDao.observeAllLoans().map { list -> list.map { it.toDomain() } }
    }

    override suspend fun getAllActiveLoansOnce(): List<Loan> {
        return loanDao.getAllActiveLoansOnce().map { it.toDomain() }
    }

    override suspend fun saveLoan(loan: Loan): Long {
        val entity = loan.toEntity()
        return if (entity.id == 0L) {
            loanDao.insertLoan(entity)
        } else {
            loanDao.updateLoan(entity)
            entity.id
        }
    }

    override suspend fun deleteLoan(loanId: Long) {
        loanDao.deleteLoanById(loanId)
    }

    override suspend fun markLoanEmiPaid(loanId: Long) {
        val existing = loanDao.getLoanById(loanId) ?: return
        if (existing.remainingMonths <= 0) return
        val principalShare = if (existing.remainingMonths > 0) {
            existing.outstandingBalance / existing.remainingMonths.toDouble()
        } else {
            existing.monthlyEmi
        }
        loanDao.markLoanEmiPaid(
            loanId = loanId,
            paidYearMonth = YearMonth.now().toString(),
            deductedAmount = principalShare.coerceAtLeast(0.0)
        )
        historyDao.insert(
            PaymentHistoryEntity(
                itemType = PaymentItemType.LOAN.name,
                refId = loanId,
                title = existing.name,
                subtitle = existing.lenderName,
                amount = existing.monthlyEmi,
                paidEpochDay = LocalDate.now().toEpochDay(),
                dueEpochDay = null,
                wasOnTime = true
            )
        )
    }

    override suspend fun revertLoanEmiUnpaid(loanId: Long) {
        val existing = loanDao.getLoanById(loanId) ?: return
        val restoredShare = if (existing.remainingMonths < existing.totalMonths) {
            (existing.principalAmount - existing.outstandingBalance) /
                (existing.totalMonths - existing.remainingMonths).coerceAtLeast(1).toDouble()
        } else {
            0.0
        }
        loanDao.revertLoanEmiUnpaid(
            loanId = loanId,
            restoredAmount = restoredShare.coerceAtLeast(0.0)
        )
        historyDao.deleteLatestForRef(PaymentItemType.LOAN.name, loanId)
    }

    override suspend fun resetLoanCompletelyUnpaid(loanId: Long) {
        loanDao.resetLoanCompletelyUnpaid(loanId)
        historyDao.deleteAllForRef(PaymentItemType.LOAN.name, loanId)
    }

    override suspend fun toggleLoanInstallment(loanId: Long, installmentNumber: Int) {
        val existing = loanDao.getLoanById(loanId) ?: return
        val total = maxOf(1, existing.totalMonths, existing.paidMonths + existing.remainingMonths)
        if (installmentNumber !in 1..total) return

        val currentSet = FinanceCalculators.parsePaidInstallmentsCsv(existing.paidInstallmentsCsv).ifEmpty {
            (1..existing.paidMonths.coerceIn(0, total)).toSet()
        }.toMutableSet()

        val wasPaid = currentSet.contains(installmentNumber)
        if (wasPaid) {
            currentSet.remove(installmentNumber)
        } else {
            currentSet.add(installmentNumber)
        }
        val paidCount = currentSet.size.coerceIn(0, total)
        val remaining = (total - paidCount).coerceAtLeast(0)
        val schedule = FinanceCalculators.buildInstallmentSchedule(
            totalMonths = total,
            monthlyEmi = existing.monthlyEmi,
            principalAmount = existing.principalAmount,
            annualInterestRatePercent = existing.interestRatePercent,
            firstEmiDate = existing.firstEmiEpochDay?.let { LocalDate.ofEpochDay(it) },
            dueDay = existing.dueDay,
            paidSet = currentSet,
            fallbackPaidCount = paidCount
        )
        val remainingPrincipal = schedule.filterNot { it.isPaid }.sumOf { it.principalPart }
            .coerceIn(0.0, existing.principalAmount.coerceAtLeast(0.0))

        val ym = YearMonth.now().toString()
        loanDao.updateInstallmentState(
            loanId = loanId,
            paidMonths = paidCount,
            remainingMonths = remaining,
            outstandingBalance = remainingPrincipal,
            paidCsv = FinanceCalculators.formatPaidInstallmentsCsv(currentSet),
            lastPaidYm = if (!wasPaid) ym else existing.lastPaidYearMonth
        )
        if (!wasPaid) {
            historyDao.insert(
                PaymentHistoryEntity(
                    itemType = PaymentItemType.LOAN.name,
                    refId = loanId,
                    title = "${existing.name} (#$installmentNumber/$total)",
                    subtitle = existing.lenderName,
                    amount = existing.monthlyEmi,
                    paidEpochDay = LocalDate.now().toEpochDay(),
                    dueEpochDay = null,
                    wasOnTime = true
                )
            )
        }
    }

    // ---- Recurring Subscriptions ----

    override fun observeAllSubscriptions(): Flow<List<Subscription>> {
        return subscriptionDao.observeAll().map { list -> list.map { it.toDomain() } }
    }

    override suspend fun getAllActiveSubscriptionsOnce(): List<Subscription> {
        return subscriptionDao.getAllActiveOnce().map { it.toDomain() }
    }

    override suspend fun getAllSubscriptionsOnce(): List<Subscription> {
        return subscriptionDao.getAllOnce().map { it.toDomain() }
    }

    override suspend fun saveSubscription(subscription: Subscription): Long {
        val entity = subscription.toEntity()
        return if (entity.id == 0L) {
            subscriptionDao.insert(entity)
        } else {
            subscriptionDao.update(entity)
            entity.id
        }
    }

    override suspend fun deleteSubscription(subscriptionId: Long) {
        subscriptionDao.deleteById(subscriptionId)
    }

    override suspend fun markSubscriptionRenewed(subscriptionId: Long) {
        val existing = subscriptionDao.getById(subscriptionId)?.toDomain() ?: return
        val nextDate = existing.advancedRenewalDate()
        subscriptionDao.updateRenewalDate(subscriptionId, nextDate.toEpochDay())
        historyDao.insert(
            PaymentHistoryEntity(
                itemType = PaymentItemType.BILL.name,
                refId = subscriptionId,
                title = "${existing.name} (Subscription)",
                subtitle = existing.billingCycle.label,
                amount = existing.amount,
                paidEpochDay = LocalDate.now().toEpochDay(),
                dueEpochDay = existing.nextRenewalDate.toEpochDay(),
                wasOnTime = !LocalDate.now().isAfter(existing.nextRenewalDate)
            )
        )
    }

    override suspend fun setSubscriptionActive(subscriptionId: Long, active: Boolean) {
        subscriptionDao.setActive(subscriptionId, active)
    }

    // ---- Payment History ----

    override fun observePaymentHistory(): Flow<List<PaymentRecord>> {
        return historyDao.observeRecentHistory().map { list -> list.map { it.toDomain() } }
    }

    override suspend fun getAllPaymentHistoryOnce(): List<PaymentRecord> {
        return historyDao.getAllHistoryOnce().map { it.toDomain() }
    }

    override suspend fun insertPaymentRecord(record: PaymentRecord) {
        historyDao.insert(
            PaymentHistoryEntity(
                id = 0L,
                itemType = record.itemType.name,
                refId = record.refId,
                title = record.title,
                subtitle = record.subtitle,
                amount = record.amount,
                paidEpochDay = record.paidDate.toEpochDay(),
                dueEpochDay = record.dueDate?.toEpochDay(),
                wasOnTime = record.wasOnTime
            )
        )
    }

    override suspend fun wipeAllVaultData() {
        historyDao.deleteAll()
        emiDao.deleteAllEmis()
        loanDao.deleteAllLoans()
        subscriptionDao.getAllOnce().forEach { subscriptionDao.deleteById(it.id) }
        cardDao.deleteAllCards()
        bankDao.deleteAllVariants()
        bankDao.deleteAllBanks()
    }

    private data class SeedBank(
        val name: String,
        val graceDays: Int,
        val colorKey: String,
        val careNumber: String,
        val variants: List<SeedVariant>
    )

    private data class SeedVariant(
        val name: String,
        val network: CardNetwork,
        val isLtf: Boolean,
        val annualFee: Double,
        val waiverTarget: Double
    )

    private fun BankWithVariantsRelation.toDomain(): BankProfile = BankProfile(
        id = bank.id,
        name = bank.name,
        defaultGraceDays = bank.defaultGraceDays,
        colorPreset = CardColorPreset.fromKey(bank.colorPresetKey),
        customerCareNumber = bank.customerCareNumber,
        variants = variants
            .sortedBy { it.variantName.lowercase() }
            .map { v ->
                BankCardVariant(
                    id = v.id,
                    bankId = v.bankId,
                    variantName = v.variantName,
                    defaultNetwork = CardNetwork.fromKey(v.defaultNetwork),
                    defaultIsLifetimeFree = v.defaultIsLifetimeFree,
                    defaultAnnualFee = v.defaultAnnualFee,
                    defaultWaiverTarget = v.defaultWaiverTarget
                )
            }
    )

    private fun CreditCardEntity.toDomain(): CreditCard = CreditCard(
        id = id,
        nickname = nickname,
        bankName = bankName,
        variantName = variantName,
        network = CardNetwork.fromKey(network),
        cardholderName = cardholderName,
        cardNumber = cardNumber,
        lastFour = lastFour,
        cvv = cvv,
        expiryMonth = expiryMonth,
        expiryYear = expiryYear,
        statementDay = statementDay,
        graceDaysAfterStatement = graceDaysAfterStatement,
        autoCalcDueDate = autoCalcDueDate,
        dueDay = dueDay,
        nextDueDate = LocalDate.ofEpochDay(nextDueEpochDay),
        lastPaidDate = lastPaidEpochDay?.let { LocalDate.ofEpochDay(it) },
        previousDueDate = previousDueEpochDay?.let { LocalDate.ofEpochDay(it) },
        previousBilledBalance = previousBilledBalance,
        creditLimit = creditLimit,
        billedBalance = billedBalance,
        unbilledBalance = unbilledBalance,
        isLifetimeFree = isLifetimeFree,
        annualFee = annualFee,
        annualFeeDate = annualFeeEpochDay?.let { LocalDate.ofEpochDay(it) },
        feeWaiverTarget = feeWaiverTarget,
        annualSpendProgress = annualSpendProgress,
        isActive = isActive,
        colorPreset = CardColorPreset.fromKey(colorPresetKey),
        loungeAccessNotes = loungeAccessNotes,
        benefitsNotes = benefitsNotes,
        rewardMilestones = rewardMilestones,
        customerCareNumber = customerCareNumber,
        bestCategory = bestCategory,
        rewardPoints = rewardPoints,
        pointValueInr = pointValueInr,
        rewardExpiryDate = rewardExpiryEpochDay?.let { LocalDate.ofEpochDay(it) },
        domesticLoungeTotal = domesticLoungeTotal,
        domesticLoungeUsed = domesticLoungeUsed,
        intlLoungeTotal = intlLoungeTotal,
        intlLoungeUsed = intlLoungeUsed,
        loungeResetPeriod = loungeResetPeriod,
        forexMarkupPercent = forexMarkupPercent,
        monthlySpendCap = monthlySpendCap,
        currentMonthSpend = currentMonthSpend,
        spendCapYearMonth = spendCapYearMonth,
        annualCashbackEarned = annualCashbackEarned,
        domesticLoungeValueInr = domesticLoungeValueInr,
        intlLoungeValueInr = intlLoungeValueInr
    )

    private fun CreditCard.toEntity(): CreditCardEntity = CreditCardEntity(
        id = id,
        nickname = nickname.trim(),
        bankName = bankName.trim(),
        variantName = variantName.trim(),
        network = network.name,
        cardholderName = cardholderName.trim(),
        cardNumber = cardNumber.filter(Char::isDigit),
        lastFour = lastFour.filter(Char::isDigit).takeLast(4).padStart(4, '0'),
        cvv = cvv.filter(Char::isDigit).take(4),
        expiryMonth = expiryMonth.coerceIn(1, 12),
        expiryYear = if (expiryYear < 100) 2000 + expiryYear else expiryYear,
        statementDay = statementDay.coerceIn(1, 31),
        graceDaysAfterStatement = graceDaysAfterStatement.coerceIn(1, 60),
        autoCalcDueDate = autoCalcDueDate,
        dueDay = dueDay.coerceIn(1, 31),
        nextDueEpochDay = nextDueDate.toEpochDay(),
        lastPaidEpochDay = lastPaidDate?.toEpochDay(),
        previousDueEpochDay = previousDueDate?.toEpochDay(),
        previousBilledBalance = previousBilledBalance,
        creditLimit = creditLimit.coerceAtLeast(0.0),
        billedBalance = billedBalance.coerceAtLeast(0.0),
        unbilledBalance = unbilledBalance.coerceAtLeast(0.0),
        isLifetimeFree = isLifetimeFree,
        annualFee = annualFee.coerceAtLeast(0.0),
        annualFeeEpochDay = annualFeeDate?.toEpochDay(),
        feeWaiverTarget = feeWaiverTarget.coerceAtLeast(0.0),
        annualSpendProgress = annualSpendProgress.coerceAtLeast(0.0),
        isActive = isActive,
        colorPresetKey = colorPreset.key,
        loungeAccessNotes = loungeAccessNotes.trim(),
        benefitsNotes = benefitsNotes.trim(),
        rewardMilestones = rewardMilestones.trim(),
        customerCareNumber = customerCareNumber.trim(),
        bestCategory = bestCategory.trim().ifBlank { "General" },
        rewardPoints = rewardPoints.coerceAtLeast(0L),
        pointValueInr = pointValueInr.coerceAtLeast(0.0),
        rewardExpiryEpochDay = rewardExpiryDate?.toEpochDay(),
        domesticLoungeTotal = domesticLoungeTotal.coerceAtLeast(0),
        domesticLoungeUsed = domesticLoungeUsed.coerceAtLeast(0),
        intlLoungeTotal = intlLoungeTotal.coerceAtLeast(0),
        intlLoungeUsed = intlLoungeUsed.coerceAtLeast(0),
        loungeResetPeriod = loungeResetPeriod.trim().ifBlank { "Quarterly" },
        forexMarkupPercent = forexMarkupPercent.coerceIn(0.0, 10.0),
        monthlySpendCap = monthlySpendCap.coerceAtLeast(0.0),
        currentMonthSpend = currentMonthSpend.coerceAtLeast(0.0),
        spendCapYearMonth = spendCapYearMonth,
        annualCashbackEarned = annualCashbackEarned.coerceAtLeast(0.0),
        domesticLoungeValueInr = domesticLoungeValueInr.coerceAtLeast(0.0),
        intlLoungeValueInr = intlLoungeValueInr.coerceAtLeast(0.0),
        updatedAtEpochMs = System.currentTimeMillis()
    )

    private fun PaymentHistoryEntity.toDomain(): PaymentRecord = PaymentRecord(
        id = id,
        itemType = PaymentItemType.fromKey(itemType),
        refId = refId,
        title = title,
        subtitle = subtitle,
        amount = amount,
        paidDate = LocalDate.ofEpochDay(paidEpochDay),
        dueDate = dueEpochDay?.let { LocalDate.ofEpochDay(it) },
        wasOnTime = wasOnTime
    )

    private fun EmiReminderEntity.toDomain(): EmiReminder = EmiReminder(
        id = id,
        cardId = cardId,
        name = name,
        monthlyAmount = monthlyAmount,
        principalAmount = principalAmount,
        interestRatePercent = interestRatePercent,
        processingFee = processingFee,
        firstEmiDate = firstEmiEpochDay?.let { LocalDate.ofEpochDay(it) },
        dueDay = dueDay,
        totalMonths = maxOf(1, totalMonths, paidMonths + remainingMonths),
        paidMonths = paidMonths.coerceAtLeast(0),
        remainingMonths = remainingMonths.coerceAtLeast(0),
        lastPaidYearMonth = lastPaidYearMonth,
        foreclosureChargePercent = foreclosureChargePercent,
        paidInstallmentsCsv = paidInstallmentsCsv,
        notes = notes
    )

    private fun EmiReminder.toEntity(): EmiReminderEntity {
        val safeTotal = maxOf(1, totalMonths, paidMonths + remainingMonths)
        val safePaid = paidMonths.coerceIn(0, safeTotal)
        val safeRemaining = remainingMonths.coerceIn(0, safeTotal)
        return EmiReminderEntity(
            id = id,
            cardId = cardId,
            name = name.trim(),
            monthlyAmount = monthlyAmount.coerceAtLeast(0.0),
            principalAmount = principalAmount.coerceAtLeast(0.0),
            interestRatePercent = interestRatePercent.coerceAtLeast(0.0),
            processingFee = processingFee.coerceAtLeast(0.0),
            firstEmiEpochDay = firstEmiDate?.toEpochDay(),
            dueDay = (firstEmiDate?.dayOfMonth ?: dueDay).coerceIn(1, 31),
            totalMonths = safeTotal,
            paidMonths = safePaid,
            remainingMonths = safeRemaining,
            lastPaidYearMonth = lastPaidYearMonth,
            foreclosureChargePercent = foreclosureChargePercent.coerceIn(0.0, 20.0),
            paidInstallmentsCsv = paidInstallmentsCsv,
            notes = notes.trim()
        )
    }

    private fun LoanEntity.toDomain(): Loan = Loan(
        id = id,
        name = name,
        lenderName = lenderName,
        loanType = LoanType.fromKey(loanType),
        linkedCardId = linkedCardId,
        principalAmount = principalAmount,
        interestRatePercent = interestRatePercent,
        processingFee = processingFee,
        monthlyEmi = monthlyEmi,
        firstEmiDate = firstEmiEpochDay?.let { LocalDate.ofEpochDay(it) },
        dueDay = dueDay,
        totalMonths = maxOf(1, totalMonths, paidMonths + remainingMonths),
        paidMonths = paidMonths.coerceAtLeast(0),
        remainingMonths = remainingMonths.coerceAtLeast(0),
        outstandingBalance = outstandingBalance,
        lastPaidYearMonth = lastPaidYearMonth,
        foreclosureChargePercent = foreclosureChargePercent,
        paidInstallmentsCsv = paidInstallmentsCsv,
        notes = notes
    )

    private fun Loan.toEntity(): LoanEntity {
        val safeTotal = maxOf(1, totalMonths, paidMonths + remainingMonths)
        val safePaid = paidMonths.coerceIn(0, safeTotal)
        val safeRemaining = remainingMonths.coerceIn(0, safeTotal)
        return LoanEntity(
            id = id,
            name = name.trim(),
            lenderName = lenderName.trim(),
            loanType = loanType.name,
            linkedCardId = linkedCardId,
            principalAmount = principalAmount.coerceAtLeast(0.0),
            interestRatePercent = interestRatePercent.coerceAtLeast(0.0),
            processingFee = processingFee.coerceAtLeast(0.0),
            monthlyEmi = monthlyEmi.coerceAtLeast(0.0),
            firstEmiEpochDay = firstEmiDate?.toEpochDay(),
            dueDay = (firstEmiDate?.dayOfMonth ?: dueDay).coerceIn(1, 31),
            totalMonths = safeTotal,
            paidMonths = safePaid,
            remainingMonths = safeRemaining,
            outstandingBalance = outstandingBalance.coerceAtLeast(0.0),
            lastPaidYearMonth = lastPaidYearMonth,
            foreclosureChargePercent = foreclosureChargePercent.coerceIn(0.0, 20.0),
            paidInstallmentsCsv = paidInstallmentsCsv,
            notes = notes.trim()
        )
    }

    private fun SubscriptionEntity.toDomain(): Subscription = Subscription(
        id = id,
        name = name,
        amount = amount,
        billingCycle = SubscriptionCycle.fromKey(billingCycle),
        linkedCardId = linkedCardId,
        nextRenewalDate = LocalDate.ofEpochDay(nextRenewalEpochDay),
        category = category,
        isActive = isActive,
        autoPay = autoPay,
        notes = notes
    )

    private fun Subscription.toEntity(): SubscriptionEntity = SubscriptionEntity(
        id = id,
        name = name.trim(),
        amount = amount.coerceAtLeast(0.0),
        billingCycle = billingCycle.name,
        linkedCardId = linkedCardId,
        nextRenewalEpochDay = nextRenewalDate.toEpochDay(),
        category = category.trim().ifBlank { "Entertainment" },
        isActive = isActive,
        autoPay = autoPay,
        notes = notes.trim()
    )
}

package com.cardnest.vault.data.backup

import com.cardnest.vault.domain.model.BankCardVariant
import com.cardnest.vault.domain.model.BankProfile
import com.cardnest.vault.domain.model.CardColorPreset
import com.cardnest.vault.domain.model.CardNetwork
import com.cardnest.vault.domain.model.CreditCard
import com.cardnest.vault.domain.model.EmiReminder
import com.cardnest.vault.domain.model.Loan
import com.cardnest.vault.domain.model.LoanType
import com.cardnest.vault.domain.model.PaymentItemType
import com.cardnest.vault.domain.model.PaymentRecord
import com.cardnest.vault.domain.model.Subscription
import com.cardnest.vault.domain.model.SubscriptionCycle
import com.cardnest.vault.domain.repository.CardRepository
import com.cardnest.vault.security.VaultBackupCrypto
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * Exports and imports the entire CardNest vault (cards, EMIs, banks/variants, loans,
 * subscriptions, and payment history) as a portable password-protected AES-256-GCM `.cardnest` binary file.
 * Uses Android's built-in `org.json` — zero extra dependencies, zero internet access.
 */
object VaultBackupManager {

    suspend fun exportEncryptedBackup(
        repository: CardRepository,
        password: CharArray
    ): ByteArray {
        val root = JSONObject().apply {
            put("schemaVersion", 6)
            put("exportedAtEpochMs", System.currentTimeMillis())

            val banksArray = JSONArray()
            repository.getBanksWithVariantsOnce().forEach { bank ->
                banksArray.put(
                    JSONObject().apply {
                        put("name", bank.name)
                        put("defaultGraceDays", bank.defaultGraceDays)
                        put("colorPreset", bank.colorPreset.key)
                        put("customerCareNumber", bank.customerCareNumber)
                        val variantsArr = JSONArray()
                        bank.variants.forEach { v ->
                            variantsArr.put(
                                JSONObject().apply {
                                    put("variantName", v.variantName)
                                    put("defaultNetwork", v.defaultNetwork.name)
                                    put("defaultIsLifetimeFree", v.defaultIsLifetimeFree)
                                    put("defaultAnnualFee", v.defaultAnnualFee)
                                    put("defaultWaiverTarget", v.defaultWaiverTarget)
                                }
                            )
                        }
                        put("variants", variantsArr)
                    }
                )
            }
            put("banks", banksArray)

            val cardsArray = JSONArray()
            repository.getAllCardsOnce().forEach { c ->
                cardsArray.put(
                    JSONObject().apply {
                        put("oldId", c.id)
                        put("nickname", c.nickname)
                        put("bankName", c.bankName)
                        put("variantName", c.variantName)
                        put("network", c.network.name)
                        put("cardholderName", c.cardholderName)
                        put("cardNumber", c.cardNumber)
                        put("cvv", c.cvv)
                        put("expiryMonth", c.expiryMonth)
                        put("expiryYear", c.expiryYear)
                        put("statementDay", c.statementDay)
                        put("graceDaysAfterStatement", c.graceDaysAfterStatement)
                        put("autoCalcDueDate", c.autoCalcDueDate)
                        put("dueDay", c.dueDay)
                        put("nextDueEpochDay", c.nextDueDate.toEpochDay())
                        put("creditLimit", c.creditLimit)
                        put("billedBalance", c.billedBalance)
                        put("unbilledBalance", c.unbilledBalance)
                        put("isLifetimeFree", c.isLifetimeFree)
                        put("annualFee", c.annualFee)
                        c.annualFeeDate?.let { put("annualFeeEpochDay", it.toEpochDay()) }
                        put("feeWaiverTarget", c.feeWaiverTarget)
                        put("annualSpendProgress", c.annualSpendProgress)
                        put("isActive", c.isActive)
                        put("colorPreset", c.colorPreset.key)
                        put("loungeAccessNotes", c.loungeAccessNotes)
                        put("benefitsNotes", c.benefitsNotes)
                        put("rewardMilestones", c.rewardMilestones)
                        put("customerCareNumber", c.customerCareNumber)
                        put("bestCategory", c.bestCategory)
                        put("rewardPoints", c.rewardPoints)
                        put("pointValueInr", c.pointValueInr)
                        c.rewardExpiryDate?.let { put("rewardExpiryEpochDay", it.toEpochDay()) }
                        put("domesticLoungeTotal", c.domesticLoungeTotal)
                        put("domesticLoungeUsed", c.domesticLoungeUsed)
                        put("intlLoungeTotal", c.intlLoungeTotal)
                        put("intlLoungeUsed", c.intlLoungeUsed)
                        put("loungeResetPeriod", c.loungeResetPeriod)
                        put("forexMarkupPercent", c.forexMarkupPercent)
                        put("monthlySpendCap", c.monthlySpendCap)
                        put("currentMonthSpend", c.currentMonthSpend)
                        put("spendCapYearMonth", c.spendCapYearMonth)
                        put("annualCashbackEarned", c.annualCashbackEarned)
                        put("domesticLoungeValueInr", c.domesticLoungeValueInr)
                        put("intlLoungeValueInr", c.intlLoungeValueInr)
                    }
                )
            }
            put("cards", cardsArray)

            val emisArray = JSONArray()
            repository.getAllActiveEmisOnce().forEach { e ->
                emisArray.put(
                    JSONObject().apply {
                        put("oldCardId", e.cardId)
                        put("name", e.name)
                        put("monthlyAmount", e.monthlyAmount)
                        put("principalAmount", e.principalAmount)
                        put("interestRatePercent", e.interestRatePercent)
                        put("processingFee", e.processingFee)
                        e.firstEmiDate?.let { put("firstEmiEpochDay", it.toEpochDay()) }
                        put("dueDay", e.dueDay)
                        put("totalMonths", e.effectiveTotalMonths)
                        put("paidMonths", e.effectivePaidMonths)
                        put("remainingMonths", e.remainingMonths)
                        e.lastPaidYearMonth?.let { put("lastPaidYearMonth", it) }
                        put("foreclosureChargePercent", e.foreclosureChargePercent)
                        put("paidInstallmentsCsv", e.paidInstallmentsCsv)
                        put("notes", e.notes)
                    }
                )
            }
            put("emis", emisArray)

            val loansArray = JSONArray()
            repository.getAllActiveLoansOnce().forEach { l ->
                loansArray.put(
                    JSONObject().apply {
                        put("name", l.name)
                        put("lenderName", l.lenderName)
                        put("loanType", l.loanType.name)
                        l.linkedCardId?.let { put("oldLinkedCardId", it) }
                        put("principalAmount", l.principalAmount)
                        put("interestRatePercent", l.interestRatePercent)
                        put("processingFee", l.processingFee)
                        put("monthlyEmi", l.monthlyEmi)
                        l.firstEmiDate?.let { put("firstEmiEpochDay", it.toEpochDay()) }
                        put("dueDay", l.dueDay)
                        put("totalMonths", l.effectiveTotalMonths)
                        put("paidMonths", l.effectivePaidMonths)
                        put("remainingMonths", l.remainingMonths)
                        put("outstandingBalance", l.outstandingBalance)
                        l.lastPaidYearMonth?.let { put("lastPaidYearMonth", it) }
                        put("foreclosureChargePercent", l.foreclosureChargePercent)
                        put("paidInstallmentsCsv", l.paidInstallmentsCsv)
                        put("notes", l.notes)
                    }
                )
            }
            put("loans", loansArray)

            val subsArray = JSONArray()
            repository.getAllSubscriptionsOnce().forEach { s ->
                subsArray.put(
                    JSONObject().apply {
                        put("name", s.name)
                        put("amount", s.amount)
                        put("billingCycle", s.billingCycle.name)
                        s.linkedCardId?.let { put("oldLinkedCardId", it) }
                        put("nextRenewalEpochDay", s.nextRenewalDate.toEpochDay())
                        put("category", s.category)
                        put("isActive", s.isActive)
                        put("autoPay", s.autoPay)
                        put("notes", s.notes)
                    }
                )
            }
            put("subscriptions", subsArray)

            val historyArray = JSONArray()
            repository.getAllPaymentHistoryOnce().forEach { h ->
                historyArray.put(
                    JSONObject().apply {
                        put("itemType", h.itemType.name)
                        put("refId", h.refId)
                        put("title", h.title)
                        put("subtitle", h.subtitle)
                        put("amount", h.amount)
                        put("paidEpochDay", h.paidDate.toEpochDay())
                        h.dueDate?.let { put("dueEpochDay", it.toEpochDay()) }
                        put("wasOnTime", h.wasOnTime)
                    }
                )
            }
            put("history", historyArray)
        }

        val plaintext = root.toString().toByteArray(Charsets.UTF_8)
        return try {
            VaultBackupCrypto.encrypt(plaintext, password)
        } finally {
            plaintext.fill(0)
        }
    }

    /**
     * Restores an encrypted `.cardnest` backup file into the database (merges cleanly).
     * Returns a concise summary string with restored item counts.
     */
    suspend fun restoreEncryptedBackup(
        repository: CardRepository,
        encryptedBlob: ByteArray,
        password: CharArray
    ): String {
        val plaintext = VaultBackupCrypto.decrypt(encryptedBlob, password)
        val json = try {
            JSONObject(String(plaintext, Charsets.UTF_8))
        } finally {
            plaintext.fill(0)
        }

        val banks = json.optJSONArray("banks")
        if (banks != null) {
            for (i in 0 until banks.length()) {
                val b = banks.getJSONObject(i)
                val bankId = repository.saveBank(
                    BankProfile(
                        name = b.getString("name"),
                        defaultGraceDays = b.optInt("defaultGraceDays", 20),
                        colorPreset = CardColorPreset.fromKey(b.optString("colorPreset")),
                        customerCareNumber = b.optString("customerCareNumber")
                    )
                )
                val variants = b.optJSONArray("variants")
                if (variants != null && bankId > 0L) {
                    for (j in 0 until variants.length()) {
                        val v = variants.getJSONObject(j)
                        repository.saveVariant(
                            BankCardVariant(
                                bankId = bankId,
                                variantName = v.getString("variantName"),
                                defaultNetwork = CardNetwork.fromKey(v.optString("defaultNetwork")),
                                defaultIsLifetimeFree = v.optBoolean("defaultIsLifetimeFree", false),
                                defaultAnnualFee = v.optDouble("defaultAnnualFee", 0.0),
                                defaultWaiverTarget = v.optDouble("defaultWaiverTarget", 0.0)
                            )
                        )
                    }
                }
            }
        }

        val cardIdMap = mutableMapOf<Long, Long>()
        var cardsCount = 0
        val cards = json.optJSONArray("cards")
        if (cards != null) {
            for (i in 0 until cards.length()) {
                val c = cards.getJSONObject(i)
                val oldId = c.optLong("oldId", 0L)
                val newId = repository.saveCard(
                    CreditCard(
                        nickname = c.getString("nickname"),
                        bankName = c.getString("bankName"),
                        variantName = c.optString("variantName"),
                        network = CardNetwork.fromKey(c.optString("network")),
                        cardholderName = c.optString("cardholderName"),
                        cardNumber = c.getString("cardNumber"),
                        lastFour = c.getString("cardNumber").takeLast(4),
                        cvv = c.optString("cvv"),
                        expiryMonth = c.getInt("expiryMonth"),
                        expiryYear = c.getInt("expiryYear"),
                        statementDay = c.getInt("statementDay"),
                        graceDaysAfterStatement = c.optInt("graceDaysAfterStatement", 20),
                        autoCalcDueDate = c.optBoolean("autoCalcDueDate", true),
                        dueDay = c.getInt("dueDay"),
                        nextDueDate = LocalDate.ofEpochDay(c.getLong("nextDueEpochDay")),
                        creditLimit = c.getDouble("creditLimit"),
                        billedBalance = c.optDouble("billedBalance", 0.0),
                        unbilledBalance = c.optDouble("unbilledBalance", 0.0),
                        isLifetimeFree = c.optBoolean("isLifetimeFree", false),
                        annualFee = c.optDouble("annualFee", 0.0),
                        annualFeeDate = if (c.has("annualFeeEpochDay")) LocalDate.ofEpochDay(c.getLong("annualFeeEpochDay")) else null,
                        feeWaiverTarget = c.optDouble("feeWaiverTarget", 0.0),
                        annualSpendProgress = c.optDouble("annualSpendProgress", 0.0),
                        isActive = c.optBoolean("isActive", true),
                        colorPreset = CardColorPreset.fromKey(c.optString("colorPreset")),
                        loungeAccessNotes = c.optString("loungeAccessNotes"),
                        benefitsNotes = c.optString("benefitsNotes"),
                        rewardMilestones = c.optString("rewardMilestones"),
                        customerCareNumber = c.optString("customerCareNumber"),
                        bestCategory = c.optString("bestCategory", "General"),
                        rewardPoints = c.optLong("rewardPoints", 0L),
                        pointValueInr = c.optDouble("pointValueInr", 0.25),
                        rewardExpiryDate = if (c.has("rewardExpiryEpochDay")) LocalDate.ofEpochDay(c.getLong("rewardExpiryEpochDay")) else null,
                        domesticLoungeTotal = c.optInt("domesticLoungeTotal", 0),
                        domesticLoungeUsed = c.optInt("domesticLoungeUsed", 0),
                        intlLoungeTotal = c.optInt("intlLoungeTotal", 0),
                        intlLoungeUsed = c.optInt("intlLoungeUsed", 0),
                        loungeResetPeriod = c.optString("loungeResetPeriod", "Quarterly"),
                        forexMarkupPercent = c.optDouble("forexMarkupPercent", 3.5),
                        monthlySpendCap = c.optDouble("monthlySpendCap", 0.0),
                        currentMonthSpend = c.optDouble("currentMonthSpend", 0.0),
                        spendCapYearMonth = c.optString("spendCapYearMonth"),
                        annualCashbackEarned = c.optDouble("annualCashbackEarned", 0.0),
                        domesticLoungeValueInr = c.optDouble("domesticLoungeValueInr", 1000.0),
                        intlLoungeValueInr = c.optDouble("intlLoungeValueInr", 2500.0)
                    )
                )
                if (oldId > 0L) cardIdMap[oldId] = newId
                cardsCount++
            }
        }

        var emisCount = 0
        val emis = json.optJSONArray("emis")
        if (emis != null) {
            for (i in 0 until emis.length()) {
                val e = emis.getJSONObject(i)
                val mappedCardId = cardIdMap[e.optLong("oldCardId", -1L)] ?: continue
                repository.saveEmi(
                    EmiReminder(
                        cardId = mappedCardId,
                        name = e.getString("name"),
                        monthlyAmount = e.getDouble("monthlyAmount"),
                        principalAmount = e.optDouble("principalAmount", 0.0),
                        interestRatePercent = e.optDouble("interestRatePercent", 0.0),
                        processingFee = e.optDouble("processingFee", 0.0),
                        firstEmiDate = if (e.has("firstEmiEpochDay")) LocalDate.ofEpochDay(e.getLong("firstEmiEpochDay")) else null,
                        dueDay = e.getInt("dueDay"),
                        totalMonths = e.optInt("totalMonths", e.getInt("remainingMonths").coerceAtLeast(1)),
                        paidMonths = e.optInt("paidMonths", 0),
                        remainingMonths = e.getInt("remainingMonths"),
                        lastPaidYearMonth = if (e.has("lastPaidYearMonth")) e.getString("lastPaidYearMonth") else null,
                        foreclosureChargePercent = e.optDouble("foreclosureChargePercent", 3.0),
                        paidInstallmentsCsv = e.optString("paidInstallmentsCsv"),
                        notes = e.optString("notes")
                    )
                )
                emisCount++
            }
        }

        var loansCount = 0
        val loans = json.optJSONArray("loans")
        if (loans != null) {
            for (i in 0 until loans.length()) {
                val l = loans.getJSONObject(i)
                val mappedLinked = if (l.has("oldLinkedCardId")) cardIdMap[l.getLong("oldLinkedCardId")] else null
                val tot = l.getInt("totalMonths")
                val rem = l.getInt("remainingMonths")
                repository.saveLoan(
                    Loan(
                        name = l.getString("name"),
                        lenderName = l.getString("lenderName"),
                        loanType = LoanType.fromKey(l.optString("loanType")),
                        linkedCardId = mappedLinked,
                        principalAmount = l.getDouble("principalAmount"),
                        interestRatePercent = l.optDouble("interestRatePercent", 0.0),
                        processingFee = l.optDouble("processingFee", 0.0),
                        monthlyEmi = l.getDouble("monthlyEmi"),
                        firstEmiDate = if (l.has("firstEmiEpochDay")) LocalDate.ofEpochDay(l.getLong("firstEmiEpochDay")) else null,
                        dueDay = l.optInt("dueDay", 5),
                        totalMonths = tot,
                        paidMonths = l.optInt("paidMonths", (tot - rem).coerceAtLeast(0)),
                        remainingMonths = rem,
                        outstandingBalance = l.getDouble("outstandingBalance"),
                        lastPaidYearMonth = if (l.has("lastPaidYearMonth")) l.getString("lastPaidYearMonth") else null,
                        foreclosureChargePercent = l.optDouble("foreclosureChargePercent", 2.0),
                        paidInstallmentsCsv = l.optString("paidInstallmentsCsv"),
                        notes = l.optString("notes")
                    )
                )
                loansCount++
            }
        }

        var subsCount = 0
        val subs = json.optJSONArray("subscriptions")
        if (subs != null) {
            for (i in 0 until subs.length()) {
                val s = subs.getJSONObject(i)
                val mappedLinked = if (s.has("oldLinkedCardId")) cardIdMap[s.getLong("oldLinkedCardId")] else null
                repository.saveSubscription(
                    Subscription(
                        name = s.getString("name"),
                        amount = s.getDouble("amount"),
                        billingCycle = SubscriptionCycle.fromKey(s.optString("billingCycle")),
                        linkedCardId = mappedLinked,
                        nextRenewalDate = LocalDate.ofEpochDay(s.getLong("nextRenewalEpochDay")),
                        category = s.optString("category", "Entertainment"),
                        isActive = s.optBoolean("isActive", true),
                        autoPay = s.optBoolean("autoPay", true),
                        notes = s.optString("notes")
                    )
                )
                subsCount++
            }
        }

        val history = json.optJSONArray("history")
        if (history != null) {
            for (i in 0 until history.length()) {
                val h = history.getJSONObject(i)
                repository.insertPaymentRecord(
                    PaymentRecord(
                        itemType = PaymentItemType.fromKey(h.optString("itemType")),
                        refId = h.optLong("refId", 0L),
                        title = h.getString("title"),
                        subtitle = h.optString("subtitle"),
                        amount = h.getDouble("amount"),
                        paidDate = LocalDate.ofEpochDay(h.getLong("paidEpochDay")),
                        dueDate = if (h.has("dueEpochDay")) LocalDate.ofEpochDay(h.getLong("dueEpochDay")) else null,
                        wasOnTime = h.optBoolean("wasOnTime", true)
                    )
                )
            }
        }

        return "Restored $cardsCount card(s), $emisCount EMI(s), $loansCount loan(s), $subsCount sub(s)"
    }
}

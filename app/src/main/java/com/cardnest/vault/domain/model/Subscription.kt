package com.cardnest.vault.domain.model

import java.time.LocalDate

enum class SubscriptionCycle(val label: String, val months: Long) {
    MONTHLY("Monthly", 1L),
    QUARTERLY("Quarterly", 3L),
    YEARLY("Yearly", 12L);

    companion object {
        fun fromKey(key: String?): SubscriptionCycle {
            return entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: MONTHLY
        }
    }
}

data class Subscription(
    val id: Long = 0L,
    val name: String,
    val amount: Double,
    val billingCycle: SubscriptionCycle = SubscriptionCycle.MONTHLY,
    val linkedCardId: Long? = null,
    val nextRenewalDate: LocalDate = LocalDate.now().plusMonths(1),
    val category: String = "Entertainment",
    val isActive: Boolean = true,
    val autoPay: Boolean = true,
    val notes: String = ""
) {
    val monthlyEquivalent: Double
        get() = when (billingCycle) {
            SubscriptionCycle.MONTHLY -> amount
            SubscriptionCycle.QUARTERLY -> amount / 3.0
            SubscriptionCycle.YEARLY -> amount / 12.0
        }.coerceAtLeast(0.0)

    val yearlyEquivalent: Double
        get() = monthlyEquivalent * 12.0

    val daysUntilRenewal: Long
        get() = BillingCycleCalculator.daysUntil(nextRenewalDate)

    fun advancedRenewalDate(): LocalDate = nextRenewalDate.plusMonths(billingCycle.months)

    companion object {
        val CATEGORIES = listOf(
            "Entertainment",
            "Music",
            "Cloud / Storage",
            "Productivity",
            "Shopping",
            "Fitness",
            "News / Learning",
            "Utilities",
            "Other"
        )
    }
}

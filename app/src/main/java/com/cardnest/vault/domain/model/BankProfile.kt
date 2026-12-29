package com.cardnest.vault.domain.model

data class BankCardVariant(
    val id: Long = 0L,
    val bankId: Long,
    val variantName: String,
    val defaultNetwork: CardNetwork = CardNetwork.VISA,
    val defaultIsLifetimeFree: Boolean = false,
    val defaultAnnualFee: Double = 0.0,
    val defaultWaiverTarget: Double = 0.0
)

data class BankProfile(
    val id: Long = 0L,
    val name: String,
    val defaultGraceDays: Int = 20,
    val colorPreset: CardColorPreset = CardColorPreset.MIDNIGHT_VAULT,
    val customerCareNumber: String = "",
    val variants: List<BankCardVariant> = emptyList()
)

/**
 * Aggregated category summary for a single bank on the Home Dashboard.
 */
data class BankGroupSummary(
    val bankName: String,
    val cards: List<CreditCard>,
    val colorPreset: CardColorPreset
) {
    val totalLimit: Double get() = cards.sumOf { it.creditLimit }
    val totalOutstanding: Double get() = cards.sumOf { it.totalOutstanding }
    val utilizationPercent: Double
        get() = if (totalLimit > 0.0) ((totalOutstanding / totalLimit) * 100.0).coerceAtLeast(0.0) else 0.0
    val utilizationLevel: UtilizationLevel
        get() = when {
            utilizationPercent < 30.0 -> UtilizationLevel.HEALTHY
            utilizationPercent <= 50.0 -> UtilizationLevel.CAUTION
            else -> UtilizationLevel.HIGH
        }
    val variants: Map<String, List<CreditCard>>
        get() = cards.groupBy { card ->
            card.variantName.ifBlank { "General" }
        }.toSortedMap(String.CASE_INSENSITIVE_ORDER)
    val ltfCount: Int get() = cards.count { it.isLifetimeFree }
    val feeCardCount: Int get() = cards.count { !it.isLifetimeFree }
}

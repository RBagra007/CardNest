package com.cardnest.vault.domain.model

import java.time.LocalDate

enum class PaymentItemType(val label: String) {
    BILL("Card Bill"),
    EMI("Card EMI"),
    LOAN("Loan EMI");

    companion object {
        fun fromKey(key: String?): PaymentItemType {
            return entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: BILL
        }
    }
}

data class PaymentRecord(
    val id: Long = 0L,
    val itemType: PaymentItemType,
    val refId: Long,
    val title: String,
    val subtitle: String = "",
    val amount: Double,
    val paidDate: LocalDate,
    val dueDate: LocalDate? = null,
    val wasOnTime: Boolean = true
)

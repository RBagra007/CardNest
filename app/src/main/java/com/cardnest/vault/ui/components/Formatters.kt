package com.cardnest.vault.ui.components

import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

object Formatters {
    private val inrFormatter: NumberFormat
        get() = NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply {
            maximumFractionDigits = 0
        }

    private val shortDateFormatter = DateTimeFormatter.ofPattern("dd MMM", Locale.getDefault())
    private val fullDateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.getDefault())

    fun currency(amount: Double): String = inrFormatter.format(amount)

    fun shortDate(date: LocalDate): String = date.format(shortDateFormatter)

    fun fullDate(date: LocalDate): String = date.format(fullDateFormatter)

    fun dueStatusText(daysUntilDue: Long): String = when {
        daysUntilDue < 0L -> "Overdue by ${-daysUntilDue}d"
        daysUntilDue == 0L -> "Due today"
        daysUntilDue == 1L -> "Due tomorrow"
        else -> "Due in ${daysUntilDue}d"
    }

    fun percent(value: Double): String = "%.1f%%".format(value)
}

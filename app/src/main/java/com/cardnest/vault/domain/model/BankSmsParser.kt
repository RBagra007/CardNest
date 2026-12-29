package com.cardnest.vault.domain.model

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class ParsedBankSms(
    val lastFour: String? = null,
    val amount: Double? = null,
    val dueDate: LocalDate? = null,
    val isBillStatement: Boolean = false
) {
    val hasAnyData: Boolean get() = lastFour != null || amount != null || dueDate != null
}

/**
 * Pure-Kotlin, 100% offline bank SMS parser.
 * Works via user copy-paste (requires ZERO `READ_SMS` permission) to quickly extract:
 * - Card last 4 digits (e.g., `XX1234`, `ending 1234`)
 * - Total amount due / spent (e.g., `Rs. 14,250.00`, `INR 3,500`)
 * - Due date (e.g., `25-Jan-2027`, `25/01/2027`, `2027-01-25`)
 */
object BankSmsParser {

    private val lastFourRegex = Regex("""(?i)(?:ending\s*(?:with\s*)?|card\s*(?:no\.?\s*)?[x*•]{2,}|[x*]{2,4})(\d{4})\b""")
    private val amountRegex = Regex("""(?i)(?:total\s*(?:amt|amount)?\s*due|amt\s*due|billed|spent|debited\s*for|rs\.?|inr|₹)\s*[:=-]?\s*(?:rs\.?|inr|₹)?\s*([\d,]+(?:\.\d{1,2})?)""")
    private val billKeywordRegex = Regex("""(?i)\b(statement|total\s*due|amount\s*due|min\s*due|bill\s*generated|payment\s*due)\b""")

    private val numericDateRegex = Regex("""\b(\d{1,2})[-/](\d{1,2})[-/](\d{2,4})\b""")
    private val textDateRegex = Regex("""(?i)\b(\d{1,2})[-\s]([a-z]{3})[-\s'](\d{2,4})\b""")
    private val isoDateRegex = Regex("""\b(\d{4})-(\d{2})-(\d{2})\b""")

    fun parse(rawSms: String): ParsedBankSms {
        val cleaned = rawSms.trim()
        if (cleaned.isEmpty()) return ParsedBankSms()

        val lastFour = lastFourRegex.find(cleaned)?.groupValues?.get(1)
        val amount = amountRegex.findAll(cleaned)
            .mapNotNull { it.groupValues[1].replace(",", "").toDoubleOrNull() }
            .firstOrNull { it > 0.0 }
        val dueDate = extractDate(cleaned)
        val isBill = billKeywordRegex.containsMatchIn(cleaned)

        return ParsedBankSms(
            lastFour = lastFour,
            amount = amount,
            dueDate = dueDate,
            isBillStatement = isBill
        )
    }

    private fun extractDate(text: String): LocalDate? {
        isoDateRegex.find(text)?.let { match ->
            runCatching { return LocalDate.parse(match.value, DateTimeFormatter.ISO_LOCAL_DATE) }
        }
        textDateRegex.find(text)?.let { match ->
            val day = match.groupValues[1].padStart(2, '0')
            val mon = match.groupValues[2].lowercase(Locale.ENGLISH).replaceFirstChar { it.uppercase() }
            val rawYear = match.groupValues[3]
            val fullYear = if (rawYear.length == 2) "20$rawYear" else rawYear
            runCatching {
                return LocalDate.parse("$day-$mon-$fullYear", DateTimeFormatter.ofPattern("dd-MMM-yyyy", Locale.ENGLISH))
            }
        }
        numericDateRegex.find(text)?.let { match ->
            val d = match.groupValues[1].toIntOrNull() ?: return@let
            val m = match.groupValues[2].toIntOrNull() ?: return@let
            val yRaw = match.groupValues[3].toIntOrNull() ?: return@let
            val y = if (yRaw < 100) 2000 + yRaw else yRaw
            runCatching { return LocalDate.of(y, m, d) }
        }
        return null
    }
}

package com.cardnest.vault.domain.scanner

import com.cardnest.vault.domain.model.CardNetwork

/**
 * Result returned by the offline OCR parser.
 *
 * STRICT PRIVACY GUARANTEE:
 * Only card number (PAN), expiry month/year, and inferred card network are extracted.
 * CVV, CVC, CID, and Security Code values are explicitly ignored and NEVER returned.
 */
data class ParsedCardData(
    val cardNumber: String? = null,
    val expiryMonth: Int? = null,
    val expiryYear: Int? = null,
    val detectedNetwork: CardNetwork? = null
) {
    val isComplete: Boolean get() = cardNumber != null && expiryMonth != null && expiryYear != null
    val hasAnyField: Boolean get() = cardNumber != null || (expiryMonth != null && expiryYear != null)
}

/**
 * Pure-Kotlin offline parser for raw text lines emitted by Google ML Kit Text Recognition.
 *
 * Defensively strips any line mentioning CVV / CVC / CID / Security Code / PIN so
 * accidental back-of-card scans can never leak or populate a security code.
 */
object CardTextParser {

    private val cvvKeywordRegex = Regex(
        pattern = """\b(cvv2?|cvc2?|cid|csc|security\s*code|pin|signature)\b""",
        option = RegexOption.IGNORE_CASE
    )

    // Matches candidate PAN blocks separated by spaces or dashes (13 to 19 digits total)
    private val cardNumberCandidateRegex = Regex("""(?<!\d)(?:\d[\s-]?){13,19}(?!\d)""")

    // Matches MM/YY or MM/YYYY (handles slight OCR spacing around '/')
    private val expiryRegex = Regex("""(?<!\d)(0[1-9]|1[0-2])\s*/\s*(\d{2}|\d{4})(?!\d)""")

    fun parseLines(rawLines: List<String>): ParsedCardData {
        // Immediately discard any line associated with CVV / security codes.
        val safeLines = rawLines.filterNot { line ->
            cvvKeywordRegex.containsMatchIn(line)
        }

        val cardNumber = extractCardNumber(safeLines)
        val expiry = extractExpiry(safeLines)
        val network = cardNumber?.let { CardNetwork.detectFromNumber(it) }

        return ParsedCardData(
            cardNumber = cardNumber,
            expiryMonth = expiry?.first,
            expiryYear = expiry?.second,
            detectedNetwork = network
        )
    }

    private fun extractCardNumber(lines: List<String>): String? {
        // First pass: look for a Luhn-valid 15 or 16 digit sequence (with common OCR fixes).
        for (line in lines) {
            val normalized = normalizeOcrDigits(line)
            for (match in cardNumberCandidateRegex.findAll(normalized)) {
                val digits = match.value.filter(Char::isDigit)
                if (digits.length in 13..19 && passesLuhnCheck(digits)) {
                    return digits
                }
            }
        }

        // Second pass: join adjacent short digit groups on the same line (e.g. "4532" "1234" ...).
        for (line in lines) {
            val compactDigits = normalizeOcrDigits(line).filter(Char::isDigit)
            if (compactDigits.length in 15..16 && passesLuhnCheck(compactDigits)) {
                return compactDigits
            }
        }

        return null
    }

    /**
     * Extracts expiry date (MM, YYYY). When multiple MM/YY values exist (e.g. "VALID FROM" and
     * "GOOD THRU"), prefers the latest future year to avoid picking the issue date.
     */
    private fun extractExpiry(lines: List<String>): Pair<Int, Int>? {
        val candidates = mutableListOf<Pair<Int, Int>>()

        for (line in lines) {
            val normalized = line.replace('O', '0').replace('o', '0')
            for (match in expiryRegex.findAll(normalized)) {
                val month = match.groupValues[1].toIntOrNull() ?: continue
                val rawYear = match.groupValues[2].toIntOrNull() ?: continue
                val fullYear = if (rawYear < 100) 2000 + rawYear else rawYear
                if (month in 1..12 && fullYear in 2024..2045) {
                    candidates.add(month to fullYear)
                }
            }
        }

        // Pick the latest expiry date (handles "VALID FROM 01/25  VALID THRU 01/30").
        return candidates.maxByOrNull { (month, year) -> year * 100 + month }
    }

    private fun normalizeOcrDigits(input: String): String {
        return input
            .replace('O', '0')
            .replace('o', '0')
            .replace('I', '1')
            .replace('l', '1')
            .replace('S', '5')
            .replace('B', '8')
    }

    /**
     * Standard ISO/IEC 7812 Luhn checksum verification to reject random numbers on cards.
     */
    fun passesLuhnCheck(digitsOnly: String): Boolean {
        if (digitsOnly.length !in 13..19 || !digitsOnly.all(Char::isDigit)) return false
        var sum = 0
        var shouldDouble = false
        for (i in digitsOnly.lastIndex downTo 0) {
            var digit = digitsOnly[i] - '0'
            if (shouldDouble) {
                digit *= 2
                if (digit > 9) digit -= 9
            }
            sum += digit
            shouldDouble = !shouldDouble
        }
        return sum % 10 == 0
    }
}

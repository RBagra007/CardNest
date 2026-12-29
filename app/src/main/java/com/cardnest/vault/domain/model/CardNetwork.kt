package com.cardnest.vault.domain.model

enum class CardNetwork(val displayName: String, val badgeText: String) {
    VISA("Visa", "VISA"),
    MASTERCARD("Mastercard", "MASTERCARD"),
    RUPAY("RuPay", "RuPay"),
    AMEX("Amex", "AMEX"),
    OTHER("Other", "CARD");

    companion object {
        fun fromKey(key: String?): CardNetwork {
            return entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: OTHER
        }

        /**
         * Detects network from BIN/IIN prefix digits only (no network calls).
         */
        fun detectFromNumber(rawDigits: String): CardNetwork {
            val digits = rawDigits.filter(Char::isDigit)
            if (digits.isEmpty()) return VISA
            return when {
                digits.startsWith("34") || digits.startsWith("37") -> AMEX
                digits.startsWith("4") -> VISA
                digits.startsWith("51") || digits.startsWith("52") ||
                    digits.startsWith("53") || digits.startsWith("54") ||
                    digits.startsWith("55") ||
                    (digits.length >= 4 && digits.substring(0, 4).toIntOrNull() in 2221..2720) -> MASTERCARD
                digits.startsWith("60") || digits.startsWith("65") ||
                    digits.startsWith("81") || digits.startsWith("82") ||
                    digits.startsWith("508") || digits.startsWith("353") ||
                    digits.startsWith("356") -> RUPAY
                else -> OTHER
            }
        }
    }
}

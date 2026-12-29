package com.cardnest.vault

import com.cardnest.vault.domain.model.CardNetwork
import com.cardnest.vault.domain.scanner.CardTextParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CardTextParserTest {

    @Test
    fun parsesValidVisaCardAndExpiry() {
        val lines = listOf(
            "HDFC BANK",
            "4532 0151 1283 0366",
            "VALID THRU 08/29",
            "ARJUN MEHTA"
        )
        val parsed = CardTextParser.parseLines(lines)
        assertEquals("4532015112830366", parsed.cardNumber)
        assertEquals(8, parsed.expiryMonth)
        assertEquals(2029, parsed.expiryYear)
        assertEquals(CardNetwork.VISA, parsed.detectedNetwork)
        assertTrue(parsed.isComplete)
    }

    @Test
    fun prefersLatestExpiryWhenValidFromAndValidThruPresent() {
        val lines = listOf(
            "VALID FROM 01/25",
            "GOOD THRU 12/30"
        )
        val parsed = CardTextParser.parseLines(lines)
        assertEquals(12, parsed.expiryMonth)
        assertEquals(2030, parsed.expiryYear)
    }

    @Test
    fun strictlyIgnoresCvvLines() {
        val lines = listOf(
            "CVV 842",
            "CVC: 917",
            "Security Code 1234",
            "Authorized Signature"
        )
        val parsed = CardTextParser.parseLines(lines)
        assertNull(parsed.cardNumber)
        assertNull(parsed.expiryMonth)
        assertNull(parsed.expiryYear)
        assertFalse(parsed.hasAnyField)
    }

    @Test
    fun rejectsNonLuhnNumbers() {
        assertFalse(CardTextParser.passesLuhnCheck("4532015112830367"))
        assertTrue(CardTextParser.passesLuhnCheck("4532015112830366"))
    }
}

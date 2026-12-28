package com.masarifi.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IgnoredCardsTest {
    @Test fun parsesCsvAndDropsInvalid() {
        assertEquals(listOf("1234", "9876"), parseIgnoredCardsCsv("1234, 98, abcd,9876,1234"))
        assertEquals(emptyList<String>(), parseIgnoredCardsCsv(""))
    }

    @Test fun addAndRemove() {
        assertEquals("1234", addIgnoredCard("", "1234"))
        assertEquals("1234,9876", addIgnoredCard("1234", "9876"))
        assertEquals("1234", addIgnoredCard("1234", "1234"))
        assertEquals("1234", addIgnoredCard("1234", "12"))
        assertEquals("9876", removeIgnoredCard("1234,9876", "1234"))
    }

    @Test fun matchesMaskedCard() {
        assertTrue(isIgnoredCardMessage("Your Credit Card ****1234 had a transaction of EGP 100", "1234"))
        assertTrue(isIgnoredCardMessage("card ending with 1234 was charged", "9876,1234"))
        assertTrue(isIgnoredCardMessage("تم الخصم من بطاقة 1234 بمبلغ 50 جنيه", "1234"))
        assertTrue(isIgnoredCardMessage("Card ****١٢٣٤ charged EGP 10", "1234"))
    }

    @Test fun bareAmountDoesNotMatch() {
        assertFalse(isIgnoredCardMessage("You paid EGP 1234 at a store", "1234"))
        assertFalse(isIgnoredCardMessage("Your balance is EGP 12,340", "1234"))
        assertFalse(isIgnoredCardMessage("Card ****9876 charged EGP 1234", "1234"))
        assertFalse(isIgnoredCardMessage("Card ****1234 charged", ""))
    }
}

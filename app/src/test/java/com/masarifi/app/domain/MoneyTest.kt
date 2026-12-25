package com.masarifi.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyTest {

    @Test
    fun fractionalPoundsRoundHalfAwayFromZero() {
        assertEquals(125075L, 1250.75.toPiasters())
        assertEquals(101L, 1.005.toPiasters())
        assertEquals(100L, 1.004.toPiasters())
        assertEquals(1L, 0.005.toPiasters())
        assertEquals(0L, 0.004.toPiasters())
    }

    @Test
    fun negativeAndZeroAmountsConvert() {
        assertEquals(-101L, (-1.005).toPiasters())
        assertEquals(-10000L, (-99.995).toPiasters())
        assertEquals(0L, 0.0.toPiasters())
        assertEquals(0L, (-0.0).toPiasters())
    }

    @Test
    fun parseMoneyToPiastersHandlesUserInput() {
        assertEquals(125050L, parseMoneyToPiasters("1,250.50"))
        assertEquals(30000L, parseMoneyToPiasters("300"))
        assertEquals(-7500L, parseMoneyToPiasters("-75"))
        assertEquals(101L, parseMoneyToPiasters("1.005"))
        assertEquals(-101L, parseMoneyToPiasters("-1.005"))
        assertEquals(0L, parseMoneyToPiasters("0"))
        assertEquals(50L, parseMoneyToPiasters(" 0.5 "))
    }

    @Test
    fun parseMoneyToPiastersRejectsInvalidInput() {
        assertNull(parseMoneyToPiasters(""))
        assertNull(parseMoneyToPiasters("   "))
        assertNull(parseMoneyToPiasters("abc"))
        assertNull(parseMoneyToPiasters("12.34.56"))
    }

    @Test
    fun moneyInputTextRoundTrips() {
        assertEquals("1250.50", 125050L.toMoneyInputText())
        assertEquals("300", 30000L.toMoneyInputText())
        assertEquals("-75.25", (-7525L).toMoneyInputText())
        assertEquals("0.05", 5L.toMoneyInputText())
        assertEquals("0", 0L.toMoneyInputText())
        assertEquals(125050L, parseMoneyToPiasters(125050L.toMoneyInputText()))
    }
}

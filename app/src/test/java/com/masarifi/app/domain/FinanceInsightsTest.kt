package com.masarifi.app.domain

import com.masarifi.app.data.model.CommitmentEntity
import com.masarifi.app.data.model.CommitmentKind
import com.masarifi.app.data.model.TransactionEntity
import com.masarifi.app.data.model.TransactionType
import com.masarifi.app.parser.TransactionParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class FinanceInsightsTest {
    private fun ts(year: Int, monthZeroBased: Int, day: Int): Long =
        Calendar.getInstance().apply {
            set(year, monthZeroBased, day, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    @Test
    fun extractsArabicAndEnglishReportedBalances() {
        assertEquals(
            508.29,
            TransactionParser.extractReportedBalance("تم خصم مبلغ 150 جنيه. رصيدك الحالي: 508.29 جنيه")!!,
            0.001
        )
        assertEquals(
            14838.73,
            TransactionParser.extractReportedBalance("Purchase EGP 250 at Carrefour. Avail Bal: EGP 14,838.73")!!,
            0.001
        )
        assertNull(TransactionParser.extractReportedBalance("Purchase EGP 250 at Carrefour"))
    }

    @Test
    fun safeToSpendNormalMonth() {
        val txs = listOf(
            TransactionEntity(accountId = 1, type = TransactionType.INCOME, amount = 10000.0, category = "Salary", merchant = "Job", timestamp = ts(2026, 11, 1)),
            TransactionEntity(accountId = 1, type = TransactionType.EXPENSE, amount = 2000.0, category = "Food", merchant = "Store", timestamp = ts(2026, 11, 10))
        )
        val bills = listOf(
            CommitmentEntity(id = 1, kind = CommitmentKind.SUBSCRIPTION, title = "Rent", amount = 3000.0, dueDay = 25)
        )
        val res = calculateSafeToSpend(txs, bills, year = 2026, monthZeroBased = 11, dayOfMonth = 22, maxDayInMonth = 31)
        assertFalse(res.isOversubscribed)
        assertEquals(10, res.daysLeft)
        assertEquals(500.0, res.dailyAmount, 0.001)
    }

    @Test
    fun safeToSpendOversubscribedMonth() {
        val txs = listOf(
            TransactionEntity(accountId = 1, type = TransactionType.INCOME, amount = 3000.0, category = "Salary", merchant = "Job", timestamp = ts(2026, 11, 1))
        )
        val bills = listOf(
            CommitmentEntity(id = 1, kind = CommitmentKind.INSTALLMENT, title = "Car", amount = 4500.0, dueDay = 28)
        )
        val res = calculateSafeToSpend(txs, bills, year = 2026, monthZeroBased = 11, dayOfMonth = 20, maxDayInMonth = 31)
        assertTrue(res.isOversubscribed)
        assertEquals(1500.0, res.oversubscribedBy, 0.001)
        assertEquals(0.0, res.dailyAmount, 0.001)
    }

    @Test
    fun safeToSpendLastDayOfMonth() {
        val txs = listOf(
            TransactionEntity(accountId = 1, type = TransactionType.INCOME, amount = 1000.0, category = "Salary", merchant = "Job", timestamp = ts(2026, 11, 5)),
            TransactionEntity(accountId = 1, type = TransactionType.EXPENSE, amount = 600.0, category = "Food", merchant = "Cafe", timestamp = ts(2026, 11, 15))
        )
        val res = calculateSafeToSpend(txs, emptyList(), year = 2026, monthZeroBased = 11, dayOfMonth = 31, maxDayInMonth = 31)
        assertEquals(1, res.daysLeft)
        assertEquals(400.0, res.dailyAmount, 0.001)
    }

    @Test
    fun safeToSpendNoIncomeUsesZero() {
        val txs = listOf(
            TransactionEntity(accountId = 1, type = TransactionType.EXPENSE, amount = 500.0, category = "Food", merchant = "Cafe", timestamp = ts(2026, 11, 10))
        )
        val res = calculateSafeToSpend(txs, emptyList(), year = 2026, monthZeroBased = 11, dayOfMonth = 20, maxDayInMonth = 31)
        assertTrue(res.isOversubscribed)
        assertEquals(500.0, res.oversubscribedBy, 0.001)
    }

    @Test
    fun detectsRecurringThreeMonthSubscription() {
        val now = ts(2026, 11, 20)
        val txs = listOf(
            TransactionEntity(accountId = 1, type = TransactionType.EXPENSE, amount = 149.0, category = "Entertainment", merchant = "Netflix", timestamp = ts(2026, 9, 15)),
            TransactionEntity(accountId = 1, type = TransactionType.EXPENSE, amount = 149.0, category = "Entertainment", merchant = "Netflix", timestamp = ts(2026, 10, 14)),
            TransactionEntity(accountId = 1, type = TransactionType.EXPENSE, amount = 149.0, category = "Entertainment", merchant = "Netflix", timestamp = ts(2026, 11, 16)),
            // One-off noise in the same month should not trigger detection
            TransactionEntity(accountId = 1, type = TransactionType.EXPENSE, amount = 80.0, category = "Food", merchant = "CoffeeShop", timestamp = ts(2026, 11, 2)),
            TransactionEntity(accountId = 1, type = TransactionType.EXPENSE, amount = 80.0, category = "Food", merchant = "CoffeeShop", timestamp = ts(2026, 11, 5)),
            TransactionEntity(accountId = 1, type = TransactionType.EXPENSE, amount = 80.0, category = "Food", merchant = "CoffeeShop", timestamp = ts(2026, 11, 9))
        )
        val found = detectSubscriptions(txs, emptyList(), nowMillis = now)
        assertEquals(1, found.size)
        assertEquals("Netflix", found.first().merchant)
        assertEquals(149.0, found.first().amount, 0.001)
        assertEquals(3, found.first().distinctMonths)
    }

    @Test
    fun ignoresAlreadyTrackedSubscription() {
        val now = ts(2026, 11, 20)
        val txs = listOf(
            TransactionEntity(accountId = 1, type = TransactionType.EXPENSE, amount = 149.0, category = "Entertainment", merchant = "Netflix", timestamp = ts(2026, 9, 15)),
            TransactionEntity(accountId = 1, type = TransactionType.EXPENSE, amount = 149.0, category = "Entertainment", merchant = "Netflix", timestamp = ts(2026, 10, 15)),
            TransactionEntity(accountId = 1, type = TransactionType.EXPENSE, amount = 149.0, category = "Entertainment", merchant = "Netflix", timestamp = ts(2026, 11, 15))
        )
        val existing = listOf(
            CommitmentEntity(kind = CommitmentKind.SUBSCRIPTION, title = "Netflix", amount = 149.0, dueDay = 15)
        )
        assertTrue(detectSubscriptions(txs, existing, nowMillis = now).isEmpty())
    }
}

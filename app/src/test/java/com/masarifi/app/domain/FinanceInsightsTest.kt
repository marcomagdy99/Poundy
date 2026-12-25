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
        assertEquals(50829L, TransactionParser.extractReportedBalance("تم خصم مبلغ 150 جنيه. رصيدك الحالي: 508.29 جنيه")!!)
        assertEquals(1483873L, TransactionParser.extractReportedBalance("Purchase EGP 250 at Carrefour. Avail Bal: EGP 14,838.73")!!)
        assertNull(TransactionParser.extractReportedBalance("Purchase EGP 250 at Carrefour"))
    }

    @Test
    fun safeToSpendNormalMonth() {
        val txs = listOf(
            TransactionEntity(accountId = 1, type = TransactionType.INCOME, amount = 1000000L, category = "Salary", merchant = "Job", timestamp = ts(2026, 11, 1)),
            TransactionEntity(accountId = 1, type = TransactionType.EXPENSE, amount = 200000L, category = "Food", merchant = "Store", timestamp = ts(2026, 11, 10))
        )
        val bills = listOf(
            CommitmentEntity(id = 1, kind = CommitmentKind.SUBSCRIPTION, title = "Rent", amount = 300000L, dueDay = 25)
        )
        val res = calculateSafeToSpend(txs, bills, year = 2026, monthZeroBased = 11, dayOfMonth = 22, maxDayInMonth = 31)
        assertFalse(res.isOversubscribed)
        assertEquals(10, res.daysLeft)
        assertEquals(50000L, res.dailyAmount)
    }

    @Test
    fun safeToSpendOversubscribedMonth() {
        val txs = listOf(
            TransactionEntity(accountId = 1, type = TransactionType.INCOME, amount = 300000L, category = "Salary", merchant = "Job", timestamp = ts(2026, 11, 1))
        )
        val bills = listOf(
            CommitmentEntity(id = 1, kind = CommitmentKind.INSTALLMENT, title = "Car", amount = 450000L, dueDay = 28)
        )
        val res = calculateSafeToSpend(txs, bills, year = 2026, monthZeroBased = 11, dayOfMonth = 20, maxDayInMonth = 31)
        assertTrue(res.isOversubscribed)
        assertEquals(150000L, res.oversubscribedBy)
        assertEquals(0L, res.dailyAmount)
    }

    @Test
    fun safeToSpendLastDayOfMonth() {
        val txs = listOf(
            TransactionEntity(accountId = 1, type = TransactionType.INCOME, amount = 100000L, category = "Salary", merchant = "Job", timestamp = ts(2026, 11, 5)),
            TransactionEntity(accountId = 1, type = TransactionType.EXPENSE, amount = 60000L, category = "Food", merchant = "Cafe", timestamp = ts(2026, 11, 15))
        )
        val res = calculateSafeToSpend(txs, emptyList(), year = 2026, monthZeroBased = 11, dayOfMonth = 31, maxDayInMonth = 31)
        assertEquals(1, res.daysLeft)
        assertEquals(40000L, res.dailyAmount)
    }

    @Test
    fun safeToSpendNoIncomeUsesZero() {
        val txs = listOf(
            TransactionEntity(accountId = 1, type = TransactionType.EXPENSE, amount = 50000L, category = "Food", merchant = "Cafe", timestamp = ts(2026, 11, 10))
        )
        val res = calculateSafeToSpend(txs, emptyList(), year = 2026, monthZeroBased = 11, dayOfMonth = 20, maxDayInMonth = 31)
        assertTrue(res.isOversubscribed)
        assertEquals(50000L, res.oversubscribedBy)
    }

    @Test
    fun detectsRecurringThreeMonthSubscription() {
        val now = ts(2026, 11, 20)
        val txs = listOf(
            TransactionEntity(accountId = 1, type = TransactionType.EXPENSE, amount = 14900L, category = "Entertainment", merchant = "Netflix", timestamp = ts(2026, 9, 15)),
            TransactionEntity(accountId = 1, type = TransactionType.EXPENSE, amount = 14900L, category = "Entertainment", merchant = "Netflix", timestamp = ts(2026, 10, 14)),
            TransactionEntity(accountId = 1, type = TransactionType.EXPENSE, amount = 14900L, category = "Entertainment", merchant = "Netflix", timestamp = ts(2026, 11, 16)),
            // One-off noise in the same month should not trigger detection
            TransactionEntity(accountId = 1, type = TransactionType.EXPENSE, amount = 8000L, category = "Food", merchant = "CoffeeShop", timestamp = ts(2026, 11, 2)),
            TransactionEntity(accountId = 1, type = TransactionType.EXPENSE, amount = 8000L, category = "Food", merchant = "CoffeeShop", timestamp = ts(2026, 11, 5)),
            TransactionEntity(accountId = 1, type = TransactionType.EXPENSE, amount = 8000L, category = "Food", merchant = "CoffeeShop", timestamp = ts(2026, 11, 9))
        )
        val found = detectSubscriptions(txs, emptyList(), nowMillis = now)
        assertEquals(1, found.size)
        assertEquals("Netflix", found.first().merchant)
        assertEquals(14900L, found.first().amount)
        assertEquals(3, found.first().distinctMonths)
    }

    @Test
    fun ignoresAlreadyTrackedSubscription() {
        val now = ts(2026, 11, 20)
        val txs = listOf(
            TransactionEntity(accountId = 1, type = TransactionType.EXPENSE, amount = 14900L, category = "Entertainment", merchant = "Netflix", timestamp = ts(2026, 9, 15)),
            TransactionEntity(accountId = 1, type = TransactionType.EXPENSE, amount = 14900L, category = "Entertainment", merchant = "Netflix", timestamp = ts(2026, 10, 15)),
            TransactionEntity(accountId = 1, type = TransactionType.EXPENSE, amount = 14900L, category = "Entertainment", merchant = "Netflix", timestamp = ts(2026, 11, 15))
        )
        val existing = listOf(
            CommitmentEntity(kind = CommitmentKind.SUBSCRIPTION, title = "Netflix", amount = 14900L, dueDay = 15)
        )
        assertTrue(detectSubscriptions(txs, existing, nowMillis = now).isEmpty())
    }
}

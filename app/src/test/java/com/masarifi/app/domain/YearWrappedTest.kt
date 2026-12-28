package com.masarifi.app.domain

import com.masarifi.app.data.model.TransactionEntity
import com.masarifi.app.data.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class YearWrappedTest {
    private fun ts(year: Int, month: Int, day: Int): Long =
        Calendar.getInstance().apply {
            set(year, month, day, 12, 0, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    private fun tx(type: TransactionType, amount: Long, category: String, merchant: String, at: Long) =
        TransactionEntity(accountId = 1, type = type, amount = amount, category = category, merchant = merchant, timestamp = at)

    @Test fun totalsExcludeTransfersAndAdjustments() {
        val txs = listOf(
            tx(TransactionType.EXPENSE, 10_000, "Groceries", "Market A", ts(2026, 0, 5)),
            tx(TransactionType.EXPENSE, 5_000, "Groceries", "Market A", ts(2026, 2, 5)),
            tx(TransactionType.EXPENSE, 3_000, "Bills", "ISP", ts(2026, 2, 6)),
            tx(TransactionType.INCOME, 100_000, "Salary", "Employer", ts(2026, 0, 1)),
            tx(TransactionType.TRANSFER, 50_000, "Transfer", "Own account", ts(2026, 0, 2)),
            tx(TransactionType.ADJUSTMENT, 700, "Adjustment", "Correction", ts(2026, 0, 3)),
            tx(TransactionType.EXPENSE, 99_000, "Food", "Old", ts(2025, 5, 1))
        )
        val w = computeYearWrapped(txs, 2026, now = ts(2026, 11, 31))
        assertEquals(18_000L, w.totalSpent)
        assertEquals(100_000L, w.totalReceived)
        assertEquals(82_000L, w.net)
        assertEquals(listOf("Groceries" to 15_000L, "Bills" to 3_000L), w.topCategories)
        assertEquals(0, w.biggestMonth)
        assertEquals(10_000L, w.biggestMonthSpent)
        assertEquals("Market A", w.topMerchant)
        assertEquals(4, w.transactionCount)
        assertEquals(listOf(2026, 2025), wrappedYears(txs))
    }

    @Test fun emptyYearIsZeros() {
        val w = computeYearWrapped(emptyList(), 2026)
        assertEquals(0L, w.totalSpent)
        assertEquals(null, w.biggestMonth)
        assertEquals(null, w.topMerchant)
    }
}

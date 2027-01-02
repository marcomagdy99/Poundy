package com.masarifi.app.domain

import com.masarifi.app.data.model.TransactionEntity
import com.masarifi.app.data.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class StatsInsightsTest {

    @Test
    fun computesMonthComparisonDailyAvgAndHighestExpense() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val monthStart = cal.timeInMillis
        val now = monthStart + 4L * 86_400_000L // day 5
        val prevDay = monthStart - 5L * 86_400_000L

        val txs = listOf(
            TransactionEntity(id = 1, accountId = 1, type = TransactionType.EXPENSE, amount = 10000L, category = "Food", merchant = "A", timestamp = prevDay),
            TransactionEntity(id = 2, accountId = 1, type = TransactionType.EXPENSE, amount = 5000L, category = "Food", merchant = "B", timestamp = monthStart + 1000L),
            TransactionEntity(id = 3, accountId = 1, type = TransactionType.EXPENSE, amount = 15000L, category = "Bills", merchant = "Electric", timestamp = monthStart + 86_400_000L)
        )
        val summary = computeStatsSummary(txs, monthStart, now)
        assertEquals(20000L, summary.currentSpent)
        assertEquals(10000L, summary.previousSpent)
        assertEquals(10000L, summary.deltaAmount)
        assertEquals(100, summary.deltaPercent)
        assertEquals(4000L, summary.dailyAverage) // 20000 / 5 days
        assertEquals("Electric", summary.highestExpense?.merchant)
    }

    @Test
    fun computesBackwardBalanceSeries() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 10, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val txs = listOf(
            TransactionEntity(id = 1, accountId = 1, type = TransactionType.EXPENSE, amount = 5000L, category = "Food", merchant = "Cafe", timestamp = now)
        )
        val series = computeBalanceSeries(txs, currentBalance = 15000L, days = 3, nowMillis = now)
        assertEquals(3, series.size)
        assertEquals(200.0, series[1].second, 0.01) // day before spent 50 EGP -> balance was 200 EGP
        assertEquals(150.0, series[2].second, 0.01) // today balance is 150 EGP
    }

    @Test
    fun carryOverAddsOnlyPositiveUnusedRemainder() {
        assertEquals(13000L, effectiveBudgetLimit(10000L, 7000L, carryOverEnabled = true))
        assertEquals(10000L, effectiveBudgetLimit(10000L, 12000L, carryOverEnabled = true))
        assertEquals(10000L, effectiveBudgetLimit(10000L, 7000L, carryOverEnabled = false))
    }

    @Test
    fun budgetAlertThresholdsWork() {
        assertEquals(0, budgetAlertLevel(0.49))
        assertEquals(50, budgetAlertLevel(0.5))
        assertEquals(80, budgetAlertLevel(0.8))
        assertEquals(100, budgetAlertLevel(1.0))
    }

    @Test
    fun hashPinIsDeterministicAndNotPlaintext() {
        val h1 = hashPin("1234")
        val h2 = hashPin("1234")
        assertEquals(h1, h2)
        assertNotEquals("1234", h1)
        assertTrue(h1.length == 64)
        assertEquals("", hashPin(""))
    }
}

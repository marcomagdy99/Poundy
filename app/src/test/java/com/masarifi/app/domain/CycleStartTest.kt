package com.masarifi.app.domain

import com.masarifi.app.data.model.TransactionEntity
import com.masarifi.app.data.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class CycleStartTest {
    private fun ts(year: Int, month: Int, day: Int, hour: Int = 12): Long =
        Calendar.getInstance().apply {
            set(year, month, day, hour, 0, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    private fun tx(type: TransactionType, category: String, at: Long) =
        TransactionEntity(accountId = 1, type = type, amount = 100_000, category = category, merchant = "X", timestamp = at)

    @Test fun fixedModeUsesStartDay() {
        assertEquals(ts(2026, 11, 25, 0), cycleStartMillis(emptyList(), false, 25, ts(2026, 11, 28)))
        assertEquals(ts(2026, 10, 25, 0), cycleStartMillis(emptyList(), false, 25, ts(2026, 11, 10)))
    }

    @Test fun salaryModeStartsOnSalaryDay() {
        val txs = listOf(
            tx(TransactionType.INCOME, "Salary", ts(2026, 10, 27, 9)),
            tx(TransactionType.INCOME, "Salary", ts(2026, 11, 26, 9)),
            tx(TransactionType.INCOME, "Bonus", ts(2026, 11, 27, 9)),
            tx(TransactionType.EXPENSE, "Salary", ts(2026, 11, 28, 9))
        )
        assertEquals(ts(2026, 11, 26, 0), cycleStartMillis(txs, true, 1, ts(2026, 11, 28)))
    }

    @Test fun salaryModeFallsBackWhenNoRecentSalary() {
        val old = listOf(tx(TransactionType.INCOME, "Salary", ts(2026, 8, 1)))
        assertEquals(ts(2026, 11, 1, 0), cycleStartMillis(old, true, 1, ts(2026, 11, 28)))
        assertEquals(ts(2026, 11, 1, 0), cycleStartMillis(emptyList(), true, 1, ts(2026, 11, 28)))
    }
}

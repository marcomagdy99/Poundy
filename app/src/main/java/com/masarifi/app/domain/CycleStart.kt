package com.masarifi.app.domain

import com.masarifi.app.data.model.TransactionEntity
import com.masarifi.app.data.model.TransactionType
import java.util.Calendar

private const val MAX_SALARY_CYCLE_AGE_MS = 45L * 86_400_000L

fun fixedCycleStartMillis(startDay: Int, now: Long = System.currentTimeMillis()): Long {
    val cal = Calendar.getInstance().apply { timeInMillis = now }
    val safeDay = startDay.coerceIn(1, 28)
    if (cal.get(Calendar.DAY_OF_MONTH) < safeDay) cal.add(Calendar.MONTH, -1)
    cal.set(Calendar.DAY_OF_MONTH, safeDay)
    cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

/**
 * Start of the current money cycle. In salary mode the cycle starts on the day the
 * most recent Salary income arrived; if none arrived in the last 45 days (or salary
 * mode is off) it falls back to the fixed start day.
 */
fun cycleStartMillis(
    transactions: List<TransactionEntity>,
    salaryMode: Boolean,
    fixedStartDay: Int,
    now: Long = System.currentTimeMillis()
): Long {
    if (!salaryMode) return fixedCycleStartMillis(fixedStartDay, now)
    val lastSalary = transactions
        .filter {
            it.type == TransactionType.INCOME &&
                it.category.equals("Salary", ignoreCase = true) &&
                it.timestamp <= now
        }
        .maxByOrNull { it.timestamp }
    if (lastSalary == null || now - lastSalary.timestamp > MAX_SALARY_CYCLE_AGE_MS) {
        return fixedCycleStartMillis(fixedStartDay, now)
    }
    val cal = Calendar.getInstance().apply { timeInMillis = lastSalary.timestamp }
    cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

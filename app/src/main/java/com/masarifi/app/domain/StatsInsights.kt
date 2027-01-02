package com.masarifi.app.domain

import com.masarifi.app.data.model.TransactionEntity
import com.masarifi.app.data.model.TransactionType
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class StatsSummary(
    val currentSpent: Long,
    val previousSpent: Long,
    val deltaAmount: Long,
    val deltaPercent: Int,
    val dailyAverage: Long,
    val highestExpense: TransactionEntity?
)

/**
 * Pure Kotlin stats math: compares current cycle vs previous cycle, computes daily average
 * spending and the single highest expense.
 */
fun computeStatsSummary(
    transactions: List<TransactionEntity>,
    currentStartMillis: Long,
    nowMillis: Long = System.currentTimeMillis()
): StatsSummary {
    val prevCal = Calendar.getInstance().apply {
        timeInMillis = currentStartMillis
        add(Calendar.MONTH, -1)
    }
    val prevStartMillis = prevCal.timeInMillis

    val currentExpenses = transactions.filter {
        it.timestamp >= currentStartMillis && it.timestamp <= nowMillis && it.type == TransactionType.EXPENSE
    }
    val prevExpenses = transactions.filter {
        it.timestamp >= prevStartMillis && it.timestamp < currentStartMillis && it.type == TransactionType.EXPENSE
    }

    val currentSpent = currentExpenses.sumOf { it.amount }
    val previousSpent = prevExpenses.sumOf { it.amount }
    val deltaAmount = currentSpent - previousSpent
    val deltaPercent = if (previousSpent > 0L) {
        ((deltaAmount.toDouble() / previousSpent.toDouble()) * 100.0).toInt()
    } else {
        0
    }
    val elapsedDays = (((nowMillis - currentStartMillis).coerceAtLeast(0L)) / 86_400_000L + 1L).coerceAtLeast(1L)
    val dailyAverage = currentSpent / elapsedDays
    val highestExpense = currentExpenses.maxByOrNull { it.amount }

    return StatsSummary(
        currentSpent = currentSpent,
        previousSpent = previousSpent,
        deltaAmount = deltaAmount,
        deltaPercent = deltaPercent,
        dailyAverage = dailyAverage,
        highestExpense = highestExpense
    )
}

/**
 * Reconstructs daily closing balance over the last [days] days backward from [currentBalance]
 * (values returned in EGP as Double for charting).
 */
fun computeBalanceSeries(
    transactions: List<TransactionEntity>,
    currentBalance: Long,
    days: Int = 14,
    nowMillis: Long = System.currentTimeMillis()
): List<Pair<String, Double>> {
    val safeDays = days.coerceAtLeast(2)
    val cal = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val dayFmt = SimpleDateFormat("d/M", Locale.US)
    val dayStarts = (safeDays - 1 downTo 0).map { offset ->
        (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -offset) }.timeInMillis
    }
    var running = currentBalance
    val result = ArrayDeque<Pair<String, Double>>(safeDays)
    for (i in dayStarts.lastIndex downTo 0) {
        val start = dayStarts[i]
        val end = start + 86_400_000L
        result.addFirst(dayFmt.format(java.util.Date(start)) to (running.toDouble() / 100.0))
        // Undo this day's net effect to walk backward to the previous day's closing balance.
        val dayNet = transactions.filter { it.timestamp in start until end }.sumOf { tx ->
            when (tx.type) {
                TransactionType.INCOME -> tx.amount
                TransactionType.EXPENSE -> -tx.amount
                TransactionType.ADJUSTMENT -> tx.amount
                TransactionType.TRANSFER -> 0L
            }
        }
        running -= dayNet
    }
    return result.toList()
}

/** Effective monthly budget limit when optional carry-over of last month's unused budget is enabled. */
fun effectiveBudgetLimit(baseLimit: Long, lastMonthSpent: Long, carryOverEnabled: Boolean): Long {
    if (!carryOverEnabled || baseLimit <= 0L) return baseLimit
    return baseLimit + (baseLimit - lastMonthSpent).coerceAtLeast(0L)
}

/** Returns budget warning threshold hit: 100, 80, 50, or 0. */
fun budgetAlertLevel(ratio: Double): Int = when {
    ratio >= 1.0 -> 100
    ratio >= 0.8 -> 80
    ratio >= 0.5 -> 50
    else -> 0
}

/** Salted SHA-256 hash for optional 4-digit fallback app PIN (never stores plaintext). */
fun hashPin(pin: String): String {
    val clean = pin.trim()
    if (clean.isEmpty()) return ""
    val digest = MessageDigest.getInstance("SHA-256")
        .digest(("poundy-pin-v1:$clean").toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
}

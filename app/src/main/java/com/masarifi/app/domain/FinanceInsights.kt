package com.masarifi.app.domain

import com.masarifi.app.data.model.CommitmentEntity
import com.masarifi.app.data.model.TransactionEntity
import com.masarifi.app.data.model.TransactionType
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

data class SafeToSpendResult(
    val dailyAmount: Double,
    val remainingPool: Double,
    val daysLeft: Int,
    val isOversubscribed: Boolean,
    val oversubscribedBy: Double
)

/**
 * Pure calculation for Feature 4: "Safe to spend" per day for the current month.
 * Formula: (incomeThisMonth - expensesThisMonth - remainingCommitments) / daysLeftInMonth.
 */
fun calculateSafeToSpend(
    transactions: List<TransactionEntity>,
    commitments: List<CommitmentEntity>,
    year: Int,
    monthZeroBased: Int,
    dayOfMonth: Int,
    maxDayInMonth: Int,
    expectedMonthlyIncome: Double? = null,
    paidCommitmentKeys: Set<String> = emptySet(),
    pausedCommitmentIds: Set<String> = emptySet()
): SafeToSpendResult {
    val daysLeft = (maxDayInMonth - dayOfMonth + 1).coerceAtLeast(1)
    val monthTag = "$year-${monthZeroBased + 1}"

    val cal = Calendar.getInstance()
    val monthTxs = transactions.filter { tx ->
        cal.timeInMillis = tx.timestamp
        cal.get(Calendar.YEAR) == year && cal.get(Calendar.MONTH) == monthZeroBased
    }
    val recordedIncome = monthTxs
        .filter { it.type == TransactionType.INCOME }
        .sumOf { it.amount }
    val recordedExpenses = monthTxs
        .filter { it.type == TransactionType.EXPENSE }
        .sumOf { it.amount }

    val baseIncome = if (recordedIncome > 0.0) recordedIncome else (expectedMonthlyIncome ?: 0.0)
    val remainingBills = commitments.filter { c ->
        !c.kind.isIncoming &&
            c.id.toString() !in pausedCommitmentIds &&
            "${c.id}:$monthTag" !in paidCommitmentKeys &&
            c.dueDay.coerceIn(1, maxDayInMonth) >= dayOfMonth
    }.sumOf { it.amountInEgp }

    val remainder = baseIncome - recordedExpenses - remainingBills
    return if (remainder < 0.0) {
        SafeToSpendResult(
            dailyAmount = 0.0,
            remainingPool = remainder,
            daysLeft = daysLeft,
            isOversubscribed = true,
            oversubscribedBy = -remainder
        )
    } else {
        SafeToSpendResult(
            dailyAmount = remainder / daysLeft,
            remainingPool = remainder,
            daysLeft = daysLeft,
            isOversubscribed = false,
            oversubscribedBy = 0.0
        )
    }
}

data class SubscriptionCandidate(
    val merchant: String,
    val amount: Double,
    val typicalDueDay: Int,
    val occurrences: Int,
    val distinctMonths: Int
)

/**
 * Pure detector for Feature 5: scans the last 90 days for the same merchant and same amount
 * appearing in 3+ distinct calendar months, near the same day of month (±5 days).
 */
fun detectSubscriptions(
    transactions: List<TransactionEntity>,
    existingCommitments: List<CommitmentEntity>,
    nowMillis: Long = System.currentTimeMillis()
): List<SubscriptionCandidate> {
    val ninetyDaysAgo = nowMillis - 90L * 86_400_000L
    val existingKeys = existingCommitments.map { it.title.trim().lowercase(Locale.ROOT) }.toSet()
    val cal = Calendar.getInstance()

    val recentExpenses = transactions.filter { tx ->
        tx.type == TransactionType.EXPENSE &&
            tx.timestamp in ninetyDaysAgo..nowMillis &&
            tx.amount > 0.0 &&
            tx.merchant.isNotBlank()
    }

    val grouped = recentExpenses.groupBy { tx ->
        val mKey = tx.merchant.trim().lowercase(Locale.ROOT)
        val roundedAmount = (tx.amount * 100.0).toLong() / 100.0
        mKey to roundedAmount
    }

    return grouped.mapNotNull { (key, list) ->
        val (merchantKey, amount) = key
        if (merchantKey in existingKeys) return@mapNotNull null

        val monthAndDay = list.map { tx ->
            cal.timeInMillis = tx.timestamp
            Triple(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
        }
        val distinctMonths = monthAndDay.map { (y, m, _) -> y * 12 + m }.distinct()
        if (distinctMonths.size < 3) return@mapNotNull null

        val days = monthAndDay.map { (_, _, d) -> d }
        val avgDay = days.average().toInt().coerceIn(1, 28)
        val closeToSameDay = days.all { d ->
            val diff = abs(d - avgDay)
            diff <= 5 || diff >= 25 // handles month-end wrap (e.g. 29 vs 2)
        }
        if (!closeToSameDay) return@mapNotNull null

        SubscriptionCandidate(
            merchant = list.first().merchant.trim(),
            amount = amount,
            typicalDueDay = avgDay,
            occurrences = list.size,
            distinctMonths = distinctMonths.size
        )
    }.sortedByDescending { it.amount }
}

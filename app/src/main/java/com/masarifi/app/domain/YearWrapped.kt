package com.masarifi.app.domain

import com.masarifi.app.data.model.TransactionEntity
import com.masarifi.app.data.model.TransactionType
import java.util.Calendar

data class YearWrapped(
    val year: Int,
    val totalSpent: Long,
    val totalReceived: Long,
    val topCategories: List<Pair<String, Long>>,
    val biggestMonth: Int?, // 0-11
    val biggestMonthSpent: Long,
    val topMerchant: String?,
    val topMerchantSpent: Long,
    val transactionCount: Int,
    val averageDailySpend: Long
) {
    val net: Long get() = totalReceived - totalSpent
}

fun wrappedYears(transactions: List<TransactionEntity>): List<Int> =
    transactions.map { yearOf(it.timestamp) }.distinct().sortedDescending()

fun yearOf(timestamp: Long): Int =
    Calendar.getInstance().apply { timeInMillis = timestamp }.get(Calendar.YEAR)

/**
 * Spent = EXPENSE only, received = INCOME only, matching StatsScreen totals:
 * transfers and adjustments never count as spending or income.
 */
fun computeYearWrapped(transactions: List<TransactionEntity>, year: Int, now: Long = System.currentTimeMillis()): YearWrapped {
    val inYear = transactions.filter { yearOf(it.timestamp) == year }
    val expenses = inYear.filter { it.type == TransactionType.EXPENSE }
    val totalSpent = expenses.sumOf { it.amount }
    val totalReceived = inYear.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }

    val topCategories = expenses.groupBy { it.category }
        .mapValues { (_, list) -> list.sumOf { it.amount } }
        .entries.sortedByDescending { it.value }
        .take(5).map { it.key to it.value }

    val byMonth = expenses.groupBy {
        Calendar.getInstance().apply { timeInMillis = it.timestamp }.get(Calendar.MONTH)
    }.mapValues { (_, list) -> list.sumOf { it.amount } }
    val biggest = byMonth.entries.maxByOrNull { it.value }

    val byMerchant = expenses.filter { it.merchant.isNotBlank() }
        .groupBy { it.merchant.trim() }
        .mapValues { (_, list) -> list.sumOf { it.amount } }
    val topMerchant = byMerchant.entries.maxByOrNull { it.value }

    val daysElapsed = if (yearOf(now) == year) {
        Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.DAY_OF_YEAR)
    } else if (isLeapYear(year)) 366 else 365

    return YearWrapped(
        year = year,
        totalSpent = totalSpent,
        totalReceived = totalReceived,
        topCategories = topCategories,
        biggestMonth = biggest?.key,
        biggestMonthSpent = biggest?.value ?: 0L,
        topMerchant = topMerchant?.key,
        topMerchantSpent = topMerchant?.value ?: 0L,
        transactionCount = inYear.count {
            it.type == TransactionType.EXPENSE || it.type == TransactionType.INCOME
        },
        averageDailySpend = if (daysElapsed > 0) totalSpent / daysElapsed else 0L
    )
}

private fun isLeapYear(year: Int): Boolean =
    (year % 4 == 0 && year % 100 != 0) || year % 400 == 0

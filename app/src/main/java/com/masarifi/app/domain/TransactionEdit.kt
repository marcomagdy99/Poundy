package com.masarifi.app.domain

import com.masarifi.app.data.model.TransactionEntity
import com.masarifi.app.data.model.TransactionType

/** Balance effect of a transaction: accountId -> delta applied to that account's balance. */
fun transactionBalanceEffects(tx: TransactionEntity): Map<Long, Long> = when (tx.type) {
    TransactionType.EXPENSE -> mapOf(tx.accountId to -tx.amount)
    TransactionType.INCOME, TransactionType.ADJUSTMENT -> mapOf(tx.accountId to tx.amount)
    TransactionType.TRANSFER -> buildMap {
        put(tx.accountId, -tx.amount)
        tx.toAccountId?.let { put(it, (get(it) ?: 0L) + tx.amount) }
    }
}

/**
 * Net balance change per account when [old] is edited into [new]:
 * revert the old effect, apply the new one. Zero deltas are dropped.
 */
fun editBalanceDeltas(old: TransactionEntity, new: TransactionEntity): Map<Long, Long> {
    val deltas = mutableMapOf<Long, Long>()
    transactionBalanceEffects(old).forEach { (id, delta) -> deltas[id] = (deltas[id] ?: 0L) - delta }
    transactionBalanceEffects(new).forEach { (id, delta) -> deltas[id] = (deltas[id] ?: 0L) + delta }
    return deltas.filterValues { it != 0L }
}

package com.masarifi.app.domain

import com.masarifi.app.data.model.AccountEntity

/** User-chosen account tile order, stored as a CSV of account ids in DataStore. */
fun parseAccountOrder(csv: String): List<Long> =
    csv.split(",").mapNotNull { it.trim().toLongOrNull() }.distinct()

/** Accounts in the saved order; accounts not in the order keep their natural order at the end. */
fun sortAccountsByOrder(accounts: List<AccountEntity>, orderCsv: String): List<AccountEntity> {
    val order = parseAccountOrder(orderCsv)
    if (order.isEmpty()) return accounts
    val rank = order.withIndex().associate { (index, id) -> id to index }
    return accounts.sortedWith(compareBy({ rank[it.id] ?: Int.MAX_VALUE }, { accounts.indexOf(it) }))
}

/** Returns the new order CSV after moving [accountId] one step in [direction] (-1 up, +1 down). */
fun moveAccountInOrder(accounts: List<AccountEntity>, orderCsv: String, accountId: Long, direction: Int): String {
    val ids = sortAccountsByOrder(accounts, orderCsv).map { it.id }.toMutableList()
    val index = ids.indexOf(accountId)
    if (index < 0) return ids.joinToString(",")
    val target = index + direction
    if (target !in ids.indices) return ids.joinToString(",")
    val moved = ids.removeAt(index)
    ids.add(target, moved)
    return ids.joinToString(",")
}

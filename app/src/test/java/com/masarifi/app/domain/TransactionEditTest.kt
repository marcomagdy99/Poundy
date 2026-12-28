package com.masarifi.app.domain

import com.masarifi.app.data.model.TransactionEntity
import com.masarifi.app.data.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionEditTest {

    private fun tx(
        type: TransactionType,
        amount: Long,
        accountId: Long = 1L,
        toAccountId: Long? = null
    ) = TransactionEntity(
        id = 7L, accountId = accountId, toAccountId = toAccountId,
        type = type, amount = amount, category = "Food", merchant = "Shop"
    )

    @Test
    fun amountChangeOnlyAppliesDifference() {
        val deltas = editBalanceDeltas(tx(TransactionType.EXPENSE, 10000), tx(TransactionType.EXPENSE, 15000))
        assertEquals(mapOf(1L to -5000L), deltas)
    }

    @Test
    fun expenseToIncomeRevertsAndApplies() {
        val deltas = editBalanceDeltas(tx(TransactionType.EXPENSE, 1500), tx(TransactionType.INCOME, 1500))
        assertEquals(mapOf(1L to 3000L), deltas)
    }

    @Test
    fun accountChangeMovesEffect() {
        val deltas = editBalanceDeltas(
            tx(TransactionType.EXPENSE, 2000, accountId = 1L),
            tx(TransactionType.EXPENSE, 2000, accountId = 2L)
        )
        assertEquals(mapOf(1L to 2000L, 2L to -2000L), deltas)
    }

    @Test
    fun transferDestinationChange() {
        val deltas = editBalanceDeltas(
            tx(TransactionType.TRANSFER, 5000, accountId = 1L, toAccountId = 2L),
            tx(TransactionType.TRANSFER, 5000, accountId = 1L, toAccountId = 3L)
        )
        assertEquals(mapOf(2L to -5000L, 3L to 5000L), deltas)
    }

    @Test
    fun expenseToTransfer() {
        val deltas = editBalanceDeltas(
            tx(TransactionType.EXPENSE, 5000, accountId = 1L),
            tx(TransactionType.TRANSFER, 5000, accountId = 1L, toAccountId = 2L)
        )
        assertEquals(mapOf(2L to 5000L), deltas)
    }

    @Test
    fun noChangeNoDeltas() {
        assertTrue(editBalanceDeltas(tx(TransactionType.INCOME, 900), tx(TransactionType.INCOME, 900)).isEmpty())
    }
}

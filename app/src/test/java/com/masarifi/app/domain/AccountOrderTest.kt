package com.masarifi.app.domain

import com.masarifi.app.data.model.AccountEntity
import com.masarifi.app.data.model.AccountType
import org.junit.Assert.assertEquals
import org.junit.Test

class AccountOrderTest {

    private fun account(id: Long) =
        AccountEntity(id = id, name = "A$id", bankKey = "cash", type = AccountType.CASH, balance = 0L)

    private val accounts = listOf(account(1), account(2), account(3))

    @Test
    fun emptyOrderKeepsNaturalOrder() {
        assertEquals(listOf(1L, 2L, 3L), sortAccountsByOrder(accounts, "").map { it.id })
    }

    @Test
    fun savedOrderWinsAndNewAccountsGoLast() {
        assertEquals(listOf(3L, 1L, 2L), sortAccountsByOrder(accounts, "3,1").map { it.id })
    }

    @Test
    fun unknownIdsInOrderAreIgnored() {
        assertEquals(listOf(2L, 1L, 3L), sortAccountsByOrder(accounts, "99,2").map { it.id })
    }

    @Test
    fun moveUpAndDownSwapNeighbours() {
        assertEquals("2,1,3", moveAccountInOrder(accounts, "", 2L, -1))
        assertEquals("1,3,2", moveAccountInOrder(accounts, "", 2L, 1))
    }

    @Test
    fun moveAtEdgeIsNoOp() {
        assertEquals("1,2,3", moveAccountInOrder(accounts, "", 1L, -1))
        assertEquals("1,2,3", moveAccountInOrder(accounts, "", 3L, 1))
    }
}

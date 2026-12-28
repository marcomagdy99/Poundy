package com.masarifi.app.parser

import com.masarifi.app.data.model.AccountEntity
import com.masarifi.app.data.model.AccountType
import org.junit.Assert.assertEquals
import org.junit.Test

class ConvertGuessTest {

    private val accounts = listOf(
        AccountEntity(id = 1, name = "Cash", bankKey = "cash", type = AccountType.CASH, balance = 0),
        AccountEntity(id = 2, name = "QNB", bankKey = "qnb", type = AccountType.BANK, balance = 0, last4 = "8276"),
        AccountEntity(id = 3, name = "QNB", bankKey = "qnb", type = AccountType.CREDIT_CARD, balance = 0, last4 = "1076")
    )

    @Test
    fun guessesQnbCreditPurchase() {
        val sms = "Your Credit Card ****1076 had a Successful transaction of EGP 289.6 @ELFERGANY MARKET, your available bal.EGP59745.4"
        val guess = guessConvertFields(sms, "QNB EGYPT", accounts)
        assertEquals("289.6", guess.amountText)
        assertEquals("ELFERGANY MARKET", guess.merchant)
        assertEquals(3L, guess.accountId)
        assertEquals("Groceries", guess.category)
    }

    @Test
    fun guessesArabicRechargeAmount() {
        val sms = "تم شحن خطك بمبلغ15.00ج بنجاح. رصيدك الحالى 10.66ج"
        val guess = guessConvertFields(sms, "Orange", accounts)
        assertEquals("15.00", guess.amountText)
    }
}

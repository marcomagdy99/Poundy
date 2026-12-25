package com.masarifi.app.parser

import com.masarifi.app.data.model.AccountEntity
import com.masarifi.app.data.model.AccountType
import com.masarifi.app.data.model.EgyptianPresets
import com.masarifi.app.data.model.IgnoredEntryEntity
import com.masarifi.app.data.model.MerchantRuleEntity
import com.masarifi.app.data.model.TransactionEntity
import com.masarifi.app.data.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionParserTest {
    private val rules = EgyptianPresets.defaultRules()
    private val accounts = listOf(
        AccountEntity(id = 1, name = "CIB Debit", bankKey = "cib", type = AccountType.BANK, balance = 10000.0, last4 = "1234", senderAliases = "CIB"),
        AccountEntity(id = 2, name = "Telda", bankKey = "telda", type = AccountType.PREPAID, balance = 2000.0, last4 = "5678", senderAliases = "Telda")
    )

    @Test
    fun blocksOtpMessages() {
        val result = TransactionParser.parse(
            sender = "CIB",
            body = "Your OTP verification code is 482910. Do not share this code.",
            packageName = "",
            rules = rules,
            accounts = accounts
        )
        assertTrue(result is ParseOutcome.Ignored)
    }

    @Test
    fun blocksArabicPromoMessages() {
        val result = TransactionParser.parse(
            sender = "VodafoneCash",
            body = "عرض خاص! خصم 50% على اشتراكك هذا الشهر",
            packageName = "",
            rules = rules,
            accounts = accounts
        )
        assertTrue(result is ParseOutcome.Ignored)
    }

    @Test
    fun parsesEnglishDebitWithLast4AndCategory() {
        val result = TransactionParser.parse(
            sender = "CIB",
            body = "Your card ending with 1234 was debited EGP 1,250.50 at Talabat.",
            packageName = "",
            rules = rules,
            accounts = accounts,
            timestamp = 1_700_000_000_000L
        )
        assertTrue(result is ParseOutcome.Matched)
        val matched = result as ParseOutcome.Matched
        assertEquals(TransactionType.EXPENSE, matched.type)
        assertEquals(1250.50, matched.amount, 0.001)
        assertEquals("1234", matched.last4)
        assertEquals(1L, matched.matchedAccountId)
        assertEquals("Food", matched.category)
    }

    @Test
    fun parsesArabicCredit() {
        val result = TransactionParser.parse(
            sender = "InstaPay",
            body = "تم إيداع مبلغ 5000 جنيه في حسابك عبر تحويل إليك من Ahmed",
            packageName = "com.egyptianbanks.instapay",
            rules = rules,
            accounts = accounts
        )
        assertTrue(result is ParseOutcome.Matched)
        val matched = result as ParseOutcome.Matched
        assertEquals(TransactionType.INCOME, matched.type)
        assertEquals(5000.0, matched.amount, 0.001)
    }

    @Test
    fun deduplicatesIdenticalFingerprintWithinWindow() {
        val ts = 1_700_000_000_000L
        val sms = TransactionParser.parse("CIB", "Card **1234 debited EGP 300.00 at Starbucks", "", rules, accounts, ts) as ParseOutcome.Matched
        val notif = TransactionParser.parse("CIB", "Card **1234 debited EGP 300.00 at Starbucks", "", rules, accounts, ts + 60_000L) as ParseOutcome.Matched
        assertEquals(sms.fingerprint, notif.fingerprint)
    }

    @Test
    fun parsesRealVodafoneCashDebitSms() {
        val vfAccounts = accounts + AccountEntity(
            id = 3,
            name = "Vodafone Cash",
            bankKey = "vfcash",
            type = AccountType.MOBILE_WALLET,
            balance = 658.29,
            last4 = "1475",
            senderAliases = "VF-Cash,VodafoneCash,Vodafone,فودافون كاش"
        )
        val sms = """
            تم خصم مبلغ 150 جنيه إلى رقم 01010381611 المسجل بإسم Ahmed Mohamed على رقم محفظتك 01090741475.
            رصيدك الحالي: 508.29 جنيه
            تاريخ العملية: 21:52 23-12-26
            رقم العملية: 027189347846
            تابع كل مصروفاتك من تاريخ المعاملات على أبلكيشن أنا فودافون http://vf.eg/vfcash
        """.trimIndent()
        val res = TransactionParser.parse(
            sender = "VF-Cash",
            body = sms,
            packageName = "",
            rules = rules,
            accounts = vfAccounts
        )
        assertTrue("Arabic debit SMS must not be dropped as a promo: $res", res is ParseOutcome.Matched)
        val matched = res as ParseOutcome.Matched
        assertEquals(TransactionType.EXPENSE, matched.type)
        assertEquals(150.0, matched.amount, 0.001)
        assertEquals("Ahmed Mohamed", matched.merchant)
        assertEquals(3L, matched.matchedAccountId)
        assertEquals("1475", matched.last4)
    }

    @Test
    fun parsesRealNbeDebitSms() {
        val res = TransactionParser.parse(
            sender = "NBE",
            body = "تم خصم مبلغ 250.00 جنيه من حسابك لدى CARREFOUR",
            packageName = "",
            rules = rules,
            accounts = accounts
        )
        assertTrue("Arabic debit SMS must not be dropped as a promo: $res", res is ParseOutcome.Matched)
        val matched = res as ParseOutcome.Matched
        assertEquals(TransactionType.EXPENSE, matched.type)
        assertEquals(250.0, matched.amount, 0.001)
        assertEquals("Groceries", matched.category)
    }

    @Test
    fun fingerprintCollapsesAlertsStraddlingTheFiveMinuteBucket() {
        val body = "Card **1234 debited EGP 300.00 at Starbucks"
        val first = TransactionParser.parse("CIB", body, "", rules, accounts, 1_700_000_090_000L) as ParseOutcome.Matched
        val second = TransactionParser.parse("CIB", body, "", rules, accounts, 1_700_000_150_000L) as ParseOutcome.Matched
        // 60s apart, but they land in different 5-minute buckets: the fingerprint must still match.
        assertEquals(first.fingerprint, second.fingerprint)
    }

    @Test
    fun fingerprintSeparatesDifferentMerchants() {
        val ts = 1_700_000_000_000L
        val coffee = TransactionParser.parse("CIB", "Card **1234 debited EGP 300.00 at Starbucks", "", rules, accounts, ts) as ParseOutcome.Matched
        val fuel = TransactionParser.parse("CIB", "Card **1234 debited EGP 300.00 at Chillout", "", rules, accounts, ts) as ParseOutcome.Matched
        assertTrue(coffee.fingerprint != fuel.fingerprint)
    }

    @Test
    fun detectsInternalTransferMatch() {
        val outgoing = TransactionEntity(
            id = 10,
            accountId = 1,
            type = TransactionType.EXPENSE,
            amount = 1500.0,
            category = "Other",
            merchant = "InstaPay",
            timestamp = 1_700_000_000_000L
        )
        val incoming = TransactionParser.parse(
            sender = "Telda",
            body = "You received EGP 1,500.00 on card 5678",
            packageName = "app.telda.android",
            rules = rules,
            accounts = accounts,
            timestamp = 1_700_000_060_000L
        ) as ParseOutcome.Matched

        val match = TransactionParser.findInternalTransferMatch(incoming, incomingAccountId = 2L, listOf(outgoing))
        assertNotNull(match)
        assertEquals(10L, match?.id)
    }

    @Test
    fun ignoresBlockedCardDigitsAndPhrases() {
        val ignored = listOf(
            IgnoredEntryEntity(value = "9999", isTextPhrase = false),
            IgnoredEntryEntity(value = "Platinum Card", isTextPhrase = true)
        )
        val byDigits = TransactionParser.parse("CIB", "Card ending 9999 debited EGP 100 at Cafe", "", rules, accounts, ignoredEntries = ignored)
        val byPhrase = TransactionParser.parse("CIB", "Platinum Card debited EGP 200 at Cafe", "", rules, accounts, ignoredEntries = ignored)
        assertTrue(byDigits is ParseOutcome.Ignored)
        assertTrue(byPhrase is ParseOutcome.Ignored)
    }

    @Test
    fun merchantRuleOverridesDefaultCategory() {
        val mRules = listOf(MerchantRuleEntity(merchantPattern = "kazyon", category = "Bills"))
        val res = TransactionParser.parse("CIB", "Card 1234 debited EGP 80 at Kazyon", "", rules, accounts, merchantRules = mRules) as ParseOutcome.Matched
        assertEquals("Bills", res.category)
    }

    @Test
    fun detectsAtmWithdrawal() {
        val res = TransactionParser.parse("NBE", "ATM cash withdrawal EGP 1000 from card 1234", "", rules, accounts) as ParseOutcome.Matched
        assertTrue(res.isAtmWithdrawal)
    }

    @Test
    fun parsesCibPurchaseTemplate() {
        val res = TransactionParser.parse(
            sender = "CIB",
            body = "Purchase of 1,250.00 EGP at TALABAT on card **1234",
            packageName = "",
            rules = rules,
            accounts = accounts
        ) as ParseOutcome.Matched
        assertEquals(TransactionType.EXPENSE, res.type)
        assertEquals(1250.0, res.amount, 0.001)
        assertEquals("TALABAT", res.merchant)
        assertEquals("1234", res.last4)
        assertEquals("Food", res.category)
    }

    @Test
    fun parsesInstaPayIncomingTemplate() {
        val res = TransactionParser.parse(
            sender = "InstaPay",
            body = "You have received EGP 2,500.00 from Ahmed Ali via InstaPay.",
            packageName = "com.egyptianbanks.instapay",
            rules = rules,
            accounts = accounts
        ) as ParseOutcome.Matched
        assertEquals(TransactionType.INCOME, res.type)
        assertEquals(2500.0, res.amount, 0.001)
        assertEquals("Ahmed Ali", res.merchant)
    }

    @Test
    fun parsesRealVodafoneCashIncomingSms() {
        val vfAccounts = accounts + AccountEntity(
            id = 3,
            name = "Vodafone Cash",
            bankKey = "vfcash",
            type = AccountType.MOBILE_WALLET,
            balance = 59.29,
            last4 = "1475",
            senderAliases = "VF-Cash,VodafoneCash,Vodafone,فودافون كاش"
        )
        val sms = """
            تم استلام مبلغ 599 جنيه من رقم 01110381611 المسجل بإسم Haba A Abouelela على رقم محفظتك 01090741475.
            رصيدك الحالي: 658.29 جنيه
            تاريخ العملية: 21:50 23-12-26
            رقم العملية: 027189347845
            تابع كل مصروفاتك من تاريخ المعاملات على أبلكيشن أنا فودافون http://vf.eg/vfcash
        """.trimIndent()
        val res = TransactionParser.parse(
            sender = "VF-Cash",
            body = sms,
            packageName = "",
            rules = rules,
            accounts = vfAccounts
        ) as ParseOutcome.Matched
        assertEquals(TransactionType.INCOME, res.type)
        assertEquals(599.0, res.amount, 0.001)
        assertEquals("Haba A Abouelela", res.merchant)
        assertEquals(3L, res.matchedAccountId)
        assertEquals("1475", res.last4)
    }

    @Test
    fun parsesAnaVodafoneAppNotification() {
        val vfAccounts = accounts + AccountEntity(
            id = 3,
            name = "Vodafone Cash",
            bankKey = "vfcash",
            type = AccountType.MOBILE_WALLET,
            balance = 59.29,
            last4 = "1475",
            senderAliases = "VF-Cash,VodafoneCash,Vodafone,Ana Vodafone,فودافون كاش"
        )
        val notif = "لقد استلمت مبلغ 599 جنيه على فودافون كاش من Haba A Abouelela ، برقم 01110381611"
        val res = TransactionParser.parse(
            sender = "Ana Vodafone",
            body = notif,
            packageName = "com.emeint.android.myservices",
            rules = rules,
            accounts = vfAccounts
        ) as ParseOutcome.Matched
        assertEquals(TransactionType.INCOME, res.type)
        assertEquals(599.0, res.amount, 0.001)
        assertEquals("Haba A Abouelela", res.merchant)
        assertEquals(3L, res.matchedAccountId)
    }
}

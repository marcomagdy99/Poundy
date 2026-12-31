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
        AccountEntity(id = 1, name = "CIB Debit", bankKey = "cib", type = AccountType.BANK, balance = 1000000L, last4 = "1234", senderAliases = "CIB"),
        AccountEntity(id = 2, name = "Telda", bankKey = "telda", type = AccountType.PREPAID, balance = 200000L, last4 = "5678", senderAliases = "Telda")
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
        assertEquals(125050L, matched.amount)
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
        assertEquals(500000L, matched.amount)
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
            balance = 65829L,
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
        assertEquals(15000L, matched.amount)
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
        assertEquals(25000L, matched.amount)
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
            amount = 150000L,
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
        assertEquals(125000L, res.amount)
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
        assertEquals(250000L, res.amount)
        assertEquals("Ahmed Ali", res.merchant)
    }

    @Test
    fun parsesRealVodafoneCashIncomingSms() {
        val vfAccounts = accounts + AccountEntity(
            id = 3,
            name = "Vodafone Cash",
            bankKey = "vfcash",
            type = AccountType.MOBILE_WALLET,
            balance = 5929L,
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
        assertEquals(59900L, res.amount)
        assertEquals("Haba A Abouelela", res.merchant)
        assertEquals(3L, res.matchedAccountId)
        assertEquals("1475", res.last4)
    }

    @Test
    fun parsesRealQnbCreditCardOrangeSms() {
        val qnbAccounts = accounts + AccountEntity(
            id = 4,
            name = "QNB",
            bankKey = "qnb",
            type = AccountType.BANK,
            balance = 500000L,
            last4 = "1234",
            senderAliases = "QNB,QNB Alahli,QNB EGYPT,QNBEgypt"
        )
        val sms = "Your Credit Card ****9876 had a Successful transaction of EGP 15 @Orange - Home Internet, your available bal.EGP 9000. For Inquiries call 19700."
        val res = TransactionParser.parse(
            sender = "QNB EGYPT",
            body = sms,
            packageName = "",
            rules = rules,
            accounts = qnbAccounts
        ) as ParseOutcome.Matched
        assertEquals(TransactionType.EXPENSE, res.type)
        assertEquals(1500L, res.amount)
        assertEquals("Orange - Home Internet", res.merchant)
        assertEquals("9876", res.last4)
        assertTrue(res.isCreditCard)
        assertEquals(null, res.matchedAccountId) // Must NOT be stolen by debit card 1234!
        assertEquals(900000L, res.reportedBalance)
    }

    @Test
    fun parsesQnbCreditPurchaseWithStaleStoredRule() {
        // Rule stored by an older app version: no "successful transaction" debit keyword.
        val staleRules = rules.map {
            if (it.bankName == "QNB") it.copy(
                debitKeywords = it.debitKeywords.replace("successful transaction,", "")
            ) else it
        }
        val withCredit = accounts + AccountEntity(
            id = 5, name = "QNB Credit Card", bankKey = "qnb",
            type = AccountType.CREDIT_CARD, balance = 900000L, creditLimit = 1000000L,
            last4 = "9876", senderAliases = "QNB EGYPT"
        )
        val sms = "Your Credit Card ****9876 had a Successful transaction of EGP 250.00 @ELFERGANY MARKET, your available bal.EGP8750. For Inquiries call 19700."
        val res = TransactionParser.parse("QNB EGYPT", sms, "", staleRules, withCredit) as ParseOutcome.Matched
        assertEquals(TransactionType.EXPENSE, res.type)
        assertEquals(25000L, res.amount)
        assertEquals("Groceries", res.category)
        assertEquals(5L, res.matchedAccountId)
        assertTrue(res.isCreditCard)
        assertEquals(875000L, res.reportedBalance)
    }

    @Test
    fun namesIpnCardPaymentAsTransferNotCardDigits() {
        val sms = "IPN transfer of EGP 50.00 credited to your Credit Card ****9876. Your available balance is EGP 9050."
        val res = TransactionParser.parse("QNB EGYPT", sms, "", rules, accounts) as ParseOutcome.Matched
        assertEquals("IPN Transfer", res.merchant)
        assertEquals("Transfer", res.category)
    }

    @Test
    fun ignoresOrangeLineRechargeConfirmation() {
        val sms = "تم شحن خطك بمبلغ15.00ج بنجاح. رصيدك الحالى  10.66ج .متنساش هدية الشحنة! كلم #012# او ادخل على My Orange واختار هديتك .."
        val res = TransactionParser.parse("Orange", sms, "", rules, accounts)
        assertTrue("carrier recharge confirmation must not double-count as a transaction: $res", res is ParseOutcome.Ignored)
    }

    @Test
    fun parsesQnbEzabyDotBalSms() {
        val qnbAccounts = accounts + AccountEntity(
            id = 4,
            name = "QNB",
            bankKey = "qnb",
            type = AccountType.BANK,
            balance = 500000L,
            last4 = "4321",
            senderAliases = "QNB,QNB Alahli,QNB EGYPT,QNBEgypt"
        )
        val sms = "Your Debit Card **4321 had a Successful transaction of EGP 200.50 @EZABY PH C082,your available bal.EGP4800.25 for lost/stolen card call 19700"
        val res = TransactionParser.parse(
            sender = "QNB EGYPT",
            body = sms,
            packageName = "",
            rules = rules,
            accounts = qnbAccounts
        ) as ParseOutcome.Matched
        assertEquals(TransactionType.EXPENSE, res.type)
        assertEquals(20050L, res.amount)
        assertEquals("EZABY PH C082", res.merchant)
        assertEquals("4321", res.last4)
        assertEquals(4L, res.matchedAccountId)
        assertEquals(480025L, res.reportedBalance)
    }

    @Test
    fun parsesQnbAtMerchantSms() {
        val qnbAccounts = accounts + AccountEntity(
            id = 4,
            name = "QNB",
            bankKey = "qnb",
            type = AccountType.BANK,
            balance = 500000L,
            last4 = "4321",
            senderAliases = "QNB,QNB Alahli,QNB EGYPT,QNBEgypt"
        )
        val sms = "Your Debit Card **4321 had a Successful transaction of EGP 40.25 @KAZYON,your balance is EGP 4,760.00"
        val res = TransactionParser.parse(
            sender = "QNB EGYPT",
            body = sms,
            packageName = "",
            rules = rules,
            accounts = qnbAccounts
        ) as ParseOutcome.Matched
        assertEquals(TransactionType.EXPENSE, res.type)
        assertEquals(4025L, res.amount)
        assertEquals("KAZYON", res.merchant)
        assertEquals("Groceries", res.category)
        assertEquals("4321", res.last4)
        assertEquals(4L, res.matchedAccountId)
        assertEquals(476000L, res.reportedBalance)
    }

    @Test
    fun parsesAnaVodafoneAppNotification() {
        val vfAccounts = accounts + AccountEntity(
            id = 3,
            name = "Vodafone Cash",
            bankKey = "vfcash",
            type = AccountType.MOBILE_WALLET,
            balance = 5929L,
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
        assertEquals(59900L, res.amount)
        assertEquals("Haba A Abouelela", res.merchant)
        assertEquals(3L, res.matchedAccountId)
    }

    @Test
    fun orangeBundleOfferIsNotATransactionOrNewBankSender() {
        // Real false positive reported from Orange012: a future subscription offer.
        val body = "ليك 300 ميجابـ3.0 جنيه صالحة لمدة3ايام. للاشتراك كلم #257# " +
            "ولو اشتركت من ابليكيشن اورنج هيجيلك هدية ببلاش من 012 https://myo.orange.eg/CYO"
        val res = TransactionParser.parse("Orange012", body, "", rules, accounts)
        assertTrue("offer must be ignored: $res", res is ParseOutcome.Ignored)
        assertTrue(TransactionParser.isPromotionalOffer(body))
        assertTrue(!TransactionParser.looksLikeTransactionAlert(body))
    }

    @Test
    fun telecomOffersFromOtherCarriersAreIgnored() {
        val offers = listOf(
            // Vodafone-style, Arabic-Indic digits
            "ليك ٥٠٠ ميجا بـ٥ جنيه صالحة لمدة ٧ أيام، للاشتراك اطلب #2000#",
            // Etisalat-style discount offer that bare خصم wording used to record as expense
            "خصم 50 جنيه على باقة الانترنت الجديدة، اشترك الان من خلال التطبيق واحصل على هدية",
            // WE-style
            "عرض خاص: 10 جيجا بـ20 جنيه صالحة لمدة شهر. للاشتراك كلم 111 او حمل التطبيق",
            // English offer
            "Special offer: get 5 GB for EGP 25, valid for 7 days. Subscribe now and get a free gift"
        )
        for (body in offers) {
            val res = TransactionParser.parse("Carrier", body, "", rules, accounts)
            assertTrue("offer must be ignored: $body -> $res", res is ParseOutcome.Ignored)
            assertTrue("offer must not nudge: $body", !TransactionParser.looksLikeTransactionAlert(body))
        }
    }

    @Test
    fun realOrangeCashDebitStillParses() {
        val body = "تم خصم مبلغ 100 جنيه من محفظة اورنج كاش. رصيدك الحالي: 250.50 جنيه. " +
            "رقم العملية: 123456789. تابع مصروفاتك من ابليكيشن اورنج https://myo.orange.eg"
        val res = TransactionParser.parse("OrangeCash", body, "", rules, accounts)
        assertTrue("executed wallet debit must parse: $res", res is ParseOutcome.Matched)
        assertEquals(10000L, (res as ParseOutcome.Matched).amount)
        assertTrue(!TransactionParser.isPromotionalOffer(body))
        assertTrue(TransactionParser.looksLikeTransactionAlert(body))
    }

    @Test
    fun realOrangeCashIncomingStillParses() {
        val body = "تم استلام مبلغ 300 جنيه على محفظة اورنج كاش من رقم 01234567890. رصيدك الحالي: 550 جنيه"
        val res = TransactionParser.parse("Orange012", body, "", rules, accounts)
        assertTrue("executed wallet credit must parse: $res", res is ParseOutcome.Matched)
        assertEquals(TransactionType.INCOME, (res as ParseOutcome.Matched).type)
        assertEquals(30000L, res.amount)
    }

    @Test
    fun executedSubscriptionRenewalIsNotAnOffer() {
        // A renewal that already charged the user mentions validity, but it did happen.
        val body = "تم تجديد باقتك وخصم 60 جنيه من رصيدك، الباقة صالحة لمدة 30 يوم"
        assertTrue(!TransactionParser.isPromotionalOffer(body))
        val res = TransactionParser.parse("Orange012", body, "", rules, accounts)
        assertTrue("executed renewal must parse: $res", res is ParseOutcome.Matched)
    }

    @Test
    fun unknownSenderExecutedAlertStillNudges() {
        val body = "Your account was debited EGP 750.00. Available balance is EGP 12,300.00"
        assertTrue(TransactionParser.looksLikeTransactionAlert(body))
        val arabic = "تم خصم ٤٥٠ جنيه من حسابك لدى متجر. رصيدك الحالي ٩٠٠ جنيه"
        assertTrue(TransactionParser.looksLikeTransactionAlert(arabic))
    }

    @Test
    fun dedupesBankIpnSmsWithInstaPayNotification() {
        val existingSms = com.masarifi.app.data.model.TransactionEntity(
            id = 10L,
            accountId = 1L,
            type = TransactionType.INCOME,
            amount = 15000L,
            category = "Transfer",
            merchant = "IPN Transfer",
            source = com.masarifi.app.data.model.TransactionSource.SMS,
            rawMessage = "Your account was credited EGP 150.00 IPN"
        )
        val incomingNotif = ParseOutcome.Matched(
            type = TransactionType.INCOME,
            amount = 15000L,
            bankName = "InstaPay",
            merchant = "sboshra10",
            category = "Income",
            last4 = null,
            matchedAccountId = null,
            matchedAccountName = null,
            fingerprint = "INCOME:150.00:instapay:sboshra10"
        )
        val dup = TransactionParser.findCrossSourceDuplicate(
            incoming = incomingNotif,
            incomingSource = com.masarifi.app.data.model.TransactionSource.NOTIFICATION,
            incomingRawText = "You have received 150.00 EGP from sboshra10@instapay",
            recentTransactions = listOf(existingSms)
        )
        assertEquals(10L, dup?.id)
        assertTrue(TransactionParser.isGenericTransferMerchant(existingSms.merchant))
        assertTrue(!TransactionParser.isGenericTransferMerchant(incomingNotif.merchant))
    }

    @Test
    fun doesNotDedupeSameSourceTransactions() {
        val existingSms = com.masarifi.app.data.model.TransactionEntity(
            id = 11L,
            accountId = 1L,
            type = TransactionType.INCOME,
            amount = 15000L,
            category = "Transfer",
            merchant = "IPN Transfer",
            source = com.masarifi.app.data.model.TransactionSource.SMS,
            rawMessage = "Your account was credited EGP 150.00 IPN"
        )
        val anotherSms = ParseOutcome.Matched(
            type = TransactionType.INCOME,
            amount = 15000L,
            bankName = "QNB",
            merchant = "IPN Transfer",
            category = "Transfer",
            last4 = null,
            matchedAccountId = 1L,
            matchedAccountName = "QNB",
            fingerprint = "INCOME:150.00:qnb:ipntransfer"
        )
        val dup = TransactionParser.findCrossSourceDuplicate(
            incoming = anotherSms,
            incomingSource = com.masarifi.app.data.model.TransactionSource.SMS,
            incomingRawText = "Your account was credited EGP 150.00 IPN",
            recentTransactions = listOf(existingSms)
        )
        assertEquals(null, dup)
    }

    @Test
    fun parsesQnbIpnTransferSentSms() {
        val sms = "IPN transfer sent with amount of EGP 4100.00 from 0758 on 31/12 at 03:07 PM. Ref# 1ab1f3e8. For more details call 19700."
        val res = TransactionParser.parse(
            sender = "QNB EGYPT",
            body = sms,
            packageName = "",
            rules = rules,
            accounts = accounts
        ) as ParseOutcome.Matched
        assertEquals(TransactionType.EXPENSE, res.type)
        assertEquals(410000L, res.amount)
        assertEquals("IPN Transfer", res.merchant)
        assertEquals("Transfer", res.category)
        assertEquals("0758", res.last4)
    }
}

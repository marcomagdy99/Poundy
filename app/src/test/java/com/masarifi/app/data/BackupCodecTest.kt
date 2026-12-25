package com.masarifi.app.data

import com.masarifi.app.data.model.AccountEntity
import com.masarifi.app.data.model.AccountType
import com.masarifi.app.data.model.CategoryBudgetEntity
import com.masarifi.app.data.model.CommitmentEntity
import com.masarifi.app.data.model.CommitmentKind
import com.masarifi.app.data.model.DebtEntity
import com.masarifi.app.data.model.IgnoredEntryEntity
import com.masarifi.app.data.model.IgnoredMessageEntity
import com.masarifi.app.data.model.MerchantRuleEntity
import com.masarifi.app.data.model.ParserRuleEntity
import com.masarifi.app.data.model.TransactionEntity
import com.masarifi.app.data.model.TransactionSource
import com.masarifi.app.data.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodecTest {

    private fun sampleData() = BackupData(
        schemaVersion = BackupCodec.SCHEMA_VERSION,
        accounts = listOf(
            AccountEntity(
                id = 11, name = "CIB Main", bankKey = "cib", type = AccountType.BANK,
                balance = 125075L, creditLimit = 0L, last4 = "4321",
                senderAliases = "CIB,Commercial International", colorHex = 0xFF123456,
                createdAt = 1_700_000_000_000, excludeFromTotal = true,
                lastReportedBalance = 130025L, lastReportedAt = 1_700_100_000_000
            ),
            AccountEntity(
                id = 12, name = "Cash", bankKey = "cash", type = AccountType.CASH,
                balance = 30000L, createdAt = 1_700_000_100_000
            )
        ),
        transactions = listOf(
            TransactionEntity(
                id = 21, accountId = 11, toAccountId = 12, type = TransactionType.TRANSFER,
                amount = 50050L, category = "Transfer", merchant = "ATM -> Cash Wallet",
                note = "سحب", source = TransactionSource.SMS,
                rawMessage = "تم سحب 500.50 جنيه", fingerprint = "fp-abc",
                linkedTransferId = 22, timestamp = 1_700_200_000_000,
                photoUri = "content://media/1", tripTag = "Alex", reportedBalance = 75025L
            ),
            TransactionEntity(
                id = 22, accountId = 12, toAccountId = 11, type = TransactionType.TRANSFER,
                amount = 50050L, category = "Transfer", merchant = "ATM -> Cash Wallet",
                source = TransactionSource.NOTIFICATION, rawMessage = "raw",
                fingerprint = "fp-def", linkedTransferId = 21, timestamp = 1_700_200_060_000
            )
        ),
        commitments = listOf(
            CommitmentEntity(
                id = 31, kind = CommitmentKind.INSTALLMENT, title = "Phone", provider = "ValU",
                amount = 99999L, dueDay = 15, totalMonths = 12, paidMonths = 3,
                startDateMillis = 1_699_000_000_000, gam3eyaTurn = 4, gam3eyaCollected = true,
                interestRate = 12.5, payoutCycleMonths = 3, colorHex = 0xFF654321,
                linkedAccountId = 11, billingCycle = "QUARTERLY", whoAdds = "AUTO",
                remindDaysBefore = 5, currency = "USD", exchangeRate = 50.25, note = "note"
            )
        ),
        parserRules = listOf(
            ParserRuleEntity(
                id = 41, bankName = "My Bank", senderPatterns = "MYBANK,MB",
                debitKeywords = "خصم,debit", creditKeywords = "إيداع,credit",
                ignoreKeywords = "otp,عرض", packageName = "com.mybank.app", enabled = false
            )
        ),
        merchantRules = listOf(MerchantRuleEntity(id = 51, merchantPattern = "talabat", category = "Food")),
        ignoredEntries = listOf(IgnoredEntryEntity(id = 61, value = "promo phrase", isTextPhrase = true)),
        budgets = listOf(CategoryBudgetEntity(id = 71, category = "Food", monthlyLimit = 400000L)),
        debts = listOf(
            DebtEntity(
                id = 81, personName = "Ahmed", amount = 75000L, isOwedToMe = false,
                note = "loan", settled = true, timestamp = 1_700_300_000_000
            )
        ),
        ignoredMessages = listOf(
            IgnoredMessageEntity(
                id = 91, timestamp = 1_700_400_000_000, source = "NOTIFICATION",
                sender = "NewBank", packageName = "com.newbank", rawText = "خصم 10 جنيه",
                reason = "no rule", status = "converted", convertedTransactionId = 21
            )
        ),
        prefs = BackupPrefs(
            themeMode = "DARK", autoCaptureEnabled = false, smsTrackingEnabled = true,
            notifTrackingEnabled = false, allowedNotifApps = "com.a,com.b",
            atmToCashWallet = true, privacyMode = true, flipToHide = true,
            monthStartDay = 25, askSaveMerchantRule = false, dailyReminders = true,
            ccDueReminders = false, roastEnabled = true, filterChips = "Food,Transport",
            userName = "Marco", userEmail = "marco@example.com", defaultAccountId = 11,
            onboardingDone = true, paidCommitments = "31:2026-12", pausedCommitments = "31",
            autoInstapayFee = true, appLanguage = "ar",
            lastSmsIngestAt = 1_700_500_000_000, lastNotifIngestAt = 1_700_600_000_000,
            notesJson = """[{"title":"note"}]""", goalsJson = """[{"name":"goal"}]""",
            storeTabsJson = """[{"name":"shop"}]"""
        )
    )

    @Test
    fun fullBackupRoundTripsEveryTableFieldAndSetting() {
        val original = sampleData()
        val restored = BackupCodec.decode(BackupCodec.encode(original, exportedAt = 1_700_700_000_000))
        assertEquals(original, restored)
    }

    @Test
    fun emptyParserRulesAndMissedMessagesStayEmptyNotAbsent() {
        val original = sampleData().copy(parserRules = emptyList(), ignoredMessages = emptyList())
        val restored = BackupCodec.decode(BackupCodec.encode(original))
        assertEquals(emptyList<ParserRuleEntity>(), restored.parserRules)
        assertEquals(emptyList<IgnoredMessageEntity>(), restored.ignoredMessages)
    }

    @Test
    fun schema1BackupStillDecodesWithSafeDefaults() {
        // Exactly the shape schema 1 wrote: no parser rules, no missed messages,
        // no raw text/fingerprint/links, no commitment start date or interest.
        val legacy = """
            {
              "app": "poundy",
              "schema": 1,
              "accounts": [
                {"oldId": 5, "name": "CIB", "bankKey": "cib", "type": "BANK",
                 "balance": 100.0, "creditLimit": 0.0, "last4": "1234",
                 "senderAliases": "", "colorHex": 4281558688, "excludeFromTotal": false}
              ],
              "transactions": [
                {"accountId": 5, "type": "EXPENSE", "amount": 42.5, "category": "Food",
                 "merchant": "Talabat", "note": "", "source": "SMS",
                 "timestamp": 1700000000000, "photoUri": "", "tripTag": ""}
              ],
              "commitments": [
                {"kind": "SUBSCRIPTION", "title": "Netflix", "provider": "Netflix",
                 "amount": 200.0, "dueDay": 3, "totalMonths": 0, "paidMonths": 0,
                 "gam3eyaTurn": 1, "gam3eyaCollected": false, "billingCycle": "MONTHLY",
                 "whoAdds": "SMS", "remindDaysBefore": 1, "note": "",
                 "currency": "EGP", "exchangeRate": 1.0, "colorHex": 4281558688}
              ],
              "budgets": [], "debts": [], "merchantRules": [], "ignoredEntries": [],
              "notesJson": "[]", "goalsJson": "[]", "storeTabsJson": "[]",
              "userEmail": "marco@example.com"
            }
        """.trimIndent()

        val restored = BackupCodec.decode(legacy)

        assertEquals(1, restored.schemaVersion)
        assertEquals(5L, restored.accounts.single().id)
        assertEquals(10000L, restored.accounts.single().balance)
        assertNull(restored.accounts.single().lastReportedBalance)
        val tx = restored.transactions.single()
        assertEquals(4250L, tx.amount)
        assertEquals(5L, tx.accountId)
        assertEquals("", tx.rawMessage)
        assertEquals("", tx.fingerprint)
        assertNull(tx.linkedTransferId)
        assertNull(tx.reportedBalance)
        val commitment = restored.commitments.single()
        assertEquals(20000L, commitment.amount)
        assertTrue(commitment.startDateMillis > 0L)
        assertEquals(0.0, commitment.interestRate, 0.0)
        assertNull(commitment.linkedAccountId)
        // Absent sections stay absent so restore leaves current rows alone.
        assertNull(restored.parserRules)
        assertNull(restored.ignoredMessages)
        assertEquals("[]", restored.prefs.notesJson)
        assertEquals("marco@example.com", restored.prefs.userEmail)
        assertNull(restored.prefs.themeMode)
        assertNull(restored.prefs.paidCommitments)
    }

    @Test
    fun schema2BackupWithDecimalPoundsDecodesToPiasters() {
        // Schema 2 wrote money as decimal pounds; schema 3 writes integer piasters.
        val legacy = """
            {
              "app": "poundy",
              "schema": 2,
              "accounts": [
                {"oldId": 7, "name": "CIB", "bankKey": "cib", "type": "BANK",
                 "balance": 1250.75, "creditLimit": 5000.0, "last4": "1234",
                 "senderAliases": "", "colorHex": 4281558688, "createdAt": 1700000000000,
                 "excludeFromTotal": false, "lastReportedBalance": 1300.25,
                 "lastReportedAt": 1700100000000}
              ],
              "transactions": [
                {"oldId": 8, "accountId": 7, "type": "EXPENSE", "amount": 42.505,
                 "category": "Food", "merchant": "Talabat", "note": "", "source": "SMS",
                 "rawMessage": "", "fingerprint": "fp", "timestamp": 1700000000000,
                 "photoUri": "", "tripTag": "", "reportedBalance": 1208.245}
              ],
              "commitments": [], "parserRules": [], "merchantRules": [],
              "ignoredEntries": [],
              "budgets": [{"oldId": 9, "category": "Food", "monthlyLimit": 4000.0}],
              "debts": [{"oldId": 10, "personName": "Ahmed", "amount": 750.5,
                         "isOwedToMe": false, "note": "", "settled": false,
                         "timestamp": 1700000000000}],
              "ignoredMessages": [],
              "prefs": {"notesJson": "[]", "goalsJson": "[]", "storeTabsJson": "[]"}
            }
        """.trimIndent()

        val restored = BackupCodec.decode(legacy)

        assertEquals(2, restored.schemaVersion)
        val account = restored.accounts.single()
        assertEquals(125075L, account.balance)
        assertEquals(500000L, account.creditLimit)
        assertEquals(130025L, account.lastReportedBalance)
        val tx = restored.transactions.single()
        // Half a piaster rounds away from zero.
        assertEquals(4251L, tx.amount)
        assertEquals(120825L, tx.reportedBalance)
        assertEquals(400000L, restored.budgets.single().monthlyLimit)
        assertEquals(75050L, restored.debts.single().amount)
    }

    @Test
    fun encryptedSchema3BackupRoundTripsThroughBackupCrypto() {
        val original = sampleData()
        val encrypted = BackupCrypto.encrypt(BackupCodec.encode(original), "backup-pass")
        assertTrue(BackupCrypto.isEncrypted(encrypted))
        val plain = BackupCrypto.decrypt(encrypted, "backup-pass").getOrThrow()
        assertEquals(original, BackupCodec.decode(plain))
    }

    @Test
    fun foreignAndNewerBackupsAreRefused() {
        assertThrows(IllegalArgumentException::class.java) {
            BackupCodec.decode("""{"householdMember":"Partner","transactions":[]}""")
        }
        assertThrows(IllegalArgumentException::class.java) {
            BackupCodec.decode("""{"app":"poundy","schema":99,"accounts":[]}""")
        }
        assertThrows(IllegalArgumentException::class.java) {
            BackupCodec.decode("not json at all")
        }
    }

    @Test
    fun duplicateIdsAreRefusedBeforeAnythingIsCleared() {
        val encoded = BackupCodec.encode(sampleData())
        val duplicated = encoded.replaceFirst("\"oldId\": 12", "\"oldId\": 11")
        assertThrows(IllegalArgumentException::class.java) { BackupCodec.decode(duplicated) }
    }
}

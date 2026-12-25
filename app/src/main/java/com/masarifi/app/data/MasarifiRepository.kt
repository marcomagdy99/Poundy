package com.masarifi.app.data

import android.content.Context
import android.net.Uri
import android.provider.Telephony
import androidx.room.withTransaction
import com.masarifi.app.data.db.MasarifiDatabase
import com.masarifi.app.data.model.AccountEntity
import com.masarifi.app.data.model.AccountType
import com.masarifi.app.data.model.CategoryBudgetEntity
import com.masarifi.app.data.model.CommitmentEntity
import com.masarifi.app.data.model.DebtEntity
import com.masarifi.app.data.model.EgyptianPresets
import com.masarifi.app.data.model.IgnoredEntryEntity
import com.masarifi.app.data.model.IgnoredMessageEntity
import com.masarifi.app.data.model.MerchantRuleEntity
import com.masarifi.app.data.model.ParserRuleEntity
import com.masarifi.app.data.model.TransactionEntity
import com.masarifi.app.data.model.TransactionSource
import com.masarifi.app.data.model.TransactionType
import com.masarifi.app.parser.ParseOutcome
import com.masarifi.app.parser.TransactionParser
import com.masarifi.app.receiver.TransactionNotifier
import com.masarifi.app.ui.formatEgp
import com.masarifi.app.ui.startOfCycleMillis
import com.masarifi.app.widget.MasarifiWidgetUpdater
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

class MasarifiRepository(
    private val context: Context,
    private val db: MasarifiDatabase,
    private val prefs: AppPrefs
) {
    val accounts: Flow<List<AccountEntity>> = db.accountDao().observeAll()
    val transactions: Flow<List<TransactionEntity>> = db.transactionDao().observeAll()
    val commitments: Flow<List<CommitmentEntity>> = db.commitmentDao().observeAll()
    val parserRules: Flow<List<ParserRuleEntity>> = db.parserRuleDao().observeAll()
    val merchantRules: Flow<List<MerchantRuleEntity>> = db.merchantRuleDao().observeAll()
    val ignoredEntries: Flow<List<IgnoredEntryEntity>> = db.ignoredEntryDao().observeAll()
    val ignoredMessages: Flow<List<IgnoredMessageEntity>> = db.ignoredMessageDao().observeNew()
    fun observeMissedCountSince(since: Long): Flow<Int> = db.ignoredMessageDao().observeNewCountSince(since)
    val budgets: Flow<List<CategoryBudgetEntity>> = db.categoryBudgetDao().observeAll()
    val debts: Flow<List<DebtEntity>> = db.debtDao().observeAll()

    suspend fun seedDefaultsIfNeeded() {
        val existingBanks = db.parserRuleDao().getAll().map { it.bankName }.toSet()
        val missing = EgyptianPresets.defaultRules().filter { it.bankName !in existingBanks }
        if (missing.isNotEmpty()) {
            db.parserRuleDao().insertAll(missing)
        }
        if (db.accountDao().getAll().isEmpty()) {
            db.accountDao().insert(
                AccountEntity(
                    name = "Cash",
                    bankKey = "cash",
                    type = AccountType.CASH,
                    balance = 0.0,
                    colorHex = 0xFF0F766E
                )
            )
        }
    }

    suspend fun saveAccount(account: AccountEntity): Long {
        val id = if (account.id == 0L) db.accountDao().insert(account)
        else { db.accountDao().update(account); account.id }
        MasarifiWidgetUpdater.refresh(context)
        return id
    }

    suspend fun deleteAccount(account: AccountEntity) {
        db.withTransaction {
            db.transactionDao().deleteByAccount(account.id)
            db.accountDao().delete(account)
        }
        MasarifiWidgetUpdater.refresh(context)
    }

    /**
     * Re-points every transaction that belongs to [account] at [target], so the history survives the
     * account's deletion. The target balance is adjusted by the net effect of the moved rows, so its
     * balance still matches its history. Deletion itself still goes through [deleteAccount].
     */
    suspend fun moveTransactionsToAccount(account: AccountEntity, target: AccountEntity) {
        db.withTransaction {
            val moved = db.transactionDao().getAll()
                .filter { it.accountId == account.id || it.toAccountId == account.id }
            var net = 0.0
            moved.forEach { tx ->
                if (tx.accountId == account.id) {
                    net += when (tx.type) {
                        TransactionType.INCOME -> tx.amount
                        TransactionType.EXPENSE -> -tx.amount
                        TransactionType.TRANSFER -> -tx.amount
                        TransactionType.ADJUSTMENT -> tx.amount
                    }
                }
                if (tx.toAccountId == account.id) net += tx.amount
            }
            db.transactionDao().reassignAccount(account.id, target.id)
            db.transactionDao().reassignDestination(account.id, target.id)
            if (net != 0.0) db.accountDao().adjustBalance(target.id, net)
        }
        MasarifiWidgetUpdater.refresh(context)
    }

    suspend fun addManualTransaction(
        accountId: Long,
        type: TransactionType,
        amount: Double,
        category: String,
        merchant: String,
        note: String = "",
        toAccountId: Long? = null,
        timestamp: Long = System.currentTimeMillis(),
        photoUri: String = "",
        tripTag: String = ""
    ): Long {
        if (amount <= 0.0) return -1L
        val tx = TransactionEntity(
            accountId = accountId,
            toAccountId = toAccountId,
            type = type,
            amount = amount,
            category = if (type == TransactionType.TRANSFER) "Transfer" else category,
            merchant = merchant.ifBlank { if (type == TransactionType.TRANSFER) "Internal Transfer" else category },
            note = note,
            source = TransactionSource.MANUAL,
            timestamp = timestamp,
            photoUri = photoUri,
            tripTag = tripTag.trim()
        )
        val id = db.withTransaction {
            val insertedId = db.transactionDao().insert(tx)
            when (type) {
                TransactionType.EXPENSE -> db.accountDao().adjustBalance(accountId, -amount)
                TransactionType.INCOME -> db.accountDao().adjustBalance(accountId, amount)
                TransactionType.ADJUSTMENT -> db.accountDao().adjustBalance(accountId, amount)
                TransactionType.TRANSFER -> {
                    db.accountDao().adjustBalance(accountId, -amount)
                    if (toAccountId != null) db.accountDao().adjustBalance(toAccountId, amount)
                }
            }
            insertedId
        }
        if (type == TransactionType.EXPENSE) checkSpendingAlerts(tx.copy(id = id))
        MasarifiWidgetUpdater.refresh(context)
        return id
    }

    suspend fun updateTransactionCategory(id: Long, category: String) {
        db.transactionDao().updateCategory(id, category)
    }

    suspend fun updateTransactionDetails(
        id: Long,
        category: String,
        note: String,
        tripTag: String,
        photoUri: String
    ) {
        db.transactionDao().updateDetails(id, category, note, tripTag.trim(), photoUri)
    }

    suspend fun cycleTransactionAccount(txId: Long): TransactionEntity? {
        val updated = db.withTransaction {
            val tx = db.transactionDao().getById(txId) ?: return@withTransaction null
            val accounts = db.accountDao().getAll()
            if (accounts.size < 2) return@withTransaction tx
            val currentIdx = accounts.indexOfFirst { it.id == tx.accountId }.coerceAtLeast(0)
            val nextAcc = accounts[(currentIdx + 1) % accounts.size]
            val delta = when (tx.type) {
                TransactionType.INCOME -> tx.amount
                TransactionType.EXPENSE -> -tx.amount
                TransactionType.TRANSFER, TransactionType.ADJUSTMENT -> return@withTransaction tx
            }
            // Revert old account and apply to the new account.
            db.accountDao().adjustBalance(tx.accountId, -delta)
            db.accountDao().adjustBalance(nextAcc.id, delta)
            val nextTx = tx.copy(accountId = nextAcc.id)
            db.transactionDao().update(nextTx)
            nextTx
        }
        if (updated != null) MasarifiWidgetUpdater.refresh(context)
        return updated
    }

    suspend fun convertToTransfer(txId: Long) {
        val tx = db.transactionDao().getById(txId) ?: return
        db.transactionDao().update(tx.copy(type = TransactionType.TRANSFER, category = "Transfer"))
        MasarifiWidgetUpdater.refresh(context)
    }

    suspend fun deleteAndRevertTransaction(id: Long) {
        val removed = db.withTransaction {
            val tx = db.transactionDao().getById(id) ?: return@withTransaction false
            when (tx.type) {
                TransactionType.EXPENSE -> db.accountDao().adjustBalance(tx.accountId, tx.amount)
                TransactionType.INCOME -> db.accountDao().adjustBalance(tx.accountId, -tx.amount)
                TransactionType.ADJUSTMENT -> db.accountDao().adjustBalance(tx.accountId, -tx.amount)
                TransactionType.TRANSFER -> {
                    db.accountDao().adjustBalance(tx.accountId, tx.amount)
                    if (tx.toAccountId != null) db.accountDao().adjustBalance(tx.toAccountId, -tx.amount)
                }
            }
            db.transactionDao().delete(tx)
            true
        }
        if (removed) MasarifiWidgetUpdater.refresh(context)
    }

    suspend fun saveCommitment(c: CommitmentEntity): Long =
        if (c.id == 0L) db.commitmentDao().insert(c) else { db.commitmentDao().update(c); c.id }

    suspend fun deleteCommitment(c: CommitmentEntity) = db.commitmentDao().delete(c)

    suspend fun saveParserRule(rule: ParserRuleEntity): Long =
        if (rule.id == 0L) db.parserRuleDao().insert(rule) else { db.parserRuleDao().update(rule); rule.id }

    suspend fun deleteParserRule(rule: ParserRuleEntity) = db.parserRuleDao().delete(rule)

    suspend fun saveMerchantRule(pattern: String, category: String) {
        if (pattern.isBlank()) return
        db.merchantRuleDao().insert(MerchantRuleEntity(merchantPattern = pattern.trim(), category = category))
    }

    suspend fun deleteMerchantRule(rule: MerchantRuleEntity) = db.merchantRuleDao().delete(rule)

    suspend fun saveIgnoredEntry(value: String, isTextPhrase: Boolean) {
        if (value.isBlank()) return
        db.ignoredEntryDao().insert(IgnoredEntryEntity(value = value.trim(), isTextPhrase = isTextPhrase))
    }

    suspend fun deleteIgnoredEntry(entry: IgnoredEntryEntity) = db.ignoredEntryDao().delete(entry)

    suspend fun dismissIgnoredMessage(id: Long) = db.ignoredMessageDao().dismiss(id)

    suspend fun markIgnoredMessageConverted(id: Long, txId: Long) =
        db.ignoredMessageDao().markConverted(id, txId)

    /**
     * Feature 3: Explicitly adjusts an account balance to match its bank-reported balance by
     * recording a visible [TransactionType.ADJUSTMENT] entry inside a single transaction.
     */
    suspend fun reconcileAccountToReported(accountId: Long): TransactionEntity? {
        val created = db.withTransaction {
            val acc = db.accountDao().getAll().firstOrNull { it.id == accountId } ?: return@withTransaction null
            val reported = acc.lastReportedBalance ?: return@withTransaction null
            val diff = reported - acc.balance
            if (kotlin.math.abs(diff) < 0.01) return@withTransaction null
            val tx = TransactionEntity(
                accountId = accountId,
                type = TransactionType.ADJUSTMENT,
                amount = diff,
                category = "Adjustment",
                merchant = "Balance Adjustment",
                note = "Matched bank figure ${formatEgp(reported)} (was ${formatEgp(acc.balance)})",
                source = TransactionSource.MANUAL,
                reportedBalance = reported
            )
            val id = db.transactionDao().insert(tx)
            db.accountDao().adjustBalance(accountId, diff)
            tx.copy(id = id)
        }
        if (created != null) MasarifiWidgetUpdater.refresh(context)
        return created
    }

    suspend fun saveBudget(category: String, monthlyLimit: Double) {
        val existing = db.categoryBudgetDao().getAll().firstOrNull { it.category == category }
        if (existing != null) db.categoryBudgetDao().delete(existing)
        if (monthlyLimit > 0) db.categoryBudgetDao().insert(CategoryBudgetEntity(category = category, monthlyLimit = monthlyLimit))
    }

    suspend fun deleteBudget(budget: CategoryBudgetEntity) = db.categoryBudgetDao().delete(budget)

    suspend fun saveDebt(debt: DebtEntity) {
        if (debt.id == 0L) db.debtDao().insert(debt) else db.debtDao().update(debt)
    }

    suspend fun deleteDebt(debt: DebtEntity) = db.debtDao().delete(debt)

    suspend fun testParse(sender: String, body: String, packageName: String = ""): ParseOutcome {
        return TransactionParser.parse(
            sender = sender,
            body = body,
            packageName = packageName,
            rules = db.parserRuleDao().getEnabled(),
            accounts = db.accountDao().getAll(),
            ignoredEntries = db.ignoredEntryDao().getAll(),
            merchantRules = db.merchantRuleDao().getAll()
        )
    }

    /**
     * Dry-run a candidate parser rule against the last [limit] SMS messages without writing anything.
     * Returns matched summaries so the user can verify accuracy before activating the rule.
     */
    suspend fun previewRuleOnInbox(candidate: ParserRuleEntity, limit: Int = 500): List<String> {
        val accounts = db.accountDao().getAll()
        val ignored = db.ignoredEntryDao().getAll()
        val mRules = db.merchantRuleDao().getAll()
        val senderFilters = candidate.senderPatterns
            .split(",")
            .map { it.trim().lowercase(java.util.Locale.ROOT) }
            .filter { it.isNotEmpty() }
        val results = mutableListOf<String>()
        runCatching {
            context.contentResolver.query(
                Uri.parse("content://sms/inbox"),
                arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE),
                null, null, "${Telephony.Sms.DATE} DESC"
            )?.use { cursor ->
                var count = 0
                while (cursor.moveToNext() && count < limit) {
                    count++
                    val sender = cursor.getString(0).orEmpty()
                    val body = cursor.getString(1).orEmpty()
                    val date = cursor.getLong(2)
                    val lowerSender = sender.lowercase(java.util.Locale.ROOT)
                    if (senderFilters.isNotEmpty() && senderFilters.none { lowerSender.contains(it) }) continue
                    val outcome = TransactionParser.parse(
                        sender = sender,
                        body = body,
                        packageName = "",
                        rules = listOf(candidate),
                        accounts = accounts,
                        timestamp = date,
                        ignoredEntries = ignored,
                        merchantRules = mRules
                    )
                    if (outcome is ParseOutcome.Matched) {
                        results.add("${outcome.type.name} • ${formatEgp(outcome.amount)} • ${outcome.merchant} ($sender)")
                    }
                }
            }
        }
        return results
    }

    suspend fun ingestIncomingMessage(
        sender: String,
        body: String,
        source: TransactionSource,
        packageName: String = "",
        timestamp: Long = System.currentTimeMillis(),
        notify: Boolean = true
    ): TransactionEntity? {
        val rules = db.parserRuleDao().getEnabled()
        val accounts = db.accountDao().getAll()
        val ignored = db.ignoredEntryDao().getAll()
        val mRules = db.merchantRuleDao().getAll()

        val outcome = TransactionParser.parse(sender, body, packageName, rules, accounts, timestamp, ignored, mRules)
        if (outcome is ParseOutcome.Ignored) {
            if (notify) {
                db.ignoredMessageDao().insert(
                    IgnoredMessageEntity(
                        timestamp = timestamp,
                        source = source.name,
                        sender = sender,
                        packageName = packageName,
                        rawText = body.take(500),
                        reason = outcome.reason,
                        status = "new"
                    )
                )
                db.ignoredMessageDao().pruneToLast(500)
                // If an ignored SMS looks like a real bank alert, nudge the user to add a rule.
                val hasMoney = Regex("""(?i)\d+(?:[.,]\d{1,2})?\s*(?:EGP|LE|جنيه|ج\.?م\.?)""").containsMatchIn(body)
                if (hasMoney && source == TransactionSource.SMS) {
                    TransactionNotifier.showAlert(
                        context,
                        9200 + (sender.hashCode() and 0xFF),
                        "New bank sender? $sender",
                        "Looks like a transaction. Open Missed messages to create a rule."
                    )
                }
            }
            return null
        }
        val parsed = outcome as ParseOutcome.Matched

        if (source == TransactionSource.SMS) prefs.setLastSmsIngestAt(timestamp)
        else if (source == TransactionSource.NOTIFICATION) prefs.setLastNotifIngestAt(timestamp)

        val dedupeSince = timestamp - DEDUPE_WINDOW_MS
        if (db.transactionDao().countByFingerprintSince(parsed.fingerprint, dedupeSince) > 0) return null

        val defaultId = prefs.defaultAccountId.first()
        val targetAccountId = parsed.matchedAccountId
            ?: accounts.firstOrNull { it.id == defaultId }?.id
            ?: accounts.firstOrNull { it.type != AccountType.CASH }?.id
            ?: accounts.firstOrNull()?.id
            ?: return null

        val atmToCash = prefs.atmToCashWallet.first()
        val cashAccount = accounts.firstOrNull { it.type == AccountType.CASH }

        // If ATM withdrawal & toggle is ON, record as Bank -> Cash transfer.
        if (parsed.isAtmWithdrawal && atmToCash && cashAccount != null && cashAccount.id != targetAccountId) {
            val tx = TransactionEntity(
                accountId = targetAccountId,
                toAccountId = cashAccount.id,
                type = TransactionType.TRANSFER,
                amount = parsed.amount,
                category = "Transfer",
                merchant = "ATM -> Cash Wallet",
                source = source,
                rawMessage = body.take(400),
                fingerprint = parsed.fingerprint,
                timestamp = timestamp,
                reportedBalance = parsed.reportedBalance
            )
            // Insert and balance writes are one transaction: this runs from a broadcast-receiver
            // coroutine that Android can kill at any point, and a half-applied ATM transfer would
            // leave the account balances out of step with the recorded history.
            val newId = db.withTransaction {
                val id = db.transactionDao().insert(tx)
                db.accountDao().adjustBalance(targetAccountId, -parsed.amount)
                db.accountDao().adjustBalance(cashAccount.id, parsed.amount)
                if (parsed.reportedBalance != null) {
                    db.accountDao().updateReportedBalance(targetAccountId, parsed.reportedBalance, timestamp)
                }
                id
            }
            MasarifiWidgetUpdater.refresh(context)
            return tx.copy(id = newId)
        }

        val recent = db.transactionDao().getSince(timestamp - TRANSFER_WINDOW_MS)
        val counter = TransactionParser.findInternalTransferMatch(parsed, targetAccountId, recent)

        val txType = if (counter != null) TransactionType.TRANSFER else parsed.type
        val txCategory = if (counter != null) "Transfer" else parsed.category

        val isInstapayOut = parsed.type == TransactionType.EXPENSE &&
            (parsed.bankName.contains("instapay", ignoreCase = true) ||
                body.contains("instapay", ignoreCase = true) ||
                packageName.equals("com.egyptianbanks.instapay", ignoreCase = true))
        val effectiveAmount = if (isInstapayOut && prefs.autoInstapayFee.first()) {
            parsed.amount + (parsed.amount * 0.001).coerceAtMost(20.0)
        } else {
            parsed.amount
        }

        val tx = TransactionEntity(
            accountId = targetAccountId,
            toAccountId = counter?.accountId,
            type = txType,
            amount = effectiveAmount,
            category = txCategory,
            merchant = parsed.merchant,
            source = source,
            rawMessage = body.take(400),
            fingerprint = parsed.fingerprint,
            linkedTransferId = counter?.id,
            timestamp = timestamp,
            reportedBalance = parsed.reportedBalance
        )
        // Insert, balance adjustment and counter-transfer link are one transaction, same reason as
        // the ATM branch above: the receiver's coroutine can be killed between statements.
        val newId = db.withTransaction {
            val id = db.transactionDao().insert(tx)
            val delta = if (parsed.type == TransactionType.INCOME) effectiveAmount else -effectiveAmount
            db.accountDao().adjustBalance(targetAccountId, delta)
            if (parsed.reportedBalance != null) {
                db.accountDao().updateReportedBalance(targetAccountId, parsed.reportedBalance, timestamp)
            }

            if (counter != null) {
                db.transactionDao().update(
                    counter.copy(
                        type = TransactionType.TRANSFER,
                        category = "Transfer",
                        linkedTransferId = id,
                        toAccountId = targetAccountId
                    )
                )
            }
            id
        }

        val saved = tx.copy(id = newId)
        if (notify && saved.type == TransactionType.EXPENSE) checkSpendingAlerts(saved)
        MasarifiWidgetUpdater.refresh(context)
        return saved
    }

    /** Scans the Android SMS inbox and imports older bank transactions (up to 300 messages). */
    suspend fun importPastSms(limit: Int = 300): Int {
        var imported = 0
        runCatching {
            context.contentResolver.query(
                Uri.parse("content://sms/inbox"),
                arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE),
                null, null, "${Telephony.Sms.DATE} DESC"
            )?.use { cursor ->
                var count = 0
                while (cursor.moveToNext() && count < limit) {
                    count++
                    val sender = cursor.getString(0).orEmpty()
                    val body = cursor.getString(1).orEmpty()
                    val date = cursor.getLong(2)
                    if (ingestIncomingMessage(sender, body, TransactionSource.SMS, "", date, notify = false) != null) {
                        imported++
                    }
                }
            }
        }
        return imported
    }

    private suspend fun checkSpendingAlerts(tx: TransactionEntity) {
        val monthStart = startOfCycleMillis(prefs.monthStartDay.first())
        val budgets = db.categoryBudgetDao().getAll()
        val budget = budgets.firstOrNull { it.category.equals(tx.category, ignoreCase = true) }
        if (budget != null && budget.monthlyLimit > 0) {
            val spent = db.transactionDao().getSince(monthStart)
                .filter { it.type == TransactionType.EXPENSE && it.category.equals(tx.category, ignoreCase = true) }
                .sumOf { it.amount }
            val ratio = spent / budget.monthlyLimit
            if (ratio >= 1.0) {
                TransactionNotifier.showAlert(
                    context,
                    9001,
                    "Budget Exceeded: ${tx.category}",
                    "Spent ${formatEgp(spent)} of ${formatEgp(budget.monthlyLimit)}"
                )
                if (prefs.roastEnabled.first()) {
                    TransactionNotifier.showAlert(
                        context,
                        9003,
                        "Roast Alert",
                        "Another ${formatEgp(tx.amount)} at ${tx.merchant}? Your ${tx.category} budget is crying."
                    )
                }
            } else if (ratio >= 0.8) {
                TransactionNotifier.showAlert(
                    context,
                    9002,
                    "Budget Warning: ${tx.category}",
                    "You reached ${(ratio * 100).toInt()}% (${formatEgp(spent)} / ${formatEgp(budget.monthlyLimit)})"
                )
            }
        }

        // Bill spike alert: compare against saved commitment of matching name.
        val matchingBill = db.commitmentDao().getAll().firstOrNull { c ->
            !c.kind.isIncoming &&
                (tx.merchant.contains(c.title, ignoreCase = true) || c.title.contains(tx.merchant, ignoreCase = true))
        }
        if (matchingBill != null && tx.amount > matchingBill.amountInEgp * 1.05) {
            TransactionNotifier.showAlert(
                context,
                9004,
                "Bill Spike: ${matchingBill.title}",
                "Charged ${formatEgp(tx.amount)} vs expected ${formatEgp(matchingBill.amountInEgp)}"
            )
        }
    }

    suspend fun buildJsonBackup(): String {
        val root = JSONObject()
        // Magic header: restoreFromJson refuses any file that does not carry it, so a foreign JSON
        // file (a household sync export, a CSV renamed to .json) can never clear the database.
        root.put("app", BACKUP_APP_TAG)
        root.put("schema", BACKUP_SCHEMA_VERSION)
        val accArr = JSONArray()
        db.accountDao().getAll().forEach { a ->
            accArr.put(JSONObject().apply {
                put("oldId", a.id)
                put("name", a.name); put("bankKey", a.bankKey); put("type", a.type.name)
                put("balance", a.balance); put("creditLimit", a.creditLimit)
                put("last4", a.last4); put("senderAliases", a.senderAliases); put("colorHex", a.colorHex)
                put("excludeFromTotal", a.excludeFromTotal)
            })
        }
        val txArr = JSONArray()
        db.transactionDao().getAll().forEach { t ->
            txArr.put(JSONObject().apply {
                put("accountId", t.accountId)
                if (t.toAccountId != null) put("toAccountId", t.toAccountId)
                put("type", t.type.name); put("amount", t.amount)
                put("category", t.category); put("merchant", t.merchant); put("note", t.note)
                put("source", t.source.name); put("timestamp", t.timestamp)
                put("photoUri", t.photoUri); put("tripTag", t.tripTag)
            })
        }
        val commArr = JSONArray()
        db.commitmentDao().getAll().forEach { c ->
            commArr.put(JSONObject().apply {
                put("kind", c.kind.name); put("title", c.title); put("provider", c.provider)
                put("amount", c.amount); put("dueDay", c.dueDay); put("totalMonths", c.totalMonths)
                put("paidMonths", c.paidMonths)
                put("gam3eyaTurn", c.gam3eyaTurn); put("gam3eyaCollected", c.gam3eyaCollected)
                put("billingCycle", c.billingCycle); put("whoAdds", c.whoAdds)
                put("remindDaysBefore", c.remindDaysBefore); put("note", c.note)
                put("currency", c.currency); put("exchangeRate", c.exchangeRate); put("colorHex", c.colorHex)
            })
        }
        val budgetsArr = JSONArray()
        db.categoryBudgetDao().getAll().forEach { b ->
            budgetsArr.put(JSONObject().apply {
                put("category", b.category); put("monthlyLimit", b.monthlyLimit)
            })
        }
        val debtsArr = JSONArray()
        db.debtDao().getAll().forEach { d ->
            debtsArr.put(JSONObject().apply {
                put("personName", d.personName); put("amount", d.amount)
                put("isOwedToMe", d.isOwedToMe); put("note", d.note)
                put("settled", d.settled); put("timestamp", d.timestamp)
            })
        }
        val merchantArr = JSONArray()
        db.merchantRuleDao().getAll().forEach { m ->
            merchantArr.put(JSONObject().apply {
                put("merchantPattern", m.merchantPattern); put("category", m.category)
            })
        }
        val ignoredArr = JSONArray()
        db.ignoredEntryDao().getAll().forEach { ig ->
            ignoredArr.put(JSONObject().apply {
                put("value", ig.value); put("isTextPhrase", ig.isTextPhrase)
            })
        }
        root.put("accounts", accArr)
        root.put("transactions", txArr)
        root.put("commitments", commArr)
        root.put("budgets", budgetsArr)
        root.put("debts", debtsArr)
        root.put("merchantRules", merchantArr)
        root.put("ignoredEntries", ignoredArr)
        root.put("notesJson", prefs.notesJson.first())
        root.put("goalsJson", prefs.goalsJson.first())
        root.put("storeTabsJson", prefs.storeTabsJson.first())
        root.put("userEmail", prefs.userEmail.first())
        return root.toString(2)
    }

    suspend fun restoreFromJson(jsonText: String): Result<String> = runCatching {
        val root = runCatching { JSONObject(jsonText) }.getOrElse {
            throw IllegalArgumentException("That file is not a Poundy backup: it is not readable JSON. Nothing was changed.")
        }
        // Validation pass before anything is parsed or cleared.
        requirePoundyBackup(root)

        // Parse all records before clearing anything so a malformed backup cannot wipe existing data.
        val accArr = root.optJSONArray("accounts") ?: JSONArray()
        val txArr = root.optJSONArray("transactions") ?: JSONArray()
        val commArr = root.optJSONArray("commitments") ?: JSONArray()
        val budgetsArr = root.optJSONArray("budgets") ?: JSONArray()
        val debtsArr = root.optJSONArray("debts") ?: JSONArray()
        val merchantArr = root.optJSONArray("merchantRules") ?: JSONArray()
        val ignoredArr = root.optJSONArray("ignoredEntries") ?: JSONArray()

        val parsedAccounts = List(accArr.length()) { i ->
            val o = accArr.getJSONObject(i)
            val oldId = if (o.has("oldId")) o.getLong("oldId") else null
            oldId to AccountEntity(
                name = o.optString("name", "Account"),
                bankKey = o.optString("bankKey", "cash"),
                type = runCatching { AccountType.valueOf(o.optString("type")) }.getOrDefault(AccountType.CASH),
                balance = o.optDouble("balance", 0.0),
                creditLimit = o.optDouble("creditLimit", 0.0),
                last4 = o.optString("last4", ""),
                senderAliases = o.optString("senderAliases", ""),
                colorHex = o.optLong("colorHex", 0xFF0E7490),
                excludeFromTotal = o.optBoolean("excludeFromTotal", false)
            )
        }
        val parsedTxs = List(txArr.length()) { i ->
            val o = txArr.getJSONObject(i)
            Triple(
                o.optLong("accountId", -1L),
                if (o.has("toAccountId") && !o.isNull("toAccountId")) o.optLong("toAccountId") else null,
                TransactionEntity(
                    accountId = 0L,
                    type = runCatching { TransactionType.valueOf(o.optString("type")) }.getOrDefault(TransactionType.EXPENSE),
                    amount = o.optDouble("amount", 0.0),
                    category = o.optString("category", "Other"),
                    merchant = o.optString("merchant", "Transaction"),
                    note = o.optString("note", ""),
                    source = runCatching { TransactionSource.valueOf(o.optString("source")) }.getOrDefault(TransactionSource.MANUAL),
                    timestamp = o.optLong("timestamp", System.currentTimeMillis()),
                    photoUri = o.optString("photoUri", ""),
                    tripTag = o.optString("tripTag", "")
                )
            )
        }
        val parsedComms = List(commArr.length()) { i ->
            val o = commArr.getJSONObject(i)
            CommitmentEntity(
                kind = runCatching { com.masarifi.app.data.model.CommitmentKind.valueOf(o.optString("kind")) }
                    .getOrDefault(com.masarifi.app.data.model.CommitmentKind.SUBSCRIPTION),
                title = o.optString("title", "Bill"),
                provider = o.optString("provider", ""),
                amount = o.optDouble("amount", 0.0),
                dueDay = o.optInt("dueDay", 1),
                totalMonths = o.optInt("totalMonths", 0),
                paidMonths = o.optInt("paidMonths", 0),
                gam3eyaTurn = o.optInt("gam3eyaTurn", 1),
                gam3eyaCollected = o.optBoolean("gam3eyaCollected", false),
                billingCycle = o.optString("billingCycle", "MONTHLY"),
                whoAdds = o.optString("whoAdds", "SMS"),
                remindDaysBefore = o.optInt("remindDaysBefore", 1),
                note = o.optString("note", ""),
                currency = o.optString("currency", "EGP"),
                exchangeRate = o.optDouble("exchangeRate", 1.0),
                colorHex = o.optLong("colorHex", 0xFF0E7490)
            )
        }
        val parsedBudgets = List(budgetsArr.length()) { i ->
            val o = budgetsArr.getJSONObject(i)
            CategoryBudgetEntity(
                category = o.optString("category", "Other"),
                monthlyLimit = o.optDouble("monthlyLimit", 0.0)
            )
        }
        val parsedDebts = List(debtsArr.length()) { i ->
            val o = debtsArr.getJSONObject(i)
            DebtEntity(
                personName = o.optString("personName", "Person"),
                amount = o.optDouble("amount", 0.0),
                isOwedToMe = o.optBoolean("isOwedToMe", true),
                note = o.optString("note", ""),
                settled = o.optBoolean("settled", false),
                timestamp = o.optLong("timestamp", System.currentTimeMillis())
            )
        }
        val parsedMerchants = List(merchantArr.length()) { i ->
            val o = merchantArr.getJSONObject(i)
            MerchantRuleEntity(
                merchantPattern = o.optString("merchantPattern", ""),
                category = o.optString("category", "Other")
            )
        }
        val parsedIgnored = List(ignoredArr.length()) { i ->
            val o = ignoredArr.getJSONObject(i)
            IgnoredEntryEntity(
                value = o.optString("value", ""),
                isTextPhrase = o.optBoolean("isTextPhrase", false)
            )
        }

        db.withTransaction {
            db.transactionDao().clearAll()
            db.accountDao().clearAll()
            db.commitmentDao().clearAll()
            db.categoryBudgetDao().clearAll()
            db.debtDao().clearAll()
            db.merchantRuleDao().clearAll()
            db.ignoredEntryDao().clearAll()

            val idMap = mutableMapOf<Long, Long>()
            parsedAccounts.forEach { (oldId, acc) ->
                val newId = db.accountDao().insert(acc)
                if (oldId != null) idMap[oldId] = newId
            }
            val fallbackAccId = idMap.values.firstOrNull() ?: db.accountDao().getAll().firstOrNull()?.id ?: 0L
            parsedTxs.forEach { (oldAcc, oldToAcc, tx) ->
                db.transactionDao().insert(
                    tx.copy(
                        accountId = idMap[oldAcc] ?: fallbackAccId,
                        toAccountId = oldToAcc?.let { idMap[it] }
                    )
                )
            }
            parsedComms.forEach { db.commitmentDao().insert(it) }
            parsedBudgets.forEach { db.categoryBudgetDao().insert(it) }
            parsedDebts.forEach { db.debtDao().insert(it) }
            parsedMerchants.filter { it.merchantPattern.isNotBlank() }.forEach { db.merchantRuleDao().insert(it) }
            parsedIgnored.filter { it.value.isNotBlank() }.forEach { db.ignoredEntryDao().insert(it) }
        }
        if (root.has("notesJson")) {
            prefs.setNotesJson(root.optString("notesJson", ""))
        }
        if (root.has("goalsJson")) {
            prefs.setGoalsJson(root.optString("goalsJson", ""))
        }
        if (root.has("storeTabsJson")) {
            prefs.setStoreTabsJson(root.optString("storeTabsJson", ""))
        }
        if (root.has("userEmail")) {
            prefs.setUserEmail(root.optString("userEmail", ""))
        }
        seedDefaultsIfNeeded()
        MasarifiWidgetUpdater.refresh(context)
        "Restored ${parsedAccounts.size} accounts, ${parsedTxs.size} transactions, ${parsedComms.size} commitments."
    }

    /**
     * Refuses anything that is not a backup written by [buildJsonBackup]. Throws before the database is
     * touched, so a rejected file changes nothing.
     */
    private fun requirePoundyBackup(root: JSONObject) {
        val app = root.optString("app", "")
        val schema = root.optInt("schema", 0)
        if (!app.equals(BACKUP_APP_TAG, ignoreCase = true) || schema < 1) {
            throw IllegalArgumentException(
                "That file is not a Poundy backup (missing the Poundy header). Use a file saved from Export & Encrypted Backup. Nothing was changed."
            )
        }
        if (schema > BACKUP_SCHEMA_VERSION) {
            throw IllegalArgumentException(
                "That backup was written by a newer version of Poundy (schema $schema, this app reads $BACKUP_SCHEMA_VERSION). Nothing was changed."
            )
        }
        if (root.optJSONArray("accounts") == null) {
            throw IllegalArgumentException(
                "That file is not a Poundy backup: it has no accounts section. A household sync file cannot be restored here. Nothing was changed."
            )
        }
    }

    suspend fun refreshFxRates(): Result<String> = runCatching {
        val rates = FxRateFetcher.fetchRatesToEgp()
        if (rates.isEmpty()) error("Could not reach exchange rate source. Check internet.")
        var updated = 0
        db.commitmentDao().getAll().forEach { c ->
            val newRate = rates[c.currency.uppercase()]
            if (c.currency != "EGP" && newRate != null && newRate > 0.0) {
                db.commitmentDao().update(c.copy(exchangeRate = newRate))
                updated++
            }
        }
        val usd = rates["USD"]?.let { "USD=%.2f".format(it) } ?: ""
        val eur = rates["EUR"]?.let { "EUR=%.2f".format(it) } ?: ""
        "Updated $updated bill(s) • $usd $eur EGP".trim()
    }

    suspend fun buildHouseholdJson(memberName: String): String {
        val root = JSONObject()
        val label = memberName.ifBlank { "Partner" }
        val txArr = JSONArray()
        db.transactionDao().getAll().forEach { t ->
            txArr.put(JSONObject().apply {
                put("type", t.type.name)
                put("amount", t.amount)
                put("category", t.category)
                put("merchant", t.merchant)
                put("note", "[$label] ${t.note}".trim())
                put("timestamp", t.timestamp)
            })
        }
        root.put("householdMember", label)
        root.put("transactions", txArr)
        return root.toString(2)
    }

    suspend fun mergeHouseholdJson(jsonText: String): Result<String> = runCatching {
        val root = JSONObject(jsonText)
        val member = root.optString("householdMember", "Partner")
        val txArr = root.optJSONArray("transactions") ?: JSONArray()
        val targetAccId = db.accountDao().getAll().firstOrNull()?.id ?: run {
            seedDefaultsIfNeeded()
            db.accountDao().getAll().first().id
        }
        val existingSet = db.transactionDao().getAll()
            .map { "${it.timestamp}:${it.amount}:${it.merchant}" }.toSet()
        var merged = 0
        for (i in 0 until txArr.length()) {
            val o = txArr.getJSONObject(i)
            val ts = o.optLong("timestamp", System.currentTimeMillis())
            val amt = o.optDouble("amount", 0.0)
            val merchant = o.optString("merchant", member)
            if (amt <= 0.0 || "$ts:$amt:$merchant" in existingSet) continue
            db.transactionDao().insert(
                TransactionEntity(
                    accountId = targetAccId,
                    type = runCatching { TransactionType.valueOf(o.optString("type")) }.getOrDefault(TransactionType.EXPENSE),
                    amount = amt,
                    category = o.optString("category", "Other"),
                    merchant = merchant,
                    note = o.optString("note", "[$member]"),
                    source = TransactionSource.MANUAL,
                    timestamp = ts
                )
            )
            merged++
        }
        MasarifiWidgetUpdater.refresh(context)
        "Merged $merged transaction(s) from $member."
    }

    suspend fun resetAllData() {
        db.transactionDao().clearAll()
        db.accountDao().clearAll()
        db.commitmentDao().clearAll()
        db.merchantRuleDao().clearAll()
        db.ignoredEntryDao().clearAll()
        db.categoryBudgetDao().clearAll()
        db.debtDao().clearAll()
        seedDefaultsIfNeeded()
        MasarifiWidgetUpdater.refresh(context)
    }

    suspend fun allTransactions(): List<TransactionEntity> = db.transactionDao().getAll()
    suspend fun allAccounts(): List<AccountEntity> = db.accountDao().getAll()

    companion object {
        // The fingerprint has no time bucket any more, so the dedupe window is what bounds a duplicate:
        // a two-minute range is enough for an SMS and its app notification to land together.
        const val DEDUPE_WINDOW_MS = 2 * 60 * 1000L
        const val TRANSFER_WINDOW_MS = 15 * 60 * 1000L
        const val BACKUP_APP_TAG = "poundy"
        const val BACKUP_SCHEMA_VERSION = 1
    }
}

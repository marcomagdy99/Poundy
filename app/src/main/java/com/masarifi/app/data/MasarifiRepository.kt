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
import com.masarifi.app.domain.editBalanceDeltas
import com.masarifi.app.domain.isIgnoredCardMessage
import com.masarifi.app.domain.toPiasters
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
        // Clean up promotional offers saved as missed messages before they were
        // classified as offers, so they stop counting as unrecorded transactions.
        db.ignoredMessageDao().getAll()
            .filter { it.status == "new" && TransactionParser.isPromotionalOffer(it.rawText) }
            .forEach { db.ignoredMessageDao().dismiss(it.id) }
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
                    balance = 0L,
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
            var net = 0L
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
            if (net != 0L) db.accountDao().adjustBalance(target.id, net)
        }
        MasarifiWidgetUpdater.refresh(context)
    }

    suspend fun addManualTransaction(
        accountId: Long,
        type: TransactionType,
        amount: Long,
        category: String,
        merchant: String,
        note: String = "",
        toAccountId: Long? = null,
        timestamp: Long = System.currentTimeMillis(),
        photoUri: String = "",
        tripTag: String = ""
    ): Long {
        if (amount <= 0L) return -1L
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

    /**
     * Full edit: reverts the old transaction's balance effect and applies the new
     * one in the same DB transaction, so type/amount/account changes stay consistent.
     */
    suspend fun updateTransactionFull(updated: TransactionEntity) {
        if (updated.amount <= 0L) return
        db.withTransaction {
            val old = db.transactionDao().getById(updated.id) ?: return@withTransaction
            editBalanceDeltas(old, updated).forEach { (accountId, delta) ->
                db.accountDao().adjustBalance(accountId, delta)
            }
            db.transactionDao().update(updated)
        }
        MasarifiWidgetUpdater.refresh(context)
    }

    suspend fun moveCategoryTransactionsToOther(category: String) =
        db.transactionDao().renameCategory(category, "Other")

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
            if (diff == 0L) return@withTransaction null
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

    suspend fun saveBudget(category: String, monthlyLimit: Long) {
        val existing = db.categoryBudgetDao().getAll().firstOrNull { it.category == category }
        if (existing != null) db.categoryBudgetDao().delete(existing)
        if (monthlyLimit > 0L) db.categoryBudgetDao().insert(CategoryBudgetEntity(category = category, monthlyLimit = monthlyLimit))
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
        // Ignored cards are skipped entirely: no transaction, no missed message, no alert.
        // This covers both the SMS and notification paths (and past-SMS import).
        if (isIgnoredCardMessage(body, prefs.ignoredCardsCsv.first())) return null
        val rules = db.parserRuleDao().getEnabled()
        val accounts = db.accountDao().getAll()
        val ignored = db.ignoredEntryDao().getAll()
        val mRules = db.merchantRuleDao().getAll()

        val outcome = TransactionParser.parse(sender, body, packageName, rules, accounts, timestamp, ignored, mRules)
        if (outcome is ParseOutcome.Ignored) {
            // A subscription offer is not a missed transaction: don't save it or nudge.
            if (notify && !TransactionParser.isPromotionalOffer(body)) {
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
                // If an ignored SMS looks like a real executed bank alert, nudge the user
                // to add a rule. A bare EGP amount is not enough (offer prices carry one).
                if (source == TransactionSource.SMS && TransactionParser.looksLikeTransactionAlert(body)) {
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
        val dedupeRecent = db.transactionDao().getSince(dedupeSince)
        val crossDup = TransactionParser.findCrossSourceDuplicate(parsed, source, body, dedupeRecent)
        if (crossDup != null) {
            // Keep the richer sender name (e.g. InstaPay handle) instead of generic "IPN Transfer".
            if (TransactionParser.isGenericTransferMerchant(crossDup.merchant) &&
                !TransactionParser.isGenericTransferMerchant(parsed.merchant)
            ) {
                db.transactionDao().updateMerchant(crossDup.id, parsed.merchant)
                MasarifiWidgetUpdater.refresh(context)
            }
            return null
        }

        val defaultId = prefs.defaultAccountId.first()
        var matchedId = parsed.matchedAccountId
        if (matchedId == null && !parsed.last4.isNullOrBlank() && parsed.isCreditCard && notify) {
            // Auto-create a new Credit Card account when an unknown card last4 arrives (like Say).
            val preset = EgyptianPresets.banks.firstOrNull {
                parsed.bankName.contains(it.name, ignoreCase = true) ||
                    sender.contains(it.shortName, ignoreCase = true) ||
                    sender.contains(it.key, ignoreCase = true)
            }
            // Seed so the balance adjustment below lands exactly on the reported available
            // balance: ahead by the amount for a purchase, behind it for a refund/payment.
            val seedBalance = when {
                parsed.reportedBalance == null -> 0L
                parsed.type == TransactionType.EXPENSE -> parsed.reportedBalance + parsed.amount
                else -> parsed.reportedBalance - parsed.amount
            }
            val newAcc = AccountEntity(
                name = "${preset?.name ?: parsed.bankName} Credit Card",
                bankKey = preset?.key ?: "other",
                type = AccountType.CREDIT_CARD,
                balance = seedBalance,
                last4 = parsed.last4,
                senderAliases = sender.ifBlank { preset?.senderAliases.orEmpty() },
                colorHex = preset?.colorHex ?: 0xFF0369A1,
                lastReportedBalance = parsed.reportedBalance,
                lastReportedAt = if (parsed.reportedBalance != null) timestamp else 0L,
                excludeFromTotal = true
            )
            matchedId = db.accountDao().insert(newAcc)
            TransactionNotifier.showAlert(
                context,
                9300 + (parsed.last4.hashCode() and 0xFF),
                "\uD83D\uDCB3 We added your credit card •••• ${parsed.last4}",
                "It just paid ${formatEgp(parsed.amount)} at ${parsed.merchant}. Open Accounts to add its limit and due date."
            )
        }
        val targetAccountId = matchedId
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
            parsed.amount + ((parsed.amount + 500L) / 1000L).coerceAtMost(2000L) // 0.1% fee, capped at EGP 20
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
            val allSincePrev = db.transactionDao().getSince(
                java.util.Calendar.getInstance().apply {
                    timeInMillis = monthStart
                    add(java.util.Calendar.MONTH, -1)
                }.timeInMillis
            )
            val spent = allSincePrev
                .filter { it.timestamp >= monthStart && it.type == TransactionType.EXPENSE && it.category.equals(tx.category, ignoreCase = true) }
                .sumOf { it.amount }
            val lastMonthSpent = allSincePrev
                .filter { it.timestamp < monthStart && it.type == TransactionType.EXPENSE && it.category.equals(tx.category, ignoreCase = true) }
                .sumOf { it.amount }
            val effectiveLimit = com.masarifi.app.domain.effectiveBudgetLimit(
                baseLimit = budget.monthlyLimit,
                lastMonthSpent = lastMonthSpent,
                carryOverEnabled = prefs.budgetCarryOver.first()
            )
            val ratio = if (effectiveLimit > 0L) spent.toDouble() / effectiveLimit.toDouble() else 0.0
            when (com.masarifi.app.domain.budgetAlertLevel(ratio)) {
                100 -> {
                    TransactionNotifier.showAlert(
                        context,
                        9001,
                        "Budget Exceeded: ${tx.category}",
                        "Spent ${formatEgp(spent)} of ${formatEgp(effectiveLimit)}"
                    )
                    if (prefs.roastEnabled.first()) {
                        TransactionNotifier.showAlert(
                            context,
                            9003,
                            "Roast Alert",
                            "Another ${formatEgp(tx.amount)} at ${tx.merchant}? Your ${tx.category} budget is crying."
                        )
                    }
                }
                80 -> TransactionNotifier.showAlert(
                    context,
                    9002,
                    "Budget Warning: ${tx.category}",
                    "You reached ${(ratio * 100).toInt()}% (${formatEgp(spent)} / ${formatEgp(effectiveLimit)})"
                )
                50 -> TransactionNotifier.showAlert(
                    context,
                    9005,
                    "Halfway There: ${tx.category}",
                    "You reached ${(ratio * 100).toInt()}% (${formatEgp(spent)} / ${formatEgp(effectiveLimit)})"
                )
            }
        }

        // Bill spike alert: compare against saved commitment of matching name.
        val matchingBill = db.commitmentDao().getAll().firstOrNull { c ->
            !c.kind.isIncoming &&
                (tx.merchant.contains(c.title, ignoreCase = true) || c.title.contains(tx.merchant, ignoreCase = true))
        }
        if (matchingBill != null && tx.amount * 100L > matchingBill.amountInEgp * 105L) {
            TransactionNotifier.showAlert(
                context,
                9004,
                "Bill Spike: ${matchingBill.title}",
                "Charged ${formatEgp(tx.amount)} vs expected ${formatEgp(matchingBill.amountInEgp)}"
            )
        }
    }

    suspend fun buildJsonBackup(): String = BackupCodec.encode(
        BackupData(
            schemaVersion = BackupCodec.SCHEMA_VERSION,
            accounts = db.accountDao().getAll(),
            transactions = db.transactionDao().getAll(),
            commitments = db.commitmentDao().getAll(),
            parserRules = db.parserRuleDao().getAll(),
            merchantRules = db.merchantRuleDao().getAll(),
            ignoredEntries = db.ignoredEntryDao().getAll(),
            budgets = db.categoryBudgetDao().getAll(),
            debts = db.debtDao().getAll(),
            ignoredMessages = db.ignoredMessageDao().getAll(),
            prefs = prefs.backupSnapshot()
        )
    )

    suspend fun restoreFromJson(jsonText: String): Result<String> = runCatching {
        // Parse and validate every record before clearing anything, so a malformed
        // or foreign file cannot wipe existing data.
        val data = BackupCodec.decode(jsonText)

        db.withTransaction {
            db.transactionDao().clearAll()
            db.accountDao().clearAll()
            db.commitmentDao().clearAll()
            db.categoryBudgetDao().clearAll()
            db.debtDao().clearAll()
            db.merchantRuleDao().clearAll()
            db.ignoredEntryDao().clearAll()
            // Schema 1 backups have no parser-rule or missed-message sections.
            // Null means "not in the backup", so current rows stay untouched;
            // schema 2 always carries both sections, even when empty.
            if (data.parserRules != null) db.parserRuleDao().clearAll()
            if (data.ignoredMessages != null) db.ignoredMessageDao().clearAll()

            // Ids are preserved on insert, so account references, linked transfers,
            // converted-message links and paid/paused commitment keys keep pointing
            // at the same rows. References to rows the backup does not contain are
            // dropped or fall back instead of pointing at unrelated new rows.
            val accountIds = mutableSetOf<Long>()
            data.accounts.forEach { acc ->
                val insertedId = db.accountDao().insert(acc)
                accountIds += if (acc.id > 0L) acc.id else insertedId
            }
            val fallbackAccId = accountIds.firstOrNull() ?: 0L
            val transactionIds = data.transactions.map { it.id }.filter { it > 0L }.toSet()
            data.transactions.forEach { tx ->
                db.transactionDao().insert(
                    tx.copy(
                        accountId = if (tx.accountId in accountIds) tx.accountId else fallbackAccId,
                        toAccountId = tx.toAccountId?.takeIf { it in accountIds },
                        linkedTransferId = tx.linkedTransferId?.takeIf { it in transactionIds }
                    )
                )
            }
            data.commitments.forEach { c ->
                db.commitmentDao().insert(
                    c.copy(linkedAccountId = c.linkedAccountId?.takeIf { it in accountIds })
                )
            }
            data.budgets.forEach { db.categoryBudgetDao().insert(it) }
            data.debts.forEach { db.debtDao().insert(it) }
            data.merchantRules.forEach { db.merchantRuleDao().insert(it) }
            data.ignoredEntries.forEach { db.ignoredEntryDao().insert(it) }
            data.parserRules?.forEach { db.parserRuleDao().insert(it) }
            data.ignoredMessages?.forEach { msg ->
                db.ignoredMessageDao().insert(
                    msg.copy(convertedTransactionId = msg.convertedTransactionId?.takeIf { it in transactionIds })
                )
            }
        }
        prefs.restoreBackupPrefs(data.prefs)
        // Schema 2/3 restores exactly what was backed up, including an intentionally
        // trimmed parser-rule set, so defaults are only seeded for old backups or
        // a backup with no accounts at all.
        if (data.schemaVersion < 2 || data.accounts.isEmpty()) seedDefaultsIfNeeded()
        MasarifiWidgetUpdater.refresh(context)
        "Restored ${data.accounts.size} accounts, ${data.transactions.size} transactions, " +
            "${data.commitments.size} commitments, ${(data.parserRules ?: emptyList()).size} parser rules, " +
            "${(data.ignoredMessages ?: emptyList()).size} missed messages."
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
                put("amountMinor", t.amount)
                put("category", t.category)
                put("merchant", t.merchant)
                put("note", "[$label] ${t.note}".trim())
                put("timestamp", t.timestamp)
            })
        }
        root.put("householdSchema", 2) // amounts are integer piasters in amountMinor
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
            // Household schema 2 carries amountMinor piasters; older files carry decimal pounds.
            val amt = if (o.has("amountMinor")) o.optLong("amountMinor", 0L)
                else o.optDouble("amount", 0.0).toPiasters()
            val merchant = o.optString("merchant", member)
            if (amt <= 0L || "$ts:$amt:$merchant" in existingSet) continue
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
        const val BACKUP_APP_TAG = BackupCodec.APP_TAG
        const val BACKUP_SCHEMA_VERSION = BackupCodec.SCHEMA_VERSION
    }
}

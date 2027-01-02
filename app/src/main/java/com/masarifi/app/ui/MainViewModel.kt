package com.masarifi.app.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.masarifi.app.MasarifiApp
import com.masarifi.app.data.DataExporter
import com.masarifi.app.data.model.AccountEntity
import com.masarifi.app.data.model.CategoryBudgetEntity
import com.masarifi.app.data.model.CommitmentEntity
import com.masarifi.app.data.model.DebtEntity
import com.masarifi.app.data.model.EgyptianPresets
import com.masarifi.app.data.model.IgnoredEntryEntity
import com.masarifi.app.data.model.MerchantRuleEntity
import com.masarifi.app.data.model.ParserRuleEntity
import com.masarifi.app.data.model.ThemeMode
import com.masarifi.app.data.model.TransactionEntity
import com.masarifi.app.data.model.TransactionType
import com.masarifi.app.domain.CustomCategoriesState
import com.masarifi.app.domain.CustomCategory
import com.masarifi.app.domain.addCustomCategory
import com.masarifi.app.domain.addCustomGroup
import com.masarifi.app.domain.addIgnoredCard
import com.masarifi.app.domain.decodeCustomCategories
import com.masarifi.app.domain.encodeCustomCategories
import com.masarifi.app.domain.removeCustomCategory
import com.masarifi.app.domain.moveAccountInOrder
import com.masarifi.app.domain.removeIgnoredCard
import com.masarifi.app.domain.sortAccountsByOrder
import com.masarifi.app.parser.ParseOutcome
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as MasarifiApp
    private val repo = app.repository
    private val prefs = app.prefs

    val accounts = combine(repo.accounts, prefs.accountOrderCsv) { list, orderCsv ->
        sortAccountsByOrder(list, orderCsv)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val transactions = repo.transactions.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val commitments = repo.commitments.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val parserRules = repo.parserRules.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val merchantRules = repo.merchantRules.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val ignoredEntries = repo.ignoredEntries.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val ignoredMessages = repo.ignoredMessages.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val lastSmsIngestAt = prefs.lastSmsIngestAt.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)
    val lastNotifIngestAt = prefs.lastNotifIngestAt.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)
    val notesJson = prefs.notesJson.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")
    val goalsJson = prefs.goalsJson.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")
    val storeTabsJson = prefs.storeTabsJson.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")
    val budgets = repo.budgets.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val debts = repo.debts.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val themeMode = prefs.themeMode.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeMode.SYSTEM)
    val biometricEnabled = prefs.biometricEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val autoCaptureEnabled = prefs.autoCaptureEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    val smsTrackingEnabled = prefs.smsTrackingEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    val notifTrackingEnabled = prefs.notifTrackingEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    val allowedNotifApps = prefs.allowedNotifApps.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")
    val atmToCashWallet = prefs.atmToCashWallet.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val privacyMode = prefs.privacyMode.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val flipToHide = prefs.flipToHide.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val monthStartDay = prefs.monthStartDay.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 1)
    val askSaveMerchantRule = prefs.askSaveMerchantRule.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    val dailyReminders = prefs.dailyReminders.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val ccDueReminders = prefs.ccDueReminders.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    val roastEnabled = prefs.roastEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val filterChips = prefs.filterChips.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EgyptianPresets.defaultFilterChips)
    val userName = prefs.userName.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")
    val userEmail = prefs.userEmail.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")
    val defaultAccountId = prefs.defaultAccountId.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), -1L)
    val onboardingDone = prefs.onboardingDone.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    val paidCommitments = prefs.paidCommitments.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")
    val pausedCommitments = prefs.pausedCommitments.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")
    val autoInstapayFee = prefs.autoInstapayFee.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val appLanguage = prefs.appLanguage.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "en")
    val ignoredCardsCsv = prefs.ignoredCardsCsv.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")
    val monthStartSalaryMode = prefs.monthStartSalaryMode.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val dismissedNeedsAnswerCsv = prefs.dismissedNeedsAnswerCsv.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")
    val appPinHash = prefs.appPinHash.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")
    val budgetCarryOver = prefs.budgetCarryOver.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun dismissNeedsAnswer(id: String) = viewModelScope.launch {
        prefs.setDismissedNeedsAnswerCsv(
            com.masarifi.app.domain.addDismissedNeedsAnswer(dismissedNeedsAnswerCsv.value, id)
        )
    }
    val customCategories = prefs.customCategoriesJson.map { decodeCustomCategories(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CustomCategoriesState())

    private val _testResult = MutableStateFlow<ParseOutcome?>(null)
    val testResult: StateFlow<ParseOutcome?> = _testResult.asStateFlow()

    private val _rulePreview = MutableStateFlow<List<String>?>(null)
    val rulePreview: StateFlow<List<String>?> = _rulePreview.asStateFlow()

    fun previewRule(rule: ParserRuleEntity) = viewModelScope.launch {
        _rulePreview.value = repo.previewRuleOnInbox(rule, limit = 500)
    }
    fun clearRulePreview() { _rulePreview.value = null }

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun clearStatus() { _statusMessage.value = null }

    fun saveAccount(account: AccountEntity) = viewModelScope.launch { repo.saveAccount(account) }
    fun deleteAccount(account: AccountEntity) = viewModelScope.launch { repo.deleteAccount(account) }

    fun moveTransactionsAndDeleteAccount(account: AccountEntity, target: AccountEntity) = viewModelScope.launch {
        repo.moveTransactionsToAccount(account, target)
        repo.deleteAccount(account)
    }

    fun addTransaction(
        accountId: Long,
        type: TransactionType,
        amount: Long,
        category: String,
        merchant: String,
        note: String = "",
        toAccountId: Long? = null,
        photoUri: String = "",
        tripTag: String = "",
        timestamp: Long = System.currentTimeMillis()
    ) = viewModelScope.launch {
        repo.addManualTransaction(accountId, type, amount, category, merchant, note, toAccountId, timestamp = timestamp, photoUri = photoUri, tripTag = tripTag)
    }

    fun updateTransactionFull(tx: TransactionEntity) = viewModelScope.launch {
        repo.updateTransactionFull(tx)
    }

    fun updateCategory(txId: Long, category: String) = viewModelScope.launch {
        repo.updateTransactionCategory(txId, category)
    }

    fun updateTransactionDetails(txId: Long, category: String, note: String, tripTag: String, photoUri: String) = viewModelScope.launch {
        repo.updateTransactionDetails(txId, category, note, tripTag, photoUri)
    }

    fun markAsTransfer(txId: Long) = viewModelScope.launch { repo.convertToTransfer(txId) }
    fun deleteTransaction(txId: Long) = viewModelScope.launch { repo.deleteAndRevertTransaction(txId) }

    fun saveCommitment(c: CommitmentEntity) = viewModelScope.launch { repo.saveCommitment(c) }
    fun deleteCommitment(c: CommitmentEntity) = viewModelScope.launch { repo.deleteCommitment(c) }

    fun saveRule(rule: ParserRuleEntity) = viewModelScope.launch { repo.saveParserRule(rule) }
    fun deleteRule(rule: ParserRuleEntity) = viewModelScope.launch { repo.deleteParserRule(rule) }

    fun saveMerchantRule(pattern: String, category: String) = viewModelScope.launch { repo.saveMerchantRule(pattern, category) }
    fun deleteMerchantRule(rule: MerchantRuleEntity) = viewModelScope.launch { repo.deleteMerchantRule(rule) }

    fun saveIgnoredEntry(value: String, isTextPhrase: Boolean) = viewModelScope.launch { repo.saveIgnoredEntry(value, isTextPhrase) }
    fun deleteIgnoredEntry(entry: IgnoredEntryEntity) = viewModelScope.launch { repo.deleteIgnoredEntry(entry) }

    fun dismissIgnoredMessage(id: Long) = viewModelScope.launch { repo.dismissIgnoredMessage(id) }

    fun convertIgnoredMessage(
        msgId: Long,
        accountId: Long,
        type: TransactionType,
        amount: Long,
        category: String,
        merchant: String,
        note: String
    ) = viewModelScope.launch {
        val txId = repo.addManualTransaction(accountId, type, amount, category, merchant, note)
        if (txId > 0L) repo.markIgnoredMessageConverted(msgId, txId)
    }

    fun reconcileAccount(accountId: Long) = viewModelScope.launch {
        val tx = repo.reconcileAccountToReported(accountId)
        _statusMessage.value = if (tx != null) "Account reconciled to bank figure." else "Account already matches."
    }

    fun saveBudget(category: String, limit: Long) = viewModelScope.launch { repo.saveBudget(category, limit) }
    fun deleteBudget(budget: CategoryBudgetEntity) = viewModelScope.launch { repo.deleteBudget(budget) }

    fun saveDebt(debt: DebtEntity) = viewModelScope.launch { repo.saveDebt(debt) }
    fun deleteDebt(debt: DebtEntity) = viewModelScope.launch { repo.deleteDebt(debt) }

    fun runParserTest(sender: String, body: String, packageName: String = "") = viewModelScope.launch {
        _testResult.value = repo.testParse(sender, body, packageName)
    }

    fun importPastSms() = viewModelScope.launch {
        val count = repo.importPastSms()
        _statusMessage.value = "Imported $count transaction(s) from SMS inbox."
    }

    // Exporters already take a transaction list, so scope is a filter here:
    // current cycle respects the fixed-day / salary-arrival month start.
    private suspend fun scopedTransactions(currentCycleOnly: Boolean): List<TransactionEntity> {
        val all = repo.allTransactions()
        if (!currentCycleOnly) return all
        val start = com.masarifi.app.domain.cycleStartMillis(
            all, monthStartSalaryMode.value, monthStartDay.value
        )
        return all.filter { it.timestamp >= start }
    }

    fun exportCsv(context: Context, currentCycleOnly: Boolean = false) = viewModelScope.launch {
        val csv = DataExporter.buildCsv(scopedTransactions(currentCycleOnly), repo.allAccounts())
        DataExporter.shareTextReport(context, "Poundy Transactions (CSV)", csv)
    }

    fun exportHtml(context: Context, currentCycleOnly: Boolean = false) = viewModelScope.launch {
        val html = DataExporter.buildHtmlReport(scopedTransactions(currentCycleOnly), repo.allAccounts())
        DataExporter.shareTextReport(context, "Poundy Report (HTML)", html)
    }

    fun exportPdf(context: Context, currentCycleOnly: Boolean = false) = viewModelScope.launch {
        runCatching { DataExporter.sharePdfReport(context, scopedTransactions(currentCycleOnly), repo.allAccounts()) }
            .onFailure { _statusMessage.value = "PDF export failed: ${it.message}" }
    }

    fun exportJsonBackup(context: Context) = viewModelScope.launch {
        DataExporter.shareTextReport(context, "Poundy Backup (JSON)", repo.buildJsonBackup())
    }

    fun emailBackup(context: Context, email: String, password: String) {
        // Email leaves the device, so an emailed backup is always encrypted.
        // Plain JSON backups remain available through Save File only.
        if (password.isBlank()) {
            _statusMessage.value =
                "Set a backup password first. Email backups are always encrypted, so Poundy will not email a plain backup."
            return
        }
        viewModelScope.launch {
        runCatching {
            val raw = repo.buildJsonBackup()
            val payload = com.masarifi.app.data.BackupCrypto.encrypt(raw, password)
            val dir = java.io.File(context.cacheDir, "reports").apply { mkdirs() }
            val file = java.io.File(dir, "poundy_backup.json")
            file.writeText(payload, Charsets.UTF_8)
            val uri = androidx.core.content.FileProvider.getUriForFile(
                context, "${context.packageName}.fileprovider", file
            )
            val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                type = "application/json"
                if (email.isNotBlank()) putExtra(android.content.Intent.EXTRA_EMAIL, arrayOf(email.trim()))
                putExtra(android.content.Intent.EXTRA_SUBJECT, "Poundy Backup")
                putExtra(android.content.Intent.EXTRA_TEXT, "Attached is your Poundy backup file. Save it and restore from Settings > Restore File.")
                putExtra(android.content.Intent.EXTRA_STREAM, uri)
                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(android.content.Intent.createChooser(intent, "Send Poundy Backup").addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure {
            _statusMessage.value = "Email backup failed: ${it.message}"
        }
        }
    }

    fun saveBackupToUri(context: Context, uri: android.net.Uri, password: String = "") = viewModelScope.launch {
        runCatching {
            val raw = repo.buildJsonBackup()
            val payload = if (password.isNotBlank()) com.masarifi.app.data.BackupCrypto.encrypt(raw, password) else raw
            context.contentResolver.openOutputStream(uri)?.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
        }.onSuccess {
            _statusMessage.value = if (password.isNotBlank()) "Encrypted backup saved." else "Backup file saved."
        }.onFailure {
            _statusMessage.value = "Backup failed: ${it.message}"
        }
    }

    fun restoreBackupFromUri(context: Context, uri: android.net.Uri, password: String = "") = viewModelScope.launch {
        runCatching {
            val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText().orEmpty()
            val plain = if (com.masarifi.app.data.BackupCrypto.isEncrypted(content)) {
                com.masarifi.app.data.BackupCrypto.decrypt(content, password).getOrThrow()
            } else content
            repo.restoreFromJson(plain).getOrThrow()
        }.onSuccess {
            _statusMessage.value = it
        }.onFailure {
            // A rejected file explains itself; a decrypt failure does not, so keep the old wording there.
            _statusMessage.value = if (it is IllegalArgumentException) {
                it.message ?: "Restore failed: invalid file."
            } else {
                "Restore failed: wrong password or invalid file."
            }
        }
    }

    fun refreshFxRates() = viewModelScope.launch {
        _statusMessage.value = repo.refreshFxRates().getOrElse { it.message ?: "Failed to fetch rates." }
    }

    fun shareHouseholdFile(context: Context) = viewModelScope.launch {
        val json = repo.buildHouseholdJson(userName.value)
        DataExporter.shareTextReport(context, "Poundy Household Sync", json)
    }

    fun importHouseholdFile(context: Context, uri: android.net.Uri) = viewModelScope.launch {
        runCatching {
            val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText().orEmpty()
            repo.mergeHouseholdJson(content).getOrThrow()
        }.onSuccess {
            _statusMessage.value = it
        }.onFailure {
            _statusMessage.value = "Could not import household file."
        }
    }

    fun resetAllData() = viewModelScope.launch {
        repo.resetAllData()
        _statusMessage.value = "All data reset."
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { prefs.setThemeMode(mode) }
    fun setBiometricEnabled(v: Boolean) = viewModelScope.launch { prefs.setBiometricEnabled(v) }
    fun setAppPin(pin: String) = viewModelScope.launch { prefs.setAppPinHash(com.masarifi.app.domain.hashPin(pin)) }
    fun setBudgetCarryOver(v: Boolean) = viewModelScope.launch { prefs.setBudgetCarryOver(v) }
    fun setAutoCaptureEnabled(v: Boolean) = viewModelScope.launch { prefs.setAutoCaptureEnabled(v) }
    fun setSmsTrackingEnabled(v: Boolean) = viewModelScope.launch { prefs.setSmsTrackingEnabled(v) }
    fun setNotifTrackingEnabled(v: Boolean) = viewModelScope.launch { prefs.setNotifTrackingEnabled(v) }
    fun setAllowedNotifApps(v: String) = viewModelScope.launch { prefs.setAllowedNotifApps(v) }
    fun setAtmToCashWallet(v: Boolean) = viewModelScope.launch { prefs.setAtmToCashWallet(v) }
    fun setPrivacyMode(v: Boolean) = viewModelScope.launch { prefs.setPrivacyMode(v) }
    fun setFlipToHide(v: Boolean) = viewModelScope.launch { prefs.setFlipToHide(v) }
    fun setMonthStartSalaryMode(v: Boolean) = viewModelScope.launch { prefs.setMonthStartSalaryMode(v) }
    fun setMonthStartDay(v: Int) = viewModelScope.launch { prefs.setMonthStartDay(v) }
    fun setAskSaveMerchantRule(v: Boolean) = viewModelScope.launch { prefs.setAskSaveMerchantRule(v) }
    fun setDailyReminders(v: Boolean) = viewModelScope.launch { prefs.setDailyReminders(v) }
    fun setCcDueReminders(v: Boolean) = viewModelScope.launch { prefs.setCcDueReminders(v) }
    fun setRoastEnabled(v: Boolean) = viewModelScope.launch { prefs.setRoastEnabled(v) }
    fun setFilterChips(v: String) = viewModelScope.launch { prefs.setFilterChips(v) }
    fun setUserName(v: String) = viewModelScope.launch { prefs.setUserName(v) }
    fun setUserEmail(v: String) = viewModelScope.launch { prefs.setUserEmail(v) }
    fun setDefaultAccountId(id: Long) = viewModelScope.launch { prefs.setDefaultAccountId(id) }
    fun setOnboardingDone(v: Boolean) = viewModelScope.launch { prefs.setOnboardingDone(v) }

    fun toggleCommitmentPaid(key: String) = viewModelScope.launch {
        val current = paidCommitments.value.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableSet()
        if (!current.add(key)) current.remove(key)
        prefs.setPaidCommitments(current.joinToString(","))
    }

    fun toggleCommitmentPaused(id: Long) = viewModelScope.launch {
        val key = id.toString()
        val current = pausedCommitments.value.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableSet()
        if (!current.add(key)) current.remove(key)
        prefs.setPausedCommitments(current.joinToString(","))
    }
    fun setAutoInstapayFee(v: Boolean) = viewModelScope.launch { prefs.setAutoInstapayFee(v) }
    fun setAppLanguage(code: String) = viewModelScope.launch { prefs.setAppLanguage(code) }
    fun setNotesJson(json: String) = viewModelScope.launch { prefs.setNotesJson(json) }
    fun setGoalsJson(json: String) = viewModelScope.launch { prefs.setGoalsJson(json) }
    fun setStoreTabsJson(json: String) = viewModelScope.launch { prefs.setStoreTabsJson(json) }

    fun addIgnoredCardLast4(last4: String) = viewModelScope.launch {
        prefs.setIgnoredCardsCsv(addIgnoredCard(ignoredCardsCsv.value, last4))
    }
    fun removeIgnoredCardLast4(last4: String) = viewModelScope.launch {
        prefs.setIgnoredCardsCsv(removeIgnoredCard(ignoredCardsCsv.value, last4))
    }

    fun addCustomCategory(category: CustomCategory) = viewModelScope.launch {
        prefs.setCustomCategoriesJson(encodeCustomCategories(addCustomCategory(customCategories.value, category)))
    }
    fun addCustomGroup(group: String) = viewModelScope.launch {
        prefs.setCustomCategoriesJson(encodeCustomCategories(addCustomGroup(customCategories.value, group)))
    }
    fun deleteCustomCategory(name: String) = viewModelScope.launch {
        repo.moveCategoryTransactionsToOther(name)
        prefs.setCustomCategoriesJson(encodeCustomCategories(removeCustomCategory(customCategories.value, name)))
    }

    fun moveAccount(accountId: Long, direction: Int) = viewModelScope.launch {
        val current = accounts.value
        val orderCsv = current.joinToString(",") { it.id.toString() }
        prefs.setAccountOrderCsv(moveAccountInOrder(current, orderCsv, accountId, direction))
    }
}

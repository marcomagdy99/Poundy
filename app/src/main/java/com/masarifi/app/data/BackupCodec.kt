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
import com.masarifi.app.domain.toPiasters
import org.json.JSONArray
import org.json.JSONObject

/**
 * User settings carried in a backup. Every field is nullable: null means the backup
 * did not carry the setting (schema 1 backups only carried a few), so restore leaves
 * the current value untouched instead of resetting it.
 *
 * The biometric lock setting is deliberately not backed up. It is a device security
 * setting, and restoring it onto a device without biometrics could lock the user out.
 */
data class BackupPrefs(
    val themeMode: String? = null,
    val autoCaptureEnabled: Boolean? = null,
    val smsTrackingEnabled: Boolean? = null,
    val notifTrackingEnabled: Boolean? = null,
    val allowedNotifApps: String? = null,
    val atmToCashWallet: Boolean? = null,
    val privacyMode: Boolean? = null,
    val flipToHide: Boolean? = null,
    val monthStartDay: Int? = null,
    val askSaveMerchantRule: Boolean? = null,
    val dailyReminders: Boolean? = null,
    val ccDueReminders: Boolean? = null,
    val roastEnabled: Boolean? = null,
    val filterChips: String? = null,
    val userName: String? = null,
    val userEmail: String? = null,
    val defaultAccountId: Long? = null,
    val onboardingDone: Boolean? = null,
    val paidCommitments: String? = null,
    val pausedCommitments: String? = null,
    val autoInstapayFee: Boolean? = null,
    val appLanguage: String? = null,
    val lastSmsIngestAt: Long? = null,
    val lastNotifIngestAt: Long? = null,
    val notesJson: String? = null,
    val goalsJson: String? = null,
    val storeTabsJson: String? = null,
    val accountOrderCsv: String? = null,
    val ignoredCardsCsv: String? = null,
    val monthStartSalaryMode: Boolean? = null,
    val customCategoriesJson: String? = null
)

/**
 * Everything a backup carries. [parserRules] and [ignoredMessages] are nullable
 * because schema 1 backups did not contain those sections at all: null means
 * "section absent, leave current rows alone", while an empty list means the
 * backup really had none and restore clears them.
 */
data class BackupData(
    val schemaVersion: Int,
    val accounts: List<AccountEntity>,
    val transactions: List<TransactionEntity>,
    val commitments: List<CommitmentEntity>,
    val parserRules: List<ParserRuleEntity>?,
    val merchantRules: List<MerchantRuleEntity>,
    val ignoredEntries: List<IgnoredEntryEntity>,
    val budgets: List<CategoryBudgetEntity>,
    val debts: List<DebtEntity>,
    val ignoredMessages: List<IgnoredMessageEntity>?,
    val prefs: BackupPrefs
)

/**
 * Schema 3 backup format. Money fields are integer piasters; schema 1 and 2
 * carried decimal pounds and are converted on decode. Compared with schema 1
 * schema 2 and 3 carry every Room table and
 * every entity field (including raw message text, dedupe fingerprints, transfer
 * links, reported balances, parser rules and missed messages), plus the user
 * settings in DataStore. Entity ids are preserved so every cross reference
 * (account ids, linked transfers, converted messages, paid/paused commitment
 * keys, the default account) still points at the same row after restore.
 *
 * Schema 1 backups still decode: fields they never carried fall back to the same
 * defaults the old restore used.
 */
object BackupCodec {
    const val APP_TAG = "poundy"
    const val SCHEMA_VERSION = 3

    fun encode(data: BackupData, exportedAt: Long = System.currentTimeMillis()): String {
        val root = JSONObject()
        // Magic header: decode refuses any file that does not carry it, so a foreign JSON
        // file (a household sync export, a CSV renamed to .json) can never clear the database.
        root.put("app", APP_TAG)
        root.put("schema", SCHEMA_VERSION)
        root.put("exportedAt", exportedAt)
        root.put("accounts", JSONArray().apply {
            data.accounts.forEach { a ->
                put(JSONObject().apply {
                    put("oldId", a.id)
                    put("name", a.name); put("bankKey", a.bankKey); put("type", a.type.name)
                    put("balance", a.balance); put("creditLimit", a.creditLimit)
                    put("last4", a.last4); put("senderAliases", a.senderAliases); put("colorHex", a.colorHex)
                    put("createdAt", a.createdAt)
                    put("excludeFromTotal", a.excludeFromTotal)
                    putNullable("lastReportedBalance", a.lastReportedBalance)
                    put("lastReportedAt", a.lastReportedAt)
                })
            }
        })
        root.put("transactions", JSONArray().apply {
            data.transactions.forEach { t ->
                put(JSONObject().apply {
                    put("oldId", t.id)
                    put("accountId", t.accountId)
                    putNullable("toAccountId", t.toAccountId)
                    put("type", t.type.name); put("amount", t.amount)
                    put("category", t.category); put("merchant", t.merchant); put("note", t.note)
                    put("source", t.source.name); put("rawMessage", t.rawMessage)
                    put("fingerprint", t.fingerprint)
                    putNullable("linkedTransferId", t.linkedTransferId)
                    put("timestamp", t.timestamp)
                    put("photoUri", t.photoUri); put("tripTag", t.tripTag)
                    putNullable("reportedBalance", t.reportedBalance)
                })
            }
        })
        root.put("commitments", JSONArray().apply {
            data.commitments.forEach { c ->
                put(JSONObject().apply {
                    put("oldId", c.id)
                    put("kind", c.kind.name); put("title", c.title); put("provider", c.provider)
                    put("amount", c.amount); put("dueDay", c.dueDay); put("totalMonths", c.totalMonths)
                    put("paidMonths", c.paidMonths); put("startDateMillis", c.startDateMillis)
                    put("gam3eyaTurn", c.gam3eyaTurn); put("gam3eyaCollected", c.gam3eyaCollected)
                    put("interestRate", c.interestRate); put("payoutCycleMonths", c.payoutCycleMonths)
                    put("colorHex", c.colorHex)
                    putNullable("linkedAccountId", c.linkedAccountId)
                    put("billingCycle", c.billingCycle); put("whoAdds", c.whoAdds)
                    put("remindDaysBefore", c.remindDaysBefore); put("note", c.note)
                    put("currency", c.currency); put("exchangeRate", c.exchangeRate)
                })
            }
        })
        root.put("parserRules", JSONArray().apply {
            (data.parserRules ?: emptyList()).forEach { r ->
                put(JSONObject().apply {
                    put("oldId", r.id)
                    put("bankName", r.bankName); put("senderPatterns", r.senderPatterns)
                    put("debitKeywords", r.debitKeywords); put("creditKeywords", r.creditKeywords)
                    put("ignoreKeywords", r.ignoreKeywords); put("packageName", r.packageName)
                    put("enabled", r.enabled)
                })
            }
        })
        root.put("merchantRules", JSONArray().apply {
            data.merchantRules.forEach { m ->
                put(JSONObject().apply {
                    put("oldId", m.id)
                    put("merchantPattern", m.merchantPattern); put("category", m.category)
                })
            }
        })
        root.put("ignoredEntries", JSONArray().apply {
            data.ignoredEntries.forEach { ig ->
                put(JSONObject().apply {
                    put("oldId", ig.id)
                    put("value", ig.value); put("isTextPhrase", ig.isTextPhrase)
                })
            }
        })
        root.put("budgets", JSONArray().apply {
            data.budgets.forEach { b ->
                put(JSONObject().apply {
                    put("oldId", b.id)
                    put("category", b.category); put("monthlyLimit", b.monthlyLimit)
                })
            }
        })
        root.put("debts", JSONArray().apply {
            data.debts.forEach { d ->
                put(JSONObject().apply {
                    put("oldId", d.id)
                    put("personName", d.personName); put("amount", d.amount)
                    put("isOwedToMe", d.isOwedToMe); put("note", d.note)
                    put("settled", d.settled); put("timestamp", d.timestamp)
                })
            }
        })
        root.put("ignoredMessages", JSONArray().apply {
            (data.ignoredMessages ?: emptyList()).forEach { m ->
                put(JSONObject().apply {
                    put("oldId", m.id)
                    put("timestamp", m.timestamp); put("source", m.source)
                    put("sender", m.sender); put("packageName", m.packageName)
                    put("rawText", m.rawText); put("reason", m.reason); put("status", m.status)
                    putNullable("convertedTransactionId", m.convertedTransactionId)
                })
            }
        })
        root.put("prefs", encodePrefs(data.prefs))
        // Schema 1 top-level copies, kept so the file stays readable by eye and by
        // anything that already looks for these keys.
        root.put("notesJson", data.prefs.notesJson ?: "")
        root.put("goalsJson", data.prefs.goalsJson ?: "")
        root.put("storeTabsJson", data.prefs.storeTabsJson ?: "")
        root.put("userEmail", data.prefs.userEmail ?: "")
        return root.toString(2)
    }

    /**
     * Parses and validates a whole backup before anything is cleared. Throws
     * [IllegalArgumentException] with a user-facing message on any problem.
     */
    fun decode(jsonText: String): BackupData {
        val root = runCatching { JSONObject(jsonText) }.getOrElse {
            throw IllegalArgumentException("That file is not a Poundy backup: it is not readable JSON. Nothing was changed.")
        }
        val app = root.optString("app", "")
        val schema = root.optInt("schema", 0)
        if (!app.equals(APP_TAG, ignoreCase = true) || schema < 1) {
            throw IllegalArgumentException(
                "That file is not a Poundy backup (missing the Poundy header). Use a file saved from Export & Encrypted Backup. Nothing was changed."
            )
        }
        if (schema > SCHEMA_VERSION) {
            throw IllegalArgumentException(
                "That backup was written by a newer version of Poundy (schema $schema, this app reads $SCHEMA_VERSION). Nothing was changed."
            )
        }
        if (root.optJSONArray("accounts") == null) {
            throw IllegalArgumentException(
                "That file is not a Poundy backup: it has no accounts section. A household sync file cannot be restored here. Nothing was changed."
            )
        }
        val requireIds = schema >= 2

        val accounts = parseArray(root, "accounts") { o ->
            AccountEntity(
                id = oldId(o, requireIds, "account"),
                name = o.optString("name", "Account"),
                bankKey = o.optString("bankKey", "cash"),
                type = enumOrDefault(o.optString("type"), AccountType.CASH),
                balance = money(o, "balance", schema, "account balance"),
                creditLimit = money(o, "creditLimit", schema, "credit limit"),
                last4 = o.optString("last4", ""),
                senderAliases = o.optString("senderAliases", ""),
                colorHex = o.optLong("colorHex", 0xFF0E7490),
                createdAt = o.optLong("createdAt", 0L).takeIf { it > 0L } ?: System.currentTimeMillis(),
                excludeFromTotal = o.optBoolean("excludeFromTotal", false),
                lastReportedBalance = o.optNullableMoney("lastReportedBalance", schema),
                lastReportedAt = o.optLong("lastReportedAt", 0L)
            )
        }
        val transactions = parseArray(root, "transactions") { o ->
            TransactionEntity(
                id = oldId(o, requireIds, "transaction"),
                accountId = o.optLong("accountId", -1L),
                toAccountId = o.optNullableLong("toAccountId"),
                type = enumOrDefault(o.optString("type"), TransactionType.EXPENSE),
                amount = money(o, "amount", schema, "transaction amount"),
                category = o.optString("category", "Other"),
                merchant = o.optString("merchant", "Transaction"),
                note = o.optString("note", ""),
                source = enumOrDefault(o.optString("source"), TransactionSource.MANUAL),
                rawMessage = o.optString("rawMessage", ""),
                fingerprint = o.optString("fingerprint", ""),
                linkedTransferId = o.optNullableLong("linkedTransferId"),
                timestamp = o.optLong("timestamp", 0L).takeIf { it > 0L } ?: System.currentTimeMillis(),
                photoUri = o.optString("photoUri", ""),
                tripTag = o.optString("tripTag", ""),
                reportedBalance = o.optNullableMoney("reportedBalance", schema)
            )
        }
        val commitments = parseArray(root, "commitments") { o ->
            CommitmentEntity(
                id = oldId(o, requireIds, "commitment"),
                kind = enumOrDefault(o.optString("kind"), CommitmentKind.SUBSCRIPTION),
                title = o.optString("title", "Bill"),
                provider = o.optString("provider", ""),
                amount = money(o, "amount", schema, "commitment amount"),
                dueDay = o.optInt("dueDay", 1),
                totalMonths = o.optInt("totalMonths", 0),
                paidMonths = o.optInt("paidMonths", 0),
                startDateMillis = o.optLong("startDateMillis", 0L).takeIf { it > 0L } ?: System.currentTimeMillis(),
                gam3eyaTurn = o.optInt("gam3eyaTurn", 1),
                gam3eyaCollected = o.optBoolean("gam3eyaCollected", false),
                interestRate = finite(o.optDouble("interestRate", 0.0), "interest rate"),
                payoutCycleMonths = o.optInt("payoutCycleMonths", 1),
                colorHex = o.optLong("colorHex", 0xFF0E7490),
                linkedAccountId = o.optNullableLong("linkedAccountId"),
                billingCycle = o.optString("billingCycle", "MONTHLY"),
                whoAdds = o.optString("whoAdds", "SMS"),
                remindDaysBefore = o.optInt("remindDaysBefore", 1),
                note = o.optString("note", ""),
                currency = o.optString("currency", "EGP"),
                exchangeRate = finite(o.optDouble("exchangeRate", 1.0), "exchange rate")
            )
        }
        val parserRules = if (root.has("parserRules")) parseArray(root, "parserRules") { o ->
            ParserRuleEntity(
                id = oldId(o, requireIds, "parser rule"),
                bankName = o.optString("bankName", ""),
                senderPatterns = o.optString("senderPatterns", ""),
                debitKeywords = o.optString("debitKeywords", ""),
                creditKeywords = o.optString("creditKeywords", ""),
                ignoreKeywords = o.optString("ignoreKeywords", ""),
                packageName = o.optString("packageName", ""),
                enabled = o.optBoolean("enabled", true)
            )
        } else null
        val merchantRules = parseArray(root, "merchantRules") { o ->
            MerchantRuleEntity(
                id = oldId(o, requireIds, "merchant rule"),
                merchantPattern = o.optString("merchantPattern", ""),
                category = o.optString("category", "Other")
            )
        }
        val ignoredEntries = parseArray(root, "ignoredEntries") { o ->
            IgnoredEntryEntity(
                id = oldId(o, requireIds, "ignored entry"),
                value = o.optString("value", ""),
                isTextPhrase = o.optBoolean("isTextPhrase", false)
            )
        }
        val budgets = parseArray(root, "budgets") { o ->
            CategoryBudgetEntity(
                id = oldId(o, requireIds, "budget"),
                category = o.optString("category", "Other"),
                monthlyLimit = money(o, "monthlyLimit", schema, "budget limit")
            )
        }
        val debts = parseArray(root, "debts") { o ->
            DebtEntity(
                id = oldId(o, requireIds, "debt"),
                personName = o.optString("personName", "Person"),
                amount = money(o, "amount", schema, "debt amount"),
                isOwedToMe = o.optBoolean("isOwedToMe", true),
                note = o.optString("note", ""),
                settled = o.optBoolean("settled", false),
                timestamp = o.optLong("timestamp", 0L).takeIf { it > 0L } ?: System.currentTimeMillis()
            )
        }
        val ignoredMessages = if (root.has("ignoredMessages")) parseArray(root, "ignoredMessages") { o ->
            IgnoredMessageEntity(
                id = oldId(o, requireIds, "missed message"),
                timestamp = o.optLong("timestamp", 0L).takeIf { it > 0L } ?: System.currentTimeMillis(),
                source = o.optString("source", "SMS"),
                sender = o.optString("sender", ""),
                packageName = o.optString("packageName", ""),
                rawText = o.optString("rawText", ""),
                reason = o.optString("reason", ""),
                status = o.optString("status", "new"),
                convertedTransactionId = o.optNullableLong("convertedTransactionId")
            )
        } else null

        checkUniqueIds("accounts", accounts.map { it.id })
        checkUniqueIds("transactions", transactions.map { it.id })
        checkUniqueIds("commitments", commitments.map { it.id })
        checkUniqueIds("parser rules", (parserRules ?: emptyList()).map { it.id })
        checkUniqueIds("merchant rules", merchantRules.map { it.id })
        checkUniqueIds("ignored entries", ignoredEntries.map { it.id })
        checkUniqueIds("budgets", budgets.map { it.id })
        checkUniqueIds("debts", debts.map { it.id })
        checkUniqueIds("missed messages", (ignoredMessages ?: emptyList()).map { it.id })

        return BackupData(
            schemaVersion = schema,
            accounts = accounts,
            transactions = transactions,
            commitments = commitments,
            parserRules = parserRules,
            merchantRules = merchantRules,
            ignoredEntries = ignoredEntries,
            budgets = budgets,
            debts = debts,
            ignoredMessages = ignoredMessages,
            prefs = decodePrefs(root)
        )
    }

    private fun encodePrefs(p: BackupPrefs): JSONObject = JSONObject().apply {
        putNullable("themeMode", p.themeMode)
        putNullable("autoCaptureEnabled", p.autoCaptureEnabled)
        putNullable("smsTrackingEnabled", p.smsTrackingEnabled)
        putNullable("notifTrackingEnabled", p.notifTrackingEnabled)
        putNullable("allowedNotifApps", p.allowedNotifApps)
        putNullable("atmToCashWallet", p.atmToCashWallet)
        putNullable("privacyMode", p.privacyMode)
        putNullable("flipToHide", p.flipToHide)
        putNullable("monthStartDay", p.monthStartDay)
        putNullable("askSaveMerchantRule", p.askSaveMerchantRule)
        putNullable("dailyReminders", p.dailyReminders)
        putNullable("ccDueReminders", p.ccDueReminders)
        putNullable("roastEnabled", p.roastEnabled)
        putNullable("filterChips", p.filterChips)
        putNullable("userName", p.userName)
        putNullable("userEmail", p.userEmail)
        putNullable("defaultAccountId", p.defaultAccountId)
        putNullable("onboardingDone", p.onboardingDone)
        putNullable("paidCommitments", p.paidCommitments)
        putNullable("pausedCommitments", p.pausedCommitments)
        putNullable("autoInstapayFee", p.autoInstapayFee)
        putNullable("appLanguage", p.appLanguage)
        putNullable("lastSmsIngestAt", p.lastSmsIngestAt)
        putNullable("lastNotifIngestAt", p.lastNotifIngestAt)
        putNullable("notesJson", p.notesJson)
        putNullable("goalsJson", p.goalsJson)
        putNullable("storeTabsJson", p.storeTabsJson)
        putNullable("accountOrderCsv", p.accountOrderCsv)
        putNullable("ignoredCardsCsv", p.ignoredCardsCsv)
        putNullable("monthStartSalaryMode", p.monthStartSalaryMode)
        putNullable("customCategoriesJson", p.customCategoriesJson)
    }

    private fun decodePrefs(root: JSONObject): BackupPrefs {
        val p = root.optJSONObject("prefs")
        fun str(key: String): String? =
            p?.optNullableString(key) ?: root.optNullableString(key)
        fun bool(key: String): Boolean? = p?.optNullableBoolean(key)
        fun long(key: String): Long? = p?.optNullableLong(key)
        return BackupPrefs(
            themeMode = str("themeMode"),
            autoCaptureEnabled = bool("autoCaptureEnabled"),
            smsTrackingEnabled = bool("smsTrackingEnabled"),
            notifTrackingEnabled = bool("notifTrackingEnabled"),
            allowedNotifApps = str("allowedNotifApps"),
            atmToCashWallet = bool("atmToCashWallet"),
            privacyMode = bool("privacyMode"),
            flipToHide = bool("flipToHide"),
            monthStartDay = p?.optNullableInt("monthStartDay"),
            askSaveMerchantRule = bool("askSaveMerchantRule"),
            dailyReminders = bool("dailyReminders"),
            ccDueReminders = bool("ccDueReminders"),
            roastEnabled = bool("roastEnabled"),
            filterChips = str("filterChips"),
            userName = str("userName"),
            userEmail = str("userEmail"),
            defaultAccountId = long("defaultAccountId"),
            onboardingDone = bool("onboardingDone"),
            paidCommitments = str("paidCommitments"),
            pausedCommitments = str("pausedCommitments"),
            autoInstapayFee = bool("autoInstapayFee"),
            appLanguage = str("appLanguage"),
            lastSmsIngestAt = long("lastSmsIngestAt"),
            lastNotifIngestAt = long("lastNotifIngestAt"),
            notesJson = str("notesJson"),
            goalsJson = str("goalsJson"),
            storeTabsJson = str("storeTabsJson"),
            accountOrderCsv = str("accountOrderCsv"),
            ignoredCardsCsv = str("ignoredCardsCsv"),
            monthStartSalaryMode = bool("monthStartSalaryMode"),
            customCategoriesJson = str("customCategoriesJson")
        )
    }

    private fun <T> parseArray(root: JSONObject, key: String, parse: (JSONObject) -> T): List<T> {
        val arr = root.optJSONArray(key) ?: return emptyList()
        return List(arr.length()) { i ->
            val o = arr.optJSONObject(i)
                ?: throw IllegalArgumentException("That backup is damaged: entry ${i + 1} in \"$key\" is not readable. Nothing was changed.")
            parse(o)
        }
    }

    private fun oldId(o: JSONObject, required: Boolean, what: String): Long {
        val id = when {
            o.has("oldId") && !o.isNull("oldId") -> o.optLong("oldId", 0L)
            o.has("id") && !o.isNull("id") -> o.optLong("id", 0L)
            else -> 0L
        }
        if (required && id <= 0L) {
            throw IllegalArgumentException("That backup is damaged: a $what entry has no valid id. Nothing was changed.")
        }
        return id
    }

    private fun checkUniqueIds(what: String, ids: List<Long>) {
        val positive = ids.filter { it > 0L }
        if (positive.size != positive.toSet().size) {
            throw IllegalArgumentException("That backup is damaged: duplicate ids in $what. Nothing was changed.")
        }
    }

    /** Schema 3 money is integer piasters; schema 1/2 money is decimal pounds. */
    private fun money(o: JSONObject, key: String, schema: Int, what: String): Long =
        if (schema >= 3) o.optLong(key, 0L)
        else finite(o.optDouble(key, 0.0), what).toPiasters()

    private fun JSONObject.optNullableMoney(key: String, schema: Int): Long? =
        if (has(key) && !isNull(key)) {
            if (schema >= 3) optLong(key) else finite(optDouble(key), key).toPiasters()
        } else null

    private fun finite(value: Double, what: String): Double {
        if (!value.isFinite()) {
            throw IllegalArgumentException("That backup is damaged: invalid $what. Nothing was changed.")
        }
        return value
    }

    private inline fun <reified E : Enum<E>> enumOrDefault(name: String, default: E): E =
        runCatching { enumValueOf<E>(name) }.getOrDefault(default)

    private fun JSONObject.putNullable(key: String, value: Any?) {
        put(key, value ?: JSONObject.NULL)
    }

    private fun JSONObject.optNullableLong(key: String): Long? =
        if (has(key) && !isNull(key)) optLong(key) else null

    private fun JSONObject.optNullableInt(key: String): Int? =
        if (has(key) && !isNull(key)) optInt(key) else null


    private fun JSONObject.optNullableString(key: String): String? =
        if (has(key) && !isNull(key)) optString(key) else null

    private fun JSONObject.optNullableBoolean(key: String): Boolean? =
        if (has(key) && !isNull(key)) optBoolean(key) else null
}

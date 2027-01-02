package com.masarifi.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.masarifi.app.data.model.EgyptianPresets
import com.masarifi.app.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "masarifi_prefs")

class AppPrefs(private val context: Context) {
    private val themeKey = stringPreferencesKey("theme_mode")
    private val biometricKey = booleanPreferencesKey("biometric_lock")
    private val autoCaptureKey = booleanPreferencesKey("auto_capture")
    private val smsEnabledKey = booleanPreferencesKey("sms_tracking_enabled")
    private val notifEnabledKey = booleanPreferencesKey("notif_tracking_enabled")
    private val allowedAppsKey = stringPreferencesKey("allowed_notif_apps")
    private val atmToCashKey = booleanPreferencesKey("atm_to_cash_wallet")
    private val privacyModeKey = booleanPreferencesKey("privacy_mode")
    private val flipToHideKey = booleanPreferencesKey("flip_to_hide")
    private val monthStartDayKey = intPreferencesKey("month_start_day")
    private val askMerchantRuleKey = booleanPreferencesKey("ask_save_merchant_rule")
    private val dailyRemindersKey = booleanPreferencesKey("daily_reminders")
    private val ccRemindersKey = booleanPreferencesKey("cc_due_reminders")
    private val roastEnabledKey = booleanPreferencesKey("roast_enabled")
    private val filterChipsKey = stringPreferencesKey("filter_chips")
    private val userNameKey = stringPreferencesKey("user_name")
    private val userEmailKey = stringPreferencesKey("user_email")
    private val defaultAccountIdKey = androidx.datastore.preferences.core.longPreferencesKey("default_account_id")
    private val onboardingDoneKey = booleanPreferencesKey("onboarding_done")
    private val paidCommitmentsKey = stringPreferencesKey("paid_commitments")
    private val pausedCommitmentsKey = stringPreferencesKey("paused_commitments")
    private val autoInstapayFeeKey = booleanPreferencesKey("auto_instapay_fee")
    private val appLanguageKey = stringPreferencesKey("app_language")
    private val lastSmsIngestKey = androidx.datastore.preferences.core.longPreferencesKey("last_sms_ingest_at")
    private val lastNotifIngestKey = androidx.datastore.preferences.core.longPreferencesKey("last_notif_ingest_at")
    private val notesJsonKey = stringPreferencesKey("poundy_notes_json")
    private val goalsJsonKey = stringPreferencesKey("poundy_goals_json")
    private val storeTabsJsonKey = stringPreferencesKey("poundy_store_tabs_json")
    private val accountOrderKey = stringPreferencesKey("account_order_csv")
    private val ignoredCardsKey = stringPreferencesKey("ignored_cards_csv")
    private val monthStartSalaryKey = booleanPreferencesKey("month_start_salary_mode")
    private val customCategoriesKey = stringPreferencesKey("custom_categories_json")
    private val dismissedNeedsAnswerKey = stringPreferencesKey("dismissed_needs_answer_csv")
    private val appPinHashKey = stringPreferencesKey("app_pin_hash")
    private val budgetCarryOverKey = booleanPreferencesKey("budget_carry_over")

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        runCatching { ThemeMode.valueOf(prefs[themeKey] ?: ThemeMode.SYSTEM.name) }
            .getOrDefault(ThemeMode.SYSTEM)
    }
    val biometricEnabled: Flow<Boolean> = context.dataStore.data.map { it[biometricKey] ?: false }
    val autoCaptureEnabled: Flow<Boolean> = context.dataStore.data.map { it[autoCaptureKey] ?: true }
    val smsTrackingEnabled: Flow<Boolean> = context.dataStore.data.map { it[smsEnabledKey] ?: true }
    val notifTrackingEnabled: Flow<Boolean> = context.dataStore.data.map { it[notifEnabledKey] ?: true }
    val allowedNotifApps: Flow<String> = context.dataStore.data.map {
        it[allowedAppsKey] ?: "com.egyptianbanks.instapay,app.telda.android,com.klivvr.app,com.nexta.app,com.fawry.myfawry"
    }
    val atmToCashWallet: Flow<Boolean> = context.dataStore.data.map { it[atmToCashKey] ?: false }
    val privacyMode: Flow<Boolean> = context.dataStore.data.map { it[privacyModeKey] ?: false }
    val flipToHide: Flow<Boolean> = context.dataStore.data.map { it[flipToHideKey] ?: false }
    val monthStartDay: Flow<Int> = context.dataStore.data.map { (it[monthStartDayKey] ?: 1).coerceIn(1, 28) }
    val askSaveMerchantRule: Flow<Boolean> = context.dataStore.data.map { it[askMerchantRuleKey] ?: true }
    val dailyReminders: Flow<Boolean> = context.dataStore.data.map { it[dailyRemindersKey] ?: false }
    val ccDueReminders: Flow<Boolean> = context.dataStore.data.map { it[ccRemindersKey] ?: true }
    val roastEnabled: Flow<Boolean> = context.dataStore.data.map { it[roastEnabledKey] ?: false }
    val filterChips: Flow<String> = context.dataStore.data.map { it[filterChipsKey] ?: EgyptianPresets.defaultFilterChips }
    val userName: Flow<String> = context.dataStore.data.map { it[userNameKey] ?: "" }
    val userEmail: Flow<String> = context.dataStore.data.map { it[userEmailKey] ?: "" }
    val defaultAccountId: Flow<Long> = context.dataStore.data.map { it[defaultAccountIdKey] ?: -1L }
    val onboardingDone: Flow<Boolean> = context.dataStore.data.map { it[onboardingDoneKey] ?: false }
    val paidCommitments: Flow<String> = context.dataStore.data.map { it[paidCommitmentsKey] ?: "" }
    val pausedCommitments: Flow<String> = context.dataStore.data.map { it[pausedCommitmentsKey] ?: "" }
    val autoInstapayFee: Flow<Boolean> = context.dataStore.data.map { it[autoInstapayFeeKey] ?: false }
    val appLanguage: Flow<String> = context.dataStore.data.map { it[appLanguageKey] ?: "en" }
    val lastSmsIngestAt: Flow<Long> = context.dataStore.data.map { it[lastSmsIngestKey] ?: 0L }
    val lastNotifIngestAt: Flow<Long> = context.dataStore.data.map { it[lastNotifIngestKey] ?: 0L }
    val notesJson: Flow<String> = context.dataStore.data.map { it[notesJsonKey] ?: "" }
    val goalsJson: Flow<String> = context.dataStore.data.map { it[goalsJsonKey] ?: "" }
    val storeTabsJson: Flow<String> = context.dataStore.data.map { it[storeTabsJsonKey] ?: "" }
    val accountOrderCsv: Flow<String> = context.dataStore.data.map { it[accountOrderKey] ?: "" }
    val ignoredCardsCsv: Flow<String> = context.dataStore.data.map { it[ignoredCardsKey] ?: "" }
    val monthStartSalaryMode: Flow<Boolean> = context.dataStore.data.map { it[monthStartSalaryKey] ?: false }
    val customCategoriesJson: Flow<String> = context.dataStore.data.map { it[customCategoriesKey] ?: "" }
    val dismissedNeedsAnswerCsv: Flow<String> = context.dataStore.data.map { it[dismissedNeedsAnswerKey] ?: "" }
    val appPinHash: Flow<String> = context.dataStore.data.map { it[appPinHashKey] ?: "" }
    val budgetCarryOver: Flow<Boolean> = context.dataStore.data.map { it[budgetCarryOverKey] ?: false }

    suspend fun setThemeMode(mode: ThemeMode) { context.dataStore.edit { it[themeKey] = mode.name } }
    suspend fun setBiometricEnabled(v: Boolean) { context.dataStore.edit { it[biometricKey] = v } }
    suspend fun setAppPinHash(hash: String) { context.dataStore.edit { it[appPinHashKey] = hash } }
    suspend fun setBudgetCarryOver(v: Boolean) { context.dataStore.edit { it[budgetCarryOverKey] = v } }
    suspend fun setAutoCaptureEnabled(v: Boolean) { context.dataStore.edit { it[autoCaptureKey] = v } }
    suspend fun setSmsTrackingEnabled(v: Boolean) { context.dataStore.edit { it[smsEnabledKey] = v } }
    suspend fun setNotifTrackingEnabled(v: Boolean) { context.dataStore.edit { it[notifEnabledKey] = v } }
    suspend fun setAllowedNotifApps(v: String) { context.dataStore.edit { it[allowedAppsKey] = v } }
    suspend fun setAtmToCashWallet(v: Boolean) { context.dataStore.edit { it[atmToCashKey] = v } }
    suspend fun setPrivacyMode(v: Boolean) { context.dataStore.edit { it[privacyModeKey] = v } }
    suspend fun setFlipToHide(v: Boolean) { context.dataStore.edit { it[flipToHideKey] = v } }
    suspend fun setMonthStartDay(v: Int) { context.dataStore.edit { it[monthStartDayKey] = v.coerceIn(1, 28) } }
    suspend fun setAskSaveMerchantRule(v: Boolean) { context.dataStore.edit { it[askMerchantRuleKey] = v } }
    suspend fun setDailyReminders(v: Boolean) { context.dataStore.edit { it[dailyRemindersKey] = v } }
    suspend fun setCcDueReminders(v: Boolean) { context.dataStore.edit { it[ccRemindersKey] = v } }
    suspend fun setRoastEnabled(v: Boolean) { context.dataStore.edit { it[roastEnabledKey] = v } }
    suspend fun setFilterChips(v: String) { context.dataStore.edit { it[filterChipsKey] = v } }
    suspend fun setUserName(v: String) { context.dataStore.edit { it[userNameKey] = v.trim() } }
    suspend fun setUserEmail(v: String) { context.dataStore.edit { it[userEmailKey] = v.trim() } }
    suspend fun setDefaultAccountId(id: Long) { context.dataStore.edit { it[defaultAccountIdKey] = id } }
    suspend fun setOnboardingDone(v: Boolean) { context.dataStore.edit { it[onboardingDoneKey] = v } }
    suspend fun setPaidCommitments(v: String) { context.dataStore.edit { it[paidCommitmentsKey] = v } }
    suspend fun setPausedCommitments(v: String) { context.dataStore.edit { it[pausedCommitmentsKey] = v } }
    suspend fun setAutoInstapayFee(v: Boolean) { context.dataStore.edit { it[autoInstapayFeeKey] = v } }
    suspend fun setAppLanguage(code: String) { context.dataStore.edit { it[appLanguageKey] = code } }
    suspend fun setLastSmsIngestAt(ts: Long) { context.dataStore.edit { it[lastSmsIngestKey] = ts } }
    suspend fun setLastNotifIngestAt(ts: Long) { context.dataStore.edit { it[lastNotifIngestKey] = ts } }
    suspend fun setNotesJson(json: String) { context.dataStore.edit { it[notesJsonKey] = json } }
    suspend fun setGoalsJson(json: String) { context.dataStore.edit { it[goalsJsonKey] = json } }
    suspend fun setStoreTabsJson(json: String) { context.dataStore.edit { it[storeTabsJsonKey] = json } }
    suspend fun setAccountOrderCsv(csv: String) { context.dataStore.edit { it[accountOrderKey] = csv } }
    suspend fun setIgnoredCardsCsv(csv: String) { context.dataStore.edit { it[ignoredCardsKey] = csv } }
    suspend fun setMonthStartSalaryMode(v: Boolean) { context.dataStore.edit { it[monthStartSalaryKey] = v } }
    suspend fun setCustomCategoriesJson(json: String) { context.dataStore.edit { it[customCategoriesKey] = json } }
    suspend fun setDismissedNeedsAnswerCsv(csv: String) { context.dataStore.edit { it[dismissedNeedsAnswerKey] = csv } }

    /** All user settings a backup carries, read in one DataStore snapshot. */
    suspend fun backupSnapshot(): BackupPrefs {
        val prefs = context.dataStore.data.first()
        return BackupPrefs(
            themeMode = prefs[themeKey] ?: ThemeMode.SYSTEM.name,
            autoCaptureEnabled = prefs[autoCaptureKey] ?: true,
            smsTrackingEnabled = prefs[smsEnabledKey] ?: true,
            notifTrackingEnabled = prefs[notifEnabledKey] ?: true,
            allowedNotifApps = prefs[allowedAppsKey]
                ?: "com.egyptianbanks.instapay,app.telda.android,com.klivvr.app,com.nexta.app,com.fawry.myfawry",
            atmToCashWallet = prefs[atmToCashKey] ?: false,
            privacyMode = prefs[privacyModeKey] ?: false,
            flipToHide = prefs[flipToHideKey] ?: false,
            monthStartDay = (prefs[monthStartDayKey] ?: 1).coerceIn(1, 28),
            askSaveMerchantRule = prefs[askMerchantRuleKey] ?: true,
            dailyReminders = prefs[dailyRemindersKey] ?: false,
            ccDueReminders = prefs[ccRemindersKey] ?: true,
            roastEnabled = prefs[roastEnabledKey] ?: false,
            filterChips = prefs[filterChipsKey] ?: EgyptianPresets.defaultFilterChips,
            userName = prefs[userNameKey] ?: "",
            userEmail = prefs[userEmailKey] ?: "",
            defaultAccountId = prefs[defaultAccountIdKey] ?: -1L,
            onboardingDone = prefs[onboardingDoneKey] ?: false,
            paidCommitments = prefs[paidCommitmentsKey] ?: "",
            pausedCommitments = prefs[pausedCommitmentsKey] ?: "",
            autoInstapayFee = prefs[autoInstapayFeeKey] ?: false,
            appLanguage = prefs[appLanguageKey] ?: "en",
            lastSmsIngestAt = prefs[lastSmsIngestKey] ?: 0L,
            lastNotifIngestAt = prefs[lastNotifIngestKey] ?: 0L,
            notesJson = prefs[notesJsonKey] ?: "",
            goalsJson = prefs[goalsJsonKey] ?: "",
            storeTabsJson = prefs[storeTabsJsonKey] ?: "",
            accountOrderCsv = prefs[accountOrderKey] ?: "",
            ignoredCardsCsv = prefs[ignoredCardsKey] ?: "",
            monthStartSalaryMode = prefs[monthStartSalaryKey] ?: false,
            customCategoriesJson = prefs[customCategoriesKey] ?: ""
        )
    }

    /**
     * Applies backed-up settings in a single DataStore edit. Null fields are left
     * untouched, so an older backup never resets settings it did not carry. The
     * biometric lock setting is not part of a backup and is never changed here.
     */
    suspend fun restoreBackupPrefs(backup: BackupPrefs) {
        context.dataStore.edit { prefs ->
            backup.themeMode?.let { name ->
                runCatching { ThemeMode.valueOf(name) }.getOrNull()?.let { prefs[themeKey] = it.name }
            }
            backup.autoCaptureEnabled?.let { prefs[autoCaptureKey] = it }
            backup.smsTrackingEnabled?.let { prefs[smsEnabledKey] = it }
            backup.notifTrackingEnabled?.let { prefs[notifEnabledKey] = it }
            backup.allowedNotifApps?.let { prefs[allowedAppsKey] = it }
            backup.atmToCashWallet?.let { prefs[atmToCashKey] = it }
            backup.privacyMode?.let { prefs[privacyModeKey] = it }
            backup.flipToHide?.let { prefs[flipToHideKey] = it }
            backup.monthStartDay?.let { prefs[monthStartDayKey] = it.coerceIn(1, 28) }
            backup.askSaveMerchantRule?.let { prefs[askMerchantRuleKey] = it }
            backup.dailyReminders?.let { prefs[dailyRemindersKey] = it }
            backup.ccDueReminders?.let { prefs[ccRemindersKey] = it }
            backup.roastEnabled?.let { prefs[roastEnabledKey] = it }
            backup.filterChips?.let { prefs[filterChipsKey] = it }
            backup.userName?.let { prefs[userNameKey] = it }
            backup.userEmail?.let { prefs[userEmailKey] = it }
            backup.defaultAccountId?.let { prefs[defaultAccountIdKey] = it }
            backup.onboardingDone?.let { prefs[onboardingDoneKey] = it }
            backup.paidCommitments?.let { prefs[paidCommitmentsKey] = it }
            backup.pausedCommitments?.let { prefs[pausedCommitmentsKey] = it }
            backup.autoInstapayFee?.let { prefs[autoInstapayFeeKey] = it }
            backup.appLanguage?.let { prefs[appLanguageKey] = it }
            backup.lastSmsIngestAt?.let { prefs[lastSmsIngestKey] = it }
            backup.lastNotifIngestAt?.let { prefs[lastNotifIngestKey] = it }
            backup.notesJson?.let { prefs[notesJsonKey] = it }
            backup.goalsJson?.let { prefs[goalsJsonKey] = it }
            backup.storeTabsJson?.let { prefs[storeTabsJsonKey] = it }
            backup.accountOrderCsv?.let { prefs[accountOrderKey] = it }
            backup.ignoredCardsCsv?.let { prefs[ignoredCardsKey] = it }
            backup.monthStartSalaryMode?.let { prefs[monthStartSalaryKey] = it }
            backup.customCategoriesJson?.let { prefs[customCategoriesKey] = it }
        }
    }
}

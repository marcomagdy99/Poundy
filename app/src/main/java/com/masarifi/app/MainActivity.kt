package com.masarifi.app

import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Wallet
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.masarifi.app.ui.AppLanguage
import com.masarifi.app.ui.LocalAppLanguage
import com.masarifi.app.ui.tr
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.masarifi.app.ui.MainViewModel
import com.masarifi.app.ui.MasarifiTheme
import com.masarifi.app.ui.screens.AccountDetailScreen
import com.masarifi.app.ui.screens.AccountsScreen
import com.masarifi.app.ui.screens.AutoTrackingScreen
import com.masarifi.app.ui.screens.BudgetsAndDebtsScreen
import com.masarifi.app.ui.screens.CommitmentsScreen
import com.masarifi.app.ui.screens.DashboardScreen
import com.masarifi.app.ui.screens.HouseholdScreen
import com.masarifi.app.ui.screens.IgnoredCardsScreen
import com.masarifi.app.ui.screens.MerchantRulesScreen
import com.masarifi.app.ui.screens.MissedMessagesScreen
import com.masarifi.app.ui.screens.GoalsAndTabsScreen
import com.masarifi.app.ui.screens.NotesScreen
import com.masarifi.app.ui.screens.OnboardingScreen
import com.masarifi.app.ui.screens.RulesAndTestScreen
import com.masarifi.app.ui.screens.SettingsScreen
import com.masarifi.app.ui.screens.StatsScreen
import com.masarifi.app.ui.screens.CategoriesScreen
import com.masarifi.app.ui.screens.WrappedScreen

class MainActivity : FragmentActivity() {
    private val vm: MainViewModel by viewModels()
    private var authInProgress = false
    private var lastBackgroundAt = 0L
    private val lockGraceMs = 60_000L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val themeMode by vm.themeMode.collectAsStateWithLifecycle()
            val appLangCode by vm.appLanguage.collectAsStateWithLifecycle()
            val appLanguage = AppLanguage.fromCode(appLangCode)
            val biometricEnabled by vm.biometricEnabled.collectAsStateWithLifecycle()
            val appPinHash by vm.appPinHash.collectAsStateWithLifecycle()
            val lockActive = biometricEnabled || appPinHash.isNotEmpty()
            val flipToHide by vm.flipToHide.collectAsStateWithLifecycle()
            val privacyMode by vm.privacyMode.collectAsStateWithLifecycle()
            val onboardingDone by vm.onboardingDone.collectAsStateWithLifecycle()
            var startWithQuickAdd by remember {
                mutableStateOf(intent?.action == com.masarifi.app.widget.MasarifiWidget.ACTION_QUICK_ADD)
            }

            var unlocked by remember { mutableStateOf(false) }
            var lockUnavailable by remember { mutableStateOf(false) }

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner, lockActive) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_STOP -> {
                            if (lockActive) lastBackgroundAt = System.currentTimeMillis()
                        }
                        Lifecycle.Event.ON_START -> {
                            if (lockActive && lastBackgroundAt > 0L &&
                                System.currentTimeMillis() - lastBackgroundAt >= lockGraceMs
                            ) {
                                unlocked = false
                                lockUnavailable = false
                            }
                            lastBackgroundAt = 0L
                        }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            // Removed LaunchedEffect that set unlocked = true on the initial default value (false)
            // before DataStore finished loading biometricEnabled = true. The condition below already
            // gates access whenever biometricEnabled is true.

            // Block screenshots & hide app preview in Recent Apps only when Privacy Mode is on.
            LaunchedEffect(privacyMode) {
                if (privacyMode) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            // Optional flip-phone-face-down toggle for Privacy Mode.
            val context = LocalContext.current
            DisposableEffect(flipToHide) {
                if (!flipToHide) return@DisposableEffect onDispose {}
                val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
                val accel = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
                var wasFaceDown = false
                val listener = object : SensorEventListener {
                    override fun onSensorChanged(event: SensorEvent) {
                        val isFaceDown = event.values[2] < -7.5f
                        if (isFaceDown && !wasFaceDown) vm.setPrivacyMode(!privacyMode)
                        wasFaceDown = isFaceDown
                    }
                    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
                }
                if (accel != null) sensorManager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_NORMAL)
                onDispose { sensorManager?.unregisterListener(listener) }
            }

            CompositionLocalProvider(
                LocalAppLanguage provides appLanguage,
                LocalLayoutDirection provides if (appLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                MasarifiTheme(themeMode) {
                    if (!onboardingDone) {
                        OnboardingScreen(onFinish = { vm.setOnboardingDone(true) })
                    } else if (lockActive && !unlocked) {
                        LockScreen(
                            unavailable = lockUnavailable,
                            hasPin = appPinHash.isNotEmpty(),
                            biometricEnabled = biometricEnabled,
                            onVerifyPin = { entered ->
                                if (com.masarifi.app.domain.hashPin(entered) == appPinHash) {
                                    unlocked = true
                                    true
                                } else false
                            },
                            onUnlock = {
                                authenticate(
                                    onUnlocked = { unlocked = true },
                                    onUnavailable = { lockUnavailable = true }
                                )
                            },
                            onOpenSecuritySettings = { openSecuritySettings() }
                        )
                    } else {
                        MasarifiShell(
                            vm = vm,
                            startWithQuickAdd = startWithQuickAdd,
                            onQuickAddConsumed = { startWithQuickAdd = false }
                        )
                    }
                }
            }
        }
    }

    private fun authenticate(onUnlocked: () -> Unit, onUnavailable: () -> Unit) {
        if (authInProgress) return
        val manager = BiometricManager.from(this)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        if (manager.canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) {
            // Fail closed: with no enrolled biometric and no device credential there is nothing to
            // authenticate against, so the app stays locked and points at system settings instead of
            // opening while the user believes it is locked.
            onUnavailable()
            return
        }
        authInProgress = true
        val prompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    authInProgress = false
                    onUnlocked()
                }
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    authInProgress = false
                }
            }
        )
        prompt.authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle("Unlock Poundy")
                .setSubtitle("Use your fingerprint or device lock")
                .setAllowedAuthenticators(authenticators)
                .build()
        )
    }

    private fun openSecuritySettings() {
        runCatching { startActivity(Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS)) }
            .onFailure {
                runCatching { startActivity(Intent(android.provider.Settings.ACTION_SETTINGS)) }
            }
    }
}

@Composable
private fun LockScreen(
    unavailable: Boolean,
    hasPin: Boolean = false,
    biometricEnabled: Boolean = true,
    onVerifyPin: (String) -> Boolean = { false },
    onUnlock: () -> Unit,
    onOpenSecuritySettings: () -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var pinEntry by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }
    LaunchedEffect(lifecycleOwner, biometricEnabled) {
        if (biometricEnabled) {
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                onUnlock()
            }
        }
    }
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Outlined.Fingerprint, contentDescription = null, modifier = Modifier.size(64.dp))
            Spacer(Modifier.height(12.dp))
            Text(tr("App is Locked", "التطبيق مقفول", "App ist gesperrt", "Application verrouillée"), fontWeight = FontWeight.Bold)
            if (hasPin) {
                Spacer(Modifier.height(16.dp))
                androidx.compose.material3.OutlinedTextField(
                    value = pinEntry,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { pinEntry = it; pinError = false } },
                    label = { Text(tr("Enter PIN", "أدخل الرقم السري", "PIN eingeben", "Entrez le PIN")) },
                    isError = pinError,
                    singleLine = true,
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword)
                )
                if (pinError) {
                    Spacer(Modifier.height(4.dp))
                    Text(tr("Wrong PIN", "الرقم السري غير صحيح", "Falsche PIN", "PIN incorrect"), color = androidx.compose.material3.MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    enabled = pinEntry.length >= 4,
                    onClick = {
                        if (!onVerifyPin(pinEntry)) {
                            pinError = true
                            pinEntry = ""
                        }
                    }
                ) { Text(tr("Unlock with PIN", "فتح بالرقم السري", "Mit PIN entsperren", "Déverrouiller par PIN")) }
            }
            if (unavailable && !hasPin) {
                Spacer(Modifier.height(12.dp))
                Text(
                    tr(
                        "This device has no fingerprint or screen lock set up, so Poundy cannot check that it is you and stays locked. Set a screen lock in Android settings, then come back.",
                        "هذا الجهاز لا يحتوي على بصمة أو قفل شاشة، لذلك لا يستطيع Poundy التحقق من هويتك ويظل مقفولاً. قم بتعيين قفل شاشة من إعدادات أندرويد ثم عد.",
                        "Auf diesem Gerät sind weder Fingerabdruck noch Displaysperre eingerichtet, daher kann Poundy dich nicht überprüfen und bleibt gesperrt. Richte in den Android-Einstellungen eine Displaysperre ein und komm zurück.",
                        "Cet appareil n'a ni empreinte ni verrouillage d'écran : Poundy ne peut pas vérifier votre identité et reste verrouillé. Définissez un verrouillage d'écran dans les réglages Android, puis revenez."
                    ),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                Button(onClick = onOpenSecuritySettings) {
                    Text(tr("Open security settings", "فتح إعدادات الأمان", "Sicherheitseinstellungen öffnen", "Ouvrir les réglages de sécurité"))
                }
            } else if (biometricEnabled) {
                Spacer(Modifier.height(12.dp))
                androidx.compose.material3.TextButton(onClick = onUnlock) { Text(tr("Unlock with Fingerprint", "فتح بالبصمة", "Mit Fingerabdruck", "Empreinte")) }
            }
        }
    }
}

private enum class AppRoute {
    WALLET, BILLS, STATS, NOTES, ACCOUNTS, ACCOUNT_DETAIL, SETTINGS, RULES, AUTO_TRACKING, IGNORED, MERCHANT_RULES, BUDGETS_DEBTS, HOUSEHOLD, MISSED_MESSAGES, GOALS_TABS, WRAPPED, CATEGORIES
}

@Composable
private fun MasarifiShell(
    vm: MainViewModel,
    startWithQuickAdd: Boolean = false,
    onQuickAddConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val accounts by vm.accounts.collectAsStateWithLifecycle()
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val commitments by vm.commitments.collectAsStateWithLifecycle()
    val rules by vm.parserRules.collectAsStateWithLifecycle()
    val merchantRules by vm.merchantRules.collectAsStateWithLifecycle()
    val ignored by vm.ignoredEntries.collectAsStateWithLifecycle()
    val ignoredCardsCsv by vm.ignoredCardsCsv.collectAsStateWithLifecycle()
    val dismissedNeedsAnswerCsv by vm.dismissedNeedsAnswerCsv.collectAsStateWithLifecycle()
    val customCategories by vm.customCategories.collectAsStateWithLifecycle()
    val ignoredMessages by vm.ignoredMessages.collectAsStateWithLifecycle()
    val lastSmsIngestAt by vm.lastSmsIngestAt.collectAsStateWithLifecycle()
    val lastNotifIngestAt by vm.lastNotifIngestAt.collectAsStateWithLifecycle()
    val notesJson by vm.notesJson.collectAsStateWithLifecycle()
    val goalsJson by vm.goalsJson.collectAsStateWithLifecycle()
    val storeTabsJson by vm.storeTabsJson.collectAsStateWithLifecycle()
    val budgets by vm.budgets.collectAsStateWithLifecycle()
    val debts by vm.debts.collectAsStateWithLifecycle()
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val appLanguage by vm.appLanguage.collectAsStateWithLifecycle()
    val biometricEnabled by vm.biometricEnabled.collectAsStateWithLifecycle()
    val appPinHash by vm.appPinHash.collectAsStateWithLifecycle()
    val budgetCarryOver by vm.budgetCarryOver.collectAsStateWithLifecycle()
    val autoCapture by vm.autoCaptureEnabled.collectAsStateWithLifecycle()
    val smsEnabled by vm.smsTrackingEnabled.collectAsStateWithLifecycle()
    val notifEnabled by vm.notifTrackingEnabled.collectAsStateWithLifecycle()
    val allowedApps by vm.allowedNotifApps.collectAsStateWithLifecycle()
    val atmToCash by vm.atmToCashWallet.collectAsStateWithLifecycle()
    val privacyMode by vm.privacyMode.collectAsStateWithLifecycle()
    val flipToHide by vm.flipToHide.collectAsStateWithLifecycle()
    val monthStartDay by vm.monthStartDay.collectAsStateWithLifecycle()
    val monthStartSalaryMode by vm.monthStartSalaryMode.collectAsStateWithLifecycle()
    val askMerchant by vm.askSaveMerchantRule.collectAsStateWithLifecycle()
    val dailyReminders by vm.dailyReminders.collectAsStateWithLifecycle()
    val ccReminders by vm.ccDueReminders.collectAsStateWithLifecycle()
    val roastEnabled by vm.roastEnabled.collectAsStateWithLifecycle()
    val filterChips by vm.filterChips.collectAsStateWithLifecycle()
    val userName by vm.userName.collectAsStateWithLifecycle()
    val userEmail by vm.userEmail.collectAsStateWithLifecycle()
    val defaultAccountId by vm.defaultAccountId.collectAsStateWithLifecycle()
    val paidCommitments by vm.paidCommitments.collectAsStateWithLifecycle()
    val pausedCommitments by vm.pausedCommitments.collectAsStateWithLifecycle()
    val autoInstapayFee by vm.autoInstapayFee.collectAsStateWithLifecycle()
    val testResult by vm.testResult.collectAsStateWithLifecycle()
    val rulePreview by vm.rulePreview.collectAsStateWithLifecycle()
    val statusMessage by vm.statusMessage.collectAsStateWithLifecycle()

    var route by remember { mutableStateOf(AppRoute.WALLET) }
    var detailAccountId by remember { mutableStateOf<Long?>(null) }
    val showBottomBar = route == AppRoute.WALLET || route == AppRoute.BILLS || route == AppRoute.STATS || route == AppRoute.NOTES

    BackHandler(enabled = route != AppRoute.WALLET) {
        route = when (route) {
            AppRoute.RULES,
            AppRoute.AUTO_TRACKING,
            AppRoute.IGNORED,
            AppRoute.MERCHANT_RULES,
            AppRoute.BUDGETS_DEBTS,
            AppRoute.HOUSEHOLD,
            AppRoute.MISSED_MESSAGES,
            AppRoute.GOALS_TABS,
            AppRoute.WRAPPED,
            AppRoute.CATEGORIES -> AppRoute.SETTINGS
            else -> AppRoute.WALLET
        }
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    NavigationBarItem(selected = route == AppRoute.WALLET, onClick = { route = AppRoute.WALLET }, icon = { Icon(Icons.Outlined.Wallet, contentDescription = null) }, label = { Text(tr("Wallet", "المحفظة", "Wallet", "Portefeuille")) })
                    NavigationBarItem(selected = route == AppRoute.BILLS, onClick = { route = AppRoute.BILLS }, icon = { Icon(Icons.AutoMirrored.Outlined.ReceiptLong, contentDescription = null) }, label = { Text(tr("Bills", "الفواتير", "Rechnungen", "Factures")) })
                    NavigationBarItem(selected = route == AppRoute.STATS, onClick = { route = AppRoute.STATS }, icon = { Icon(Icons.Outlined.BarChart, contentDescription = null) }, label = { Text(tr("Stats", "الإحصائيات", "Statistik", "Stats")) })
                    NavigationBarItem(selected = route == AppRoute.NOTES, onClick = { route = AppRoute.NOTES }, icon = { Icon(Icons.Outlined.EditNote, contentDescription = null) }, label = { Text(tr("Notes", "ملاحظات", "Notizen", "Notes")) })
                }
            }
        }
    ) { padding ->
        Surface(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (route) {
                AppRoute.WALLET -> DashboardScreen(
                    accounts = accounts,
                    transactions = transactions,
                    commitments = commitments,
                    paidKeysCsv = paidCommitments,
                    pausedIdsCsv = pausedCommitments,
                    missedMessagesCount = ignoredMessages.size,
                    missedRawTexts = ignoredMessages.map { it.rawText },
                    ignoredCardsCsv = ignoredCardsCsv,
                    dismissedNeedsAnswerCsv = dismissedNeedsAnswerCsv,
                    onDismissNeedsAnswer = vm::dismissNeedsAnswer,
                    lastSmsIngestAt = lastSmsIngestAt,
                    lastNotifIngestAt = lastNotifIngestAt,
                    userName = userName,
                    defaultAccountId = defaultAccountId,
                    openQuickAddInitially = startWithQuickAdd,
                    onQuickAddConsumed = onQuickAddConsumed,
                    hideAmounts = privacyMode,
                    monthStartDay = monthStartDay,
                    monthStartSalaryMode = monthStartSalaryMode,
                    customCategories = customCategories,
                    askSaveMerchantRule = askMerchant,
                    onTogglePrivacy = { vm.setPrivacyMode(!privacyMode) },
                    atmToCashWallet = atmToCash,
                    onAtmToCashChange = vm::setAtmToCashWallet,
                    autoInstapayFee = autoInstapayFee,
                    onAutoInstapayFeeChange = vm::setAutoInstapayFee,
                    onOpenAccounts = { route = AppRoute.ACCOUNTS },
                    onOpenAccountDetail = { detailAccountId = it; route = AppRoute.ACCOUNT_DETAIL },
                    onOpenBills = { route = AppRoute.BILLS },
                    onOpenSettings = { route = AppRoute.SETTINGS },
                    onOpenMissedMessages = { route = AppRoute.MISSED_MESSAGES },
                    onAddTransaction = { accId, type, amount, cat, merchant, note, toId, photoUri, tripTag, timestamp ->
                        vm.addTransaction(accId, type, amount, cat, merchant, note, toId, photoUri, tripTag, timestamp)
                    },
                    onSaveAccount = vm::saveAccount,
                    onUpdateCategory = vm::updateCategory,
                    onUpdateTransactionDetails = vm::updateTransactionDetails,
                    onUpdateTransactionFull = vm::updateTransactionFull,
                    onSaveMerchantRule = vm::saveMerchantRule,
                    onMarkAsTransfer = vm::markAsTransfer,
                    onDeleteTransaction = vm::deleteTransaction
                )
                AppRoute.BILLS -> CommitmentsScreen(
                    commitments = commitments,
                    transactions = transactions,
                    paidKeysCsv = paidCommitments,
                    pausedIdsCsv = pausedCommitments,
                    onTogglePaid = vm::toggleCommitmentPaid,
                    onTogglePaused = vm::toggleCommitmentPaused,
                    onSave = vm::saveCommitment,
                    onDelete = vm::deleteCommitment
                )
                AppRoute.STATS -> StatsScreen(
                    transactions = transactions,
                    monthStartDay = monthStartDay,
                    hideAmounts = privacyMode,
                    monthStartSalaryMode = monthStartSalaryMode,
                    currentBalance = accounts.filter { !it.excludeFromTotal && it.type != com.masarifi.app.data.model.AccountType.CREDIT_CARD }.sumOf { it.balance }
                )
                AppRoute.NOTES -> NotesScreen(notesJson = notesJson, onSaveNotesJson = vm::setNotesJson)
                AppRoute.ACCOUNTS -> AccountsScreen(
                    accounts = accounts,
                    transactions = transactions,
                    defaultAccountId = defaultAccountId,
                    atmToCashWallet = atmToCash,
                    onAtmToCashChange = vm::setAtmToCashWallet,
                    autoInstapayFee = autoInstapayFee,
                    onAutoInstapayFeeChange = vm::setAutoInstapayFee,
                    onSetDefault = vm::setDefaultAccountId,
                    onBack = { route = AppRoute.WALLET },
                    onSaveAccount = vm::saveAccount,
                    onDeleteAccount = vm::deleteAccount,
                    onMoveTransactionsAndDelete = vm::moveTransactionsAndDeleteAccount,
                    onReconcileAccount = vm::reconcileAccount,
                    onMoveAccount = vm::moveAccount,
                    onOpenAccountDetail = { detailAccountId = it; route = AppRoute.ACCOUNT_DETAIL }
                )
                AppRoute.ACCOUNT_DETAIL -> {
                    val detailAccount = accounts.firstOrNull { it.id == detailAccountId }
                    if (detailAccount == null) {
                        route = AppRoute.WALLET
                    } else {
                        AccountDetailScreen(
                            account = detailAccount,
                            accounts = accounts,
                            transactions = transactions,
                            hideAmounts = privacyMode,
                            customCategories = customCategories,
                            atmToCashWallet = atmToCash,
                            onAtmToCashChange = vm::setAtmToCashWallet,
                            autoInstapayFee = autoInstapayFee,
                            onAutoInstapayFeeChange = vm::setAutoInstapayFee,
                            onBack = { route = AppRoute.WALLET },
                            onSaveAccount = vm::saveAccount,
                            onAddTransaction = { accId, type, amount, cat, merchant, note, toId, photoUri, tripTag, timestamp ->
                                vm.addTransaction(accId, type, amount, cat, merchant, note, toId, photoUri, tripTag, timestamp)
                            },
                            onUpdateTransactionFull = vm::updateTransactionFull,
                            onMarkAsTransfer = vm::markAsTransfer,
                            onDeleteTransaction = vm::deleteTransaction
                        )
                    }
                }
                AppRoute.SETTINGS -> SettingsScreen(
                    userName = userName,
                    userEmail = userEmail,
                    themeMode = themeMode,
                    appLanguage = appLanguage,
                    biometricEnabled = biometricEnabled,
                    hasPin = appPinHash.isNotEmpty(),
                    onSetPin = vm::setAppPin,
                    autoCaptureEnabled = autoCapture,
                    atmToCashWallet = atmToCash,
                    privacyMode = privacyMode,
                    flipToHide = flipToHide,
                    askSaveMerchantRule = askMerchant,
                    dailyReminders = dailyReminders,
                    ccDueReminders = ccReminders,
                    roastEnabled = roastEnabled,
                    monthStartDay = monthStartDay,
                    monthStartSalaryMode = monthStartSalaryMode,
                    onUserNameChange = vm::setUserName,
                    onUserEmailChange = vm::setUserEmail,
                    onThemeChange = vm::setThemeMode,
                    onLanguageChange = vm::setAppLanguage,
                    onBiometricChange = vm::setBiometricEnabled,
                    onAutoCaptureChange = vm::setAutoCaptureEnabled,
                    onAtmToCashChange = vm::setAtmToCashWallet,
                    onPrivacyChange = vm::setPrivacyMode,
                    onFlipToHideChange = vm::setFlipToHide,
                    onAskMerchantChange = vm::setAskSaveMerchantRule,
                    onDailyRemindersChange = vm::setDailyReminders,
                    onCcRemindersChange = vm::setCcDueReminders,
                    onRoastChange = vm::setRoastEnabled,
                    onMonthStartDayChange = vm::setMonthStartDay,
                    onMonthStartSalaryModeChange = vm::setMonthStartSalaryMode,
                    onOpenRules = { route = AppRoute.RULES },
                    onOpenAutoTracking = { vm.clearStatus(); route = AppRoute.AUTO_TRACKING },
                    onOpenIgnored = { route = AppRoute.IGNORED },
                    onOpenMerchantRules = { route = AppRoute.MERCHANT_RULES },
                    onOpenBudgetsDebts = { route = AppRoute.BUDGETS_DEBTS },
                    onOpenHousehold = { vm.clearStatus(); route = AppRoute.HOUSEHOLD },
                    onOpenGoalsTabs = { route = AppRoute.GOALS_TABS },
                    onOpenWrapped = { route = AppRoute.WRAPPED },
                    onOpenCategories = { route = AppRoute.CATEGORIES },
                    exportCycleStartMillis = com.masarifi.app.domain.cycleStartMillis(transactions, monthStartSalaryMode, monthStartDay),
                    onExportCsv = { vm.exportCsv(context, it) },
                    onExportHtml = { vm.exportHtml(context, it) },
                    onExportPdf = { vm.exportPdf(context, it) },
                    onExportBackup = { vm.exportJsonBackup(context) },
                    onEmailBackup = { pass -> vm.emailBackup(context, userEmail, pass) },
                    statusMessage = statusMessage,
                    onRefreshFxRates = vm::refreshFxRates,
                    onSaveBackupFile = { uri, pass -> vm.saveBackupToUri(context, uri, pass) },
                    onRestoreBackupFile = { uri, pass -> vm.restoreBackupFromUri(context, uri, pass) },
                    onResetAll = vm::resetAllData,
                    onBack = { route = AppRoute.WALLET }
                )
                AppRoute.RULES -> RulesAndTestScreen(
                    rules = rules,
                    testResult = testResult,
                    rulePreview = rulePreview,
                    onPreviewRule = vm::previewRule,
                    onClearPreview = vm::clearRulePreview,
                    onRunTest = vm::runParserTest,
                    onSaveRule = vm::saveRule,
                    onDeleteRule = vm::deleteRule,
                    onBack = { route = AppRoute.SETTINGS }
                )
                AppRoute.AUTO_TRACKING -> AutoTrackingScreen(
                    smsEnabled = smsEnabled,
                    notifEnabled = notifEnabled,
                    allowedApps = allowedApps,
                    filterChips = filterChips,
                    statusMessage = statusMessage,
                    onSmsToggle = vm::setSmsTrackingEnabled,
                    onNotifToggle = vm::setNotifTrackingEnabled,
                    onAllowedAppsChange = vm::setAllowedNotifApps,
                    onChipsChange = vm::setFilterChips,
                    onImportPastSms = vm::importPastSms,
                    onBack = { route = AppRoute.SETTINGS }
                )
                AppRoute.CATEGORIES -> CategoriesScreen(
                    transactions = transactions,
                    customCategories = customCategories,
                    onAddCategory = vm::addCustomCategory,
                    onAddGroup = vm::addCustomGroup,
                    onDeleteCategory = vm::deleteCustomCategory,
                    onBack = { route = AppRoute.SETTINGS }
                )
                AppRoute.WRAPPED -> WrappedScreen(transactions = transactions, hideAmounts = privacyMode, onBack = { route = AppRoute.SETTINGS })
                AppRoute.IGNORED -> IgnoredCardsScreen(entries = ignored, onAdd = vm::saveIgnoredEntry, onDelete = vm::deleteIgnoredEntry, onBack = { route = AppRoute.SETTINGS }, ignoredCardsCsv = ignoredCardsCsv, onAddCard = vm::addIgnoredCardLast4, onRemoveCard = vm::removeIgnoredCardLast4)
                AppRoute.MERCHANT_RULES -> MerchantRulesScreen(rules = merchantRules, onAdd = vm::saveMerchantRule, onDelete = vm::deleteMerchantRule, onBack = { route = AppRoute.SETTINGS })
                AppRoute.BUDGETS_DEBTS -> BudgetsAndDebtsScreen(
                    budgets = budgets, debts = debts, transactions = transactions,
                    monthStartDay = monthStartDay, hideAmounts = privacyMode, monthStartSalaryMode = monthStartSalaryMode,
                    carryOverEnabled = budgetCarryOver,
                    onCarryOverChange = vm::setBudgetCarryOver,
                    onSaveBudget = vm::saveBudget, onDeleteBudget = vm::deleteBudget,
                    onSaveDebt = vm::saveDebt, onDeleteDebt = vm::deleteDebt,
                    onBack = { route = AppRoute.SETTINGS }
                )
                AppRoute.HOUSEHOLD -> HouseholdScreen(
                    userName = userName,
                    transactions = transactions,
                    onImportFile = { uri -> vm.importHouseholdFile(context, uri) },
                    onShareFile = { vm.shareHouseholdFile(context) },
                    statusMessage = statusMessage,
                    onBack = { route = AppRoute.SETTINGS }
                )
                AppRoute.MISSED_MESSAGES -> MissedMessagesScreen(
                    messages = ignoredMessages,
                    accounts = accounts,
                    onConvert = vm::convertIgnoredMessage,
                    onDismiss = vm::dismissIgnoredMessage,
                    onCreateRule = { route = AppRoute.RULES },
                    onBack = { route = AppRoute.WALLET }
                )
                AppRoute.GOALS_TABS -> GoalsAndTabsScreen(
                    goalsJson = goalsJson,
                    storeTabsJson = storeTabsJson,
                    onSaveGoalsJson = vm::setGoalsJson,
                    onSaveStoreTabsJson = vm::setStoreTabsJson,
                    onBack = { route = AppRoute.SETTINGS }
                )
            }
        }
    }
}

package com.masarifi.app

import android.content.Context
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
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.masarifi.app.ui.MainViewModel
import com.masarifi.app.ui.MasarifiTheme
import com.masarifi.app.ui.screens.AccountsScreen
import com.masarifi.app.ui.screens.AutoTrackingScreen
import com.masarifi.app.ui.screens.BudgetsAndDebtsScreen
import com.masarifi.app.ui.screens.CommitmentsScreen
import com.masarifi.app.ui.screens.DashboardScreen
import com.masarifi.app.ui.screens.HouseholdScreen
import com.masarifi.app.ui.screens.IgnoredCardsScreen
import com.masarifi.app.ui.screens.MerchantRulesScreen
import com.masarifi.app.ui.screens.OnboardingScreen
import com.masarifi.app.ui.screens.RulesAndTestScreen
import com.masarifi.app.ui.screens.SettingsScreen
import com.masarifi.app.ui.screens.StatsScreen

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
            val flipToHide by vm.flipToHide.collectAsStateWithLifecycle()
            val privacyMode by vm.privacyMode.collectAsStateWithLifecycle()
            val onboardingDone by vm.onboardingDone.collectAsStateWithLifecycle()
            var startWithQuickAdd by remember {
                mutableStateOf(intent?.action == com.masarifi.app.widget.MasarifiWidget.ACTION_QUICK_ADD)
            }

            var unlocked by remember { mutableStateOf(false) }

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner, biometricEnabled) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_STOP -> {
                            if (biometricEnabled) lastBackgroundAt = System.currentTimeMillis()
                        }
                        Lifecycle.Event.ON_START -> {
                            if (biometricEnabled && lastBackgroundAt > 0L &&
                                System.currentTimeMillis() - lastBackgroundAt >= lockGraceMs
                            ) {
                                unlocked = false
                            }
                            lastBackgroundAt = 0L
                        }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            LaunchedEffect(biometricEnabled) {
                if (!biometricEnabled) unlocked = true
            }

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
                    } else if (biometricEnabled && !unlocked) {
                        LockScreen { authenticate { unlocked = true } }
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

    private fun authenticate(onSuccess: () -> Unit) {
        if (authInProgress) return
        val manager = BiometricManager.from(this)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        if (manager.canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) {
            onSuccess(); return
        }
        authInProgress = true
        val prompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    authInProgress = false
                    onSuccess()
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
}

@Composable
private fun LockScreen(onUnlock: () -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            onUnlock()
        }
    }
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Outlined.Fingerprint, contentDescription = null, modifier = Modifier.size(64.dp))
            Spacer(Modifier.height(12.dp))
            Text(tr("App is Locked", "التطبيق مقفول", "App ist gesperrt", "Application verrouillée"), fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(16.dp))
            Button(onClick = onUnlock) { Text(tr("Unlock", "فتح القفل", "Entsperren", "Déverrouiller")) }
        }
    }
}

private enum class AppRoute {
    WALLET, BILLS, STATS, ACCOUNTS, SETTINGS, RULES, AUTO_TRACKING, IGNORED, MERCHANT_RULES, BUDGETS_DEBTS, HOUSEHOLD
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
    val budgets by vm.budgets.collectAsStateWithLifecycle()
    val debts by vm.debts.collectAsStateWithLifecycle()
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val appLanguage by vm.appLanguage.collectAsStateWithLifecycle()
    val biometricEnabled by vm.biometricEnabled.collectAsStateWithLifecycle()
    val autoCapture by vm.autoCaptureEnabled.collectAsStateWithLifecycle()
    val smsEnabled by vm.smsTrackingEnabled.collectAsStateWithLifecycle()
    val notifEnabled by vm.notifTrackingEnabled.collectAsStateWithLifecycle()
    val allowedApps by vm.allowedNotifApps.collectAsStateWithLifecycle()
    val atmToCash by vm.atmToCashWallet.collectAsStateWithLifecycle()
    val privacyMode by vm.privacyMode.collectAsStateWithLifecycle()
    val flipToHide by vm.flipToHide.collectAsStateWithLifecycle()
    val monthStartDay by vm.monthStartDay.collectAsStateWithLifecycle()
    val askMerchant by vm.askSaveMerchantRule.collectAsStateWithLifecycle()
    val dailyReminders by vm.dailyReminders.collectAsStateWithLifecycle()
    val ccReminders by vm.ccDueReminders.collectAsStateWithLifecycle()
    val roastEnabled by vm.roastEnabled.collectAsStateWithLifecycle()
    val filterChips by vm.filterChips.collectAsStateWithLifecycle()
    val userName by vm.userName.collectAsStateWithLifecycle()
    val defaultAccountId by vm.defaultAccountId.collectAsStateWithLifecycle()
    val paidCommitments by vm.paidCommitments.collectAsStateWithLifecycle()
    val pausedCommitments by vm.pausedCommitments.collectAsStateWithLifecycle()
    val autoInstapayFee by vm.autoInstapayFee.collectAsStateWithLifecycle()
    val testResult by vm.testResult.collectAsStateWithLifecycle()
    val statusMessage by vm.statusMessage.collectAsStateWithLifecycle()

    var route by remember { mutableStateOf(AppRoute.WALLET) }
    val showBottomBar = route == AppRoute.WALLET || route == AppRoute.BILLS || route == AppRoute.STATS

    BackHandler(enabled = route != AppRoute.WALLET) {
        route = when (route) {
            AppRoute.RULES,
            AppRoute.AUTO_TRACKING,
            AppRoute.IGNORED,
            AppRoute.MERCHANT_RULES,
            AppRoute.BUDGETS_DEBTS,
            AppRoute.HOUSEHOLD -> AppRoute.SETTINGS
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
                    userName = userName,
                    defaultAccountId = defaultAccountId,
                    openQuickAddInitially = startWithQuickAdd,
                    onQuickAddConsumed = onQuickAddConsumed,
                    hideAmounts = privacyMode,
                    askSaveMerchantRule = askMerchant,
                    onTogglePrivacy = { vm.setPrivacyMode(!privacyMode) },
                    atmToCashWallet = atmToCash,
                    onAtmToCashChange = vm::setAtmToCashWallet,
                    autoInstapayFee = autoInstapayFee,
                    onAutoInstapayFeeChange = vm::setAutoInstapayFee,
                    onOpenAccounts = { route = AppRoute.ACCOUNTS },
                    onOpenBills = { route = AppRoute.BILLS },
                    onOpenSettings = { route = AppRoute.SETTINGS },
                    onAddTransaction = { accId, type, amount, cat, merchant, note, toId, photoUri, tripTag ->
                        vm.addTransaction(accId, type, amount, cat, merchant, note, toId, photoUri, tripTag)
                    },
                    onSaveAccount = vm::saveAccount,
                    onUpdateCategory = vm::updateCategory,
                    onUpdateTransactionDetails = vm::updateTransactionDetails,
                    onSaveMerchantRule = vm::saveMerchantRule,
                    onMarkAsTransfer = vm::markAsTransfer,
                    onDeleteTransaction = vm::deleteTransaction
                )
                AppRoute.BILLS -> CommitmentsScreen(
                    commitments = commitments,
                    paidKeysCsv = paidCommitments,
                    pausedIdsCsv = pausedCommitments,
                    onTogglePaid = vm::toggleCommitmentPaid,
                    onTogglePaused = vm::toggleCommitmentPaused,
                    onSave = vm::saveCommitment,
                    onDelete = vm::deleteCommitment
                )
                AppRoute.STATS -> StatsScreen(transactions = transactions, monthStartDay = monthStartDay, hideAmounts = privacyMode)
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
                    onMoveTransactionsAndDelete = vm::moveTransactionsAndDeleteAccount
                )
                AppRoute.SETTINGS -> SettingsScreen(
                    userName = userName,
                    themeMode = themeMode,
                    appLanguage = appLanguage,
                    biometricEnabled = biometricEnabled,
                    autoCaptureEnabled = autoCapture,
                    atmToCashWallet = atmToCash,
                    privacyMode = privacyMode,
                    flipToHide = flipToHide,
                    askSaveMerchantRule = askMerchant,
                    dailyReminders = dailyReminders,
                    ccDueReminders = ccReminders,
                    roastEnabled = roastEnabled,
                    monthStartDay = monthStartDay,
                    onUserNameChange = vm::setUserName,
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
                    onOpenRules = { route = AppRoute.RULES },
                    onOpenAutoTracking = { vm.clearStatus(); route = AppRoute.AUTO_TRACKING },
                    onOpenIgnored = { route = AppRoute.IGNORED },
                    onOpenMerchantRules = { route = AppRoute.MERCHANT_RULES },
                    onOpenBudgetsDebts = { route = AppRoute.BUDGETS_DEBTS },
                    onOpenHousehold = { vm.clearStatus(); route = AppRoute.HOUSEHOLD },
                    onExportCsv = { vm.exportCsv(context) },
                    onExportHtml = { vm.exportHtml(context) },
                    onExportBackup = { vm.exportJsonBackup(context) },
                    statusMessage = statusMessage,
                    onRefreshFxRates = vm::refreshFxRates,
                    onSaveBackupFile = { uri, pass -> vm.saveBackupToUri(context, uri, pass) },
                    onRestoreBackupFile = { uri, pass -> vm.restoreBackupFromUri(context, uri, pass) },
                    onResetAll = vm::resetAllData,
                    onBack = { route = AppRoute.WALLET }
                )
                AppRoute.RULES -> RulesAndTestScreen(rules = rules, testResult = testResult, onRunTest = vm::runParserTest, onSaveRule = vm::saveRule, onDeleteRule = vm::deleteRule, onBack = { route = AppRoute.SETTINGS })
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
                AppRoute.IGNORED -> IgnoredCardsScreen(entries = ignored, onAdd = vm::saveIgnoredEntry, onDelete = vm::deleteIgnoredEntry, onBack = { route = AppRoute.SETTINGS })
                AppRoute.MERCHANT_RULES -> MerchantRulesScreen(rules = merchantRules, onAdd = vm::saveMerchantRule, onDelete = vm::deleteMerchantRule, onBack = { route = AppRoute.SETTINGS })
                AppRoute.BUDGETS_DEBTS -> BudgetsAndDebtsScreen(
                    budgets = budgets, debts = debts, transactions = transactions,
                    monthStartDay = monthStartDay, hideAmounts = privacyMode,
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
            }
        }
    }
}

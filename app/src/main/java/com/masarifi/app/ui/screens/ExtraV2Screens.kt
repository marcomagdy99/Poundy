package com.masarifi.app.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.masarifi.app.domain.parseIgnoredCardsCsv
import com.masarifi.app.domain.parseMoneyToPiasters
import com.masarifi.app.data.model.CategoryBudgetEntity
import com.masarifi.app.data.model.DebtEntity
import com.masarifi.app.data.model.EgyptianPresets
import com.masarifi.app.data.model.IgnoredEntryEntity
import com.masarifi.app.data.model.MerchantRuleEntity
import com.masarifi.app.data.model.TransactionEntity
import com.masarifi.app.data.model.TransactionType
import com.masarifi.app.ui.ExpenseRed
import com.masarifi.app.ui.IncomeGreen
import com.masarifi.app.ui.formatEgp
import com.masarifi.app.ui.tr
import com.masarifi.app.ui.startOfCycleMillis

@Composable
fun HouseholdScreen(
    userName: String,
    transactions: List<TransactionEntity>,
    onImportFile: (android.net.Uri) -> Unit,
    onShareFile: () -> Unit,
    statusMessage: String?,
    onBack: () -> Unit
) {
    val importLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onImportFile(uri) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ScreenHeader(tr("Household", "البيت المشترك", "Haushalt", "Foyer partagé"), onBack) }
        if (statusMessage != null) {
            item {
                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                    Text(statusMessage, modifier = Modifier.fillMaxWidth().padding(12.dp), fontSize = 13.sp)
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Track expenses together", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(
                        "Current member: ${userName.ifBlank { "Me" }} • ${transactions.size} transactions",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = onShareFile, modifier = Modifier.fillMaxWidth()) {
                        Text("Create & Share Household File")
                    }
                    OutlinedButton(
                        onClick = { runCatching { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) } },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Join / Import Partner File")
                    }
                }
            }
        }
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Notes (How Household Works)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(
                        "1. Tap \"Create & Share Household File\" to generate a small sync file tagged with your name and send it via WhatsApp or Quick Share.\n" +
                            "2. Your partner opens Poundy > Settings > Household > \"Join / Import Partner File\" and selects it.\n" +
                            "3. Their transactions are merged into your list without deleting your existing data.\n" +
                            "4. Note: This is local & private (no servers or accounts). It is NOT real-time — share an updated file whenever you want to sync again.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutoTrackingScreen(
    smsEnabled: Boolean,
    notifEnabled: Boolean,
    allowedApps: String,
    filterChips: String,
    statusMessage: String?,
    onSmsToggle: (Boolean) -> Unit,
    onNotifToggle: (Boolean) -> Unit,
    onAllowedAppsChange: (String) -> Unit,
    onChipsChange: (String) -> Unit,
    onImportPastSms: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var newChip by remember { mutableStateOf("") }
    var newPkg by remember { mutableStateOf("") }
    val chips = remember(filterChips) { filterChips.split(",").map { it.trim() }.filter { it.isNotEmpty() } }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ScreenHeader(tr("Automatic Tracking", "التتبع التلقائي", "Automatisches Tracking", "Suivi automatique"), onBack)
        }
        if (statusMessage != null) {
            item {
                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                    Text(statusMessage, modifier = Modifier.fillMaxWidth().padding(12.dp), fontSize = 13.sp)
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToggleRow("Bank SMS Tracking", "CIB, NBE, Banque Misr, QNB & all banks", smsEnabled, onSmsToggle)
                    ToggleRow("Bank App Notifications", "InstaPay, Telda, Klivvr, Nexta, myFawry", notifEnabled, onNotifToggle)
                    OutlinedButton(onClick = onImportPastSms, modifier = Modifier.fillMaxWidth()) {
                        Text("Import Past Bank SMS")
                    }
                }
            }
        }
        item { TrackingHealthCard() }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Allowed Notification Apps (package)", fontWeight = FontWeight.Bold)
                    Text(allowedApps.ifBlank { "All apps" }, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = newPkg, onValueChange = { newPkg = it }, label = { Text("com.bank.app") }, singleLine = true, modifier = Modifier.weight(1f))
                        Button(onClick = {
                            if (newPkg.isNotBlank()) {
                                val updated = (allowedApps.split(",").map { it.trim() }.filter { it.isNotEmpty() } + newPkg.trim()).distinct().joinToString(",")
                                onAllowedAppsChange(updated)
                                newPkg = ""
                            }
                        }) { Text("Add") }
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Keywords (${chips.size})", fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        chips.forEach { chip ->
                            InputChip(
                                selected = false,
                                onClick = { onChipsChange(chips.filter { it != chip }.joinToString(",")) },
                                label = { Text(chip, fontSize = 12.sp) },
                                trailingIcon = { Icon(Icons.Outlined.Close, contentDescription = "Remove", modifier = Modifier.size(14.dp)) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = newChip, onValueChange = { newChip = it }, label = { Text("Add keyword") }, singleLine = true, modifier = Modifier.weight(1f))
                        Button(onClick = {
                            if (newChip.isNotBlank()) {
                                onChipsChange((chips + newChip.trim()).distinct().joinToString(","))
                                newChip = ""
                            }
                        }) { Text("Add") }
                    }
                }
            }
        }
    }
}


@Composable
private fun TrackingHealthCard() {
    val context = LocalContext.current
    var refreshKey by remember { mutableStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshKey++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val smsGranted = remember(refreshKey) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED
    }
    val notifGranted = remember(refreshKey) {
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
    }
    val batteryExempt = remember(refreshKey) {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        pm.isIgnoringBatteryOptimizations(context.packageName)
    }
    fun openAppSettings() {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                tr("Automatic tracking health", "حالة التتبع التلقائي", "Status der automatischen Erfassung", "État du suivi automatique"),
                fontWeight = FontWeight.Bold
            )
            HealthRow(
                ok = smsGranted,
                title = tr("SMS permission", "صلاحية الرسائل", "SMS-Berechtigung", "Autorisation SMS"),
                subtitle = if (smsGranted) tr("Granted", "مفعلة", "Erteilt", "Accordée")
                    else tr("Not granted. Bank SMS will not be captured.", "مش مفعلة. رسائل البنك مش هتتلقط.", "Nicht erteilt.", "Non accordée."),
                actionLabel = if (smsGranted) null else tr("Open app settings", "افتح إعدادات التطبيق", "App-Einstellungen", "Réglages de l'app"),
                onAction = { openAppSettings() }
            )
            HealthRow(
                ok = notifGranted,
                title = tr("Notification access", "صلاحية قراءة الإشعارات", "Benachrichtigungszugriff", "Accès aux notifications"),
                subtitle = if (notifGranted) tr("Enabled", "مفعلة", "Aktiviert", "Activé")
                    else tr("Not enabled. Bank app notifications will not be captured.", "مش مفعلة. إشعارات تطبيقات البنك مش هتتلقط.", "Nicht aktiviert.", "Non activé."),
                actionLabel = if (notifGranted) null else tr("Open notification access", "افتح صلاحية الإشعارات", "Zugriff öffnen", "Ouvrir l'accès"),
                onAction = {
                    runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                }
            )
            HealthRow(
                ok = batteryExempt,
                title = tr("Battery optimization", "تحسين البطارية", "Akkuoptimierung", "Optimisation de la batterie"),
                subtitle = if (batteryExempt) tr("Exempt. Tracking keeps running in the background.", "مستثنى. التتبع هيكمل في الخلفية.", "Ausgenommen.", "Exempté.")
                    else tr("Not exempt. Android may delay or stop tracking.", "مش مستثنى. أندرويد ممكن يأخر أو يوقف التتبع.", "Nicht ausgenommen.", "Non exempté."),
                actionLabel = if (batteryExempt) null else tr("Request exemption", "اطلب الاستثناء", "Ausnahme anfordern", "Demander l'exemption"),
                onAction = {
                    runCatching {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                Uri.parse("package:${context.packageName}")
                            )
                        )
                    }.onFailure {
                        runCatching { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
                    }
                }
            )
            HealthRow(
                ok = null,
                title = tr("Samsung: Never sleeping apps", "سامسونج: التطبيقات التي لا تنام أبدًا", "Samsung: Nie schlafende Apps", "Samsung : applications jamais en veille"),
                subtitle = tr("Settings > Battery > Background usage limits > Never sleeping apps > add Poundy.",
                    "الإعدادات > البطارية > حدود الاستخدام في الخلفية > التطبيقات التي لا تنام أبدًا > ضيف Poundy.",
                    "Einstellungen > Akku > Hintergrundnutzung > Nie schlafende Apps > Poundy hinzufügen.",
                    "Réglages > Batterie > Limites en arrière-plan > Jamais en veille > ajouter Poundy."),
                actionLabel = tr("Open app settings", "افتح إعدادات التطبيق", "App-Einstellungen", "Réglages de l'app"),
                onAction = { openAppSettings() }
            )
            HealthRow(
                ok = null,
                title = tr("Samsung: Pause app activity if unused", "سامسونج: إيقاف نشاط التطبيق إذا لم يُستخدم", "Samsung: App-Aktivität pausieren", "Samsung : suspendre si inutilisée"),
                subtitle = tr("Turn this off in App info so permissions are never auto-removed.",
                    "اقفلها من معلومات التطبيق عشان الصلاحيات ما تتشالش لوحدها.",
                    "In App-Info deaktivieren, damit Berechtigungen bleiben.",
                    "Désactivez-la dans les infos de l'app pour garder les autorisations."),
                actionLabel = tr("Open app settings", "افتح إعدادات التطبيق", "App-Einstellungen", "Réglages de l'app"),
                onAction = { openAppSettings() }
            )
        }
    }
}

@Composable
private fun HealthRow(ok: Boolean?, title: String, subtitle: String, actionLabel: String?, onAction: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = if (ok == true) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
            contentDescription = null,
            tint = if (ok == true) androidx.compose.ui.graphics.Color(0xFF059669)
                else androidx.compose.ui.graphics.Color(0xFFD97706)
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (actionLabel != null) {
                OutlinedButton(onClick = onAction, modifier = Modifier.padding(top = 6.dp)) {
                    Text(actionLabel, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun IgnoredCardsScreen(
    entries: List<IgnoredEntryEntity>,
    onAdd: (String, Boolean) -> Unit,
    onDelete: (IgnoredEntryEntity) -> Unit,
    onBack: () -> Unit,
    ignoredCardsCsv: String = "",
    onAddCard: (String) -> Unit = {},
    onRemoveCard: (String) -> Unit = {}
) {
    var cardDigits by remember { mutableStateOf("") }
    var digits by remember { mutableStateOf("") }
    var phrase by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ScreenHeader(tr("Ignored cards", "الكروت المتجاهلة", "Ignorierte Karten", "Cartes ignorées"), onBack) }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr("Ignored cards", "الكروت المتجاهلة", "Ignorierte Karten", "Cartes ignorées"), fontWeight = FontWeight.Bold)
                    Text(
                        tr("Skip SMS from certain cards. Messages for these last 4 digits are not recorded and never show in Missed messages.",
                            "تخطي رسائل كروت معينة. رسائل آخر 4 أرقام دول مش هتتسجل ولا تظهر في الرسائل الفائتة.",
                            "SMS bestimmter Karten überspringen. Nachrichten zu diesen letzten 4 Ziffern werden nicht erfasst.",
                            "Ignorer les SMS de certaines cartes. Ces 4 derniers chiffres ne sont jamais enregistrés."),
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = cardDigits,
                            onValueChange = { cardDigits = it.filter(Char::isDigit).take(4) },
                            label = { Text("•••• 1234") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true, modifier = Modifier.weight(1f)
                        )
                        Button(
                            enabled = cardDigits.length == 4,
                            onClick = { onAddCard(cardDigits); cardDigits = "" }
                        ) { Text(tr("Add", "ضيف", "Hinzufügen", "Ajouter")) }
                    }
                    parseIgnoredCardsCsv(ignoredCardsCsv).forEach { last4 ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("•••• $last4", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onRemoveCard(last4) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Remove ignored card $last4")
                            }
                        }
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Ignore by card / account digits", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = digits, onValueChange = { digits = it.filter(Char::isDigit).take(6) }, label = { Text("e.g. 1234") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        Button(onClick = { if (digits.isNotBlank()) { onAdd(digits, false); digits = "" } }) { Text("Add") }
                    }
                    Text("Ignore by text phrase", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = phrase, onValueChange = { phrase = it }, label = { Text("e.g. Platinum Card") }, singleLine = true, modifier = Modifier.weight(1f))
                        Button(onClick = { if (phrase.isNotBlank()) { onAdd(phrase, true); phrase = "" } }) { Text("Add") }
                    }
                }
            }
        }
        items(entries, key = { it.id }) { e ->
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(e.value, fontWeight = FontWeight.Bold)
                        Text(if (e.isTextPhrase) "Text phrase" else "Card / account digits", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onDelete(e) }) { Icon(Icons.Outlined.Delete, contentDescription = "Delete") }
                }
            }
        }
    }
}

@Composable
fun MerchantRulesScreen(
    rules: List<MerchantRuleEntity>,
    onAdd: (String, String) -> Unit,
    onDelete: (MerchantRuleEntity) -> Unit,
    onBack: () -> Unit
) {
    var merchant by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Food") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ScreenHeader(tr("Merchant Rules", "قواعد التجار", "Händlerregeln", "Règles marchands"), onBack) }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Auto-file merchants into a category", fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = merchant, onValueChange = { merchant = it }, label = { Text("Merchant (e.g. Kazyon, BIM, Sahl)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("Category: $category", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRowChips(EgyptianPresets.expenseCategories, category) { category = it }
                    Button(onClick = { if (merchant.isNotBlank()) { onAdd(merchant, category); merchant = "" } }, modifier = Modifier.fillMaxWidth()) {
                        Text("Save Rule")
                    }
                }
            }
        }
        items(rules, key = { it.id }) { r ->
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(r.merchantPattern, fontWeight = FontWeight.Bold)
                        Text("→ ${r.category}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onDelete(r) }) { Icon(Icons.Outlined.Delete, contentDescription = "Delete") }
                }
            }
        }
    }
}

@Composable
fun BudgetsAndDebtsScreen(
    budgets: List<CategoryBudgetEntity>,
    debts: List<DebtEntity>,
    transactions: List<TransactionEntity>,
    monthStartDay: Int,
    hideAmounts: Boolean,
    monthStartSalaryMode: Boolean = false,
    carryOverEnabled: Boolean = false,
    onCarryOverChange: (Boolean) -> Unit = {},
    onSaveBudget: (String, Long) -> Unit,
    onDeleteBudget: (CategoryBudgetEntity) -> Unit,
    onSaveDebt: (DebtEntity) -> Unit,
    onDeleteDebt: (DebtEntity) -> Unit,
    onBack: () -> Unit
) {
    val cycleStart = remember(transactions, monthStartDay, monthStartSalaryMode) {
        com.masarifi.app.domain.cycleStartMillis(transactions, monthStartSalaryMode, monthStartDay)
    }
    var budgetCat by remember { mutableStateOf("Food") }
    var budgetLimit by remember { mutableStateOf("") }
    var person by remember { mutableStateOf("") }
    var debtAmt by remember { mutableStateOf("") }
    var owedToMe by remember { mutableStateOf(true) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ScreenHeader(tr("Budgets & People", "الميزانيات والديون", "Budgets & Personen", "Budgets et dettes"), onBack) }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Monthly Category Budgets", fontWeight = FontWeight.Bold)
                    FlowRowChips(listOf("Food", "Groceries", "Transport", "Bills", "Shopping", "Entertainment"), budgetCat) { budgetCat = it }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tr("Carry over unused budget", "ترحيل المتبقي للشهر القادم", "Restbudget übertragen", "Reporter le reste"), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text(tr("Alerts at 50%, 80%, and 100%", "تنبيه عند 50% و80% و100%", "Warnung bei 50%, 80%, 100%", "Alertes à 50%, 80%, 100%"), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = carryOverEnabled, onCheckedChange = onCarryOverChange)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = budgetLimit, onValueChange = { budgetLimit = it }, label = { Text("Limit (EGP)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                        Button(onClick = {
                            val lim = parseMoneyToPiasters(budgetLimit) ?: return@Button
                            onSaveBudget(budgetCat, lim)
                            budgetLimit = ""
                        }) { Text("Set") }
                    }
                }
            }
        }
        items(budgets, key = { it.id }) { b ->
            val prevCycleStart = remember(cycleStart) {
                java.util.Calendar.getInstance().apply {
                    timeInMillis = cycleStart
                    add(java.util.Calendar.MONTH, -1)
                }.timeInMillis
            }
            val spent = transactions.filter {
                it.timestamp >= cycleStart && it.type == TransactionType.EXPENSE && it.category.equals(b.category, ignoreCase = true)
            }.sumOf { it.amount }
            val prevSpent = transactions.filter {
                it.timestamp >= prevCycleStart && it.timestamp < cycleStart && it.type == TransactionType.EXPENSE && it.category.equals(b.category, ignoreCase = true)
            }.sumOf { it.amount }
            val effLimit = com.masarifi.app.domain.effectiveBudgetLimit(b.monthlyLimit, prevSpent, carryOverEnabled)
            val ratio = (if (effLimit > 0L) (spent.toDouble() / effLimit.toDouble()).toFloat() else 0f).coerceIn(0f, 1f)
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(b.category, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("${formatEgp(spent, hidden = hideAmounts)} / ${formatEgp(effLimit, hidden = hideAmounts)}", fontSize = 12.sp)
                        IconButton(onClick = { onDeleteBudget(b) }) { Icon(Icons.Outlined.Delete, contentDescription = "Delete", modifier = Modifier.size(18.dp)) }
                    }
                    LinearProgressIndicator(progress = { ratio }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
        item {
            Spacer(Modifier.height(6.dp))
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("People & Debts (I owe / Owed to me)", fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = person, onValueChange = { person = it }, label = { Text("Person Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = owedToMe, onClick = { owedToMe = true }, label = { Text("Owed to me") })
                        FilterChip(selected = !owedToMe, onClick = { owedToMe = false }, label = { Text("I owe") })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = debtAmt, onValueChange = { debtAmt = it }, label = { Text("Amount (EGP)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                        Button(onClick = {
                            val amt = parseMoneyToPiasters(debtAmt) ?: return@Button
                            if (person.isBlank()) return@Button
                            onSaveDebt(DebtEntity(personName = person.trim(), amount = amt, isOwedToMe = owedToMe))
                            person = ""; debtAmt = ""
                        }) { Text("Add") }
                    }
                }
            }
        }
        items(debts, key = { it.id }) { d ->
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = d.settled, onCheckedChange = { onSaveDebt(d.copy(settled = it)) })
                    Column(modifier = Modifier.weight(1f)) {
                        Text(d.personName, fontWeight = FontWeight.Bold)
                        Text(if (d.isOwedToMe) "Owed to me" else "I owe", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(formatEgp(d.amount, hidden = hideAmounts), fontWeight = FontWeight.Bold, color = if (d.isOwedToMe) IncomeGreen else ExpenseRed)
                    IconButton(onClick = { onDeleteDebt(d) }) { Icon(Icons.Outlined.Delete, contentDescription = "Delete", modifier = Modifier.size(18.dp)) }
                }
            }
        }
    }
}

@Composable
private fun ScreenHeader(title: String, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") }
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold)
            Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowRowChips(options: List<String>, selected: String, onSelect: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { opt ->
            FilterChip(selected = opt == selected, onClick = { onSelect(opt) }, label = { Text(opt, fontSize = 12.sp) })
        }
    }
}

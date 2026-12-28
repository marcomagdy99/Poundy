package com.masarifi.app.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.masarifi.app.domain.parseMoneyToPiasters
import com.masarifi.app.parser.guessConvertFields
import com.masarifi.app.data.model.AccountEntity
import com.masarifi.app.data.model.EgyptianPresets
import com.masarifi.app.data.model.IgnoredMessageEntity
import com.masarifi.app.data.model.TransactionType
import com.masarifi.app.ui.ExpenseRed
import com.masarifi.app.ui.formatShortDate
import com.masarifi.app.ui.tr

/**
 * Feature 1: Inbox of SMS and app notifications that the parser ignored.
 */
@Composable
fun MissedMessagesScreen(
    messages: List<IgnoredMessageEntity>,
    accounts: List<AccountEntity>,
    onConvert: (Long, Long, TransactionType, Long, String, String, String) -> Unit,
    onDismiss: (Long) -> Unit,
    onCreateRule: (String) -> Unit = {},
    onBack: () -> Unit
) {
    var converting by remember { mutableStateOf<IgnoredMessageEntity?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
                Text(
                    tr("Missed messages", "رسائل لم تُسجّل", "Verpasste Nachrichten", "Messages manqués"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        if (messages.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        tr(
                            "All caught up — no unparsed messages right now.",
                            "كل شيء مضبوط — لا توجد رسائل غير مسجّلة حالياً.",
                            "Alles erfasst — keine unklaren Nachrichten.",
                            "Tout est à jour — aucun message ignoré."
                        ),
                        modifier = Modifier.padding(18.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(messages, key = { it.id }) { msg ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "${msg.sender.ifBlank { msg.source }} • ${msg.source}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                formatShortDate(msg.timestamp),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            msg.rawText,
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            msg.reason,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { converting = msg },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(tr("Convert", "تسجيل", "Umwandeln", "Convertir"), fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { onDismiss(msg.id) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(tr("Not a transaction", "ليست معاملة", "Keine Buchung", "Ignorer"), fontSize = 12.sp)
                            }
                        }
                        TextButton(
                            onClick = { onCreateRule(msg.sender) },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(
                                tr("New bank sender? Create rule →", "مرسل بنكي جديد؟ إنشاء قاعدة ←", "Neuer Absender? Regel erstellen →", "Nouvel expéditeur ? Créer une règle →"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }

    converting?.let { msg ->
        val guess = remember(msg.id) { guessConvertFields(msg.rawText, msg.sender, accounts) }
        var amountText by remember(msg.id) { mutableStateOf(guess.amountText) }
        var merchant by remember(msg.id) { mutableStateOf(guess.merchant ?: msg.sender.ifBlank { "Transaction" }) }
        var note by remember(msg.id) { mutableStateOf(msg.rawText.take(120)) }
        var type by remember(msg.id) { mutableStateOf(TransactionType.EXPENSE) }
        var accountId by remember(msg.id) { mutableStateOf(guess.accountId ?: accounts.firstOrNull()?.id ?: 0L) }
        val cats = if (type == TransactionType.INCOME) EgyptianPresets.incomeCategories else EgyptianPresets.expenseCategories
        var category by remember(msg.id, type) { mutableStateOf(guess.category?.takeIf { it in cats } ?: cats.first()) }

        FullScreenFormDialog(
            title = tr("Convert to transaction", "تحويل لمعاملة", "In Buchung umwandeln", "Convertir en transaction"),
            confirmLabel = tr("Save", "حفظ", "Speichern", "Enregistrer"),
            onDismiss = { converting = null },
            onConfirm = {
                val amt = parseMoneyToPiasters(amountText) ?: return@FullScreenFormDialog
                if (amt <= 0L || accountId == 0L) return@FullScreenFormDialog
                onConvert(msg.id, accountId, type, amt, category, merchant, note)
                converting = null
            }
        ) {
            Text("TYPE", fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(TransactionType.EXPENSE, TransactionType.INCOME).forEach { t ->
                    FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.name) })
                }
            }
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Amount (EGP)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = merchant,
                onValueChange = { merchant = it },
                label = { Text("Merchant") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (accounts.isNotEmpty()) {
                Text("ACCOUNT", fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(accounts) { acc ->
                        FilterChip(selected = accountId == acc.id, onClick = { accountId = acc.id }, label = { Text(if (acc.last4.isNotBlank()) "${acc.name} ••••${acc.last4}" else acc.name) })
                    }
                }
            }
            Text("CATEGORY", fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(cats) { cat ->
                    FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                }
            }
        }
    }
}

/**
 * Feature 2: Compact capture health check banner shown only when SMS/Notification access or
 * battery optimization exemption needs attention.
 */
@Composable
fun CaptureHealthBanner(
    lastSmsIngestAt: Long,
    lastNotifIngestAt: Long
) {
    val context = LocalContext.current
    val hasSms = ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) ==
        PackageManager.PERMISSION_GRANTED
    val hasNotif = NotificationManagerCompat.getEnabledListenerPackages(context)
        .contains(context.packageName)
    val pm = context.getSystemService(PowerManager::class.java)
    val batteryExempt = pm?.isIgnoringBatteryOptimizations(context.packageName) ?: true

    val now = System.currentTimeMillis()
    val sevenDaysMs = 7L * 86_400_000L
    val staleSms = hasSms && lastSmsIngestAt > 0L && now - lastSmsIngestAt > sevenDaysMs
    val staleNotif = hasNotif && lastNotifIngestAt > 0L && now - lastNotifIngestAt > sevenDaysMs

    val issue: Pair<String, () -> Unit>? = when {
        !hasSms -> tr(
            "SMS permission is off, so bank text alerts are not being recorded.",
            "صلاحية الرسائل مغلقة، لذلك لا يتم تسجيل رسائل البنوك.",
            "SMS-Berechtigung ist aus, Bank-SMS werden nicht erfasst.",
            "Permission SMS désactivée : les alertes bancaires ne sont pas enregistrées."
        ) to {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                    }
                )
            }
        }
        !hasNotif -> tr(
            "Notification access is off, so purchases from bank apps may be missing.",
            "صلاحية الإشعارات مغلقة، فقد تفوتك عمليات تطبيقات البنوك.",
            "Benachrichtigungszugriff ist aus — App-Buchungen fehlen evtl.",
            "Accès aux notifications désactivé — certaines opérations peuvent manquer."
        ) to {
            runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        }
        !batteryExempt -> tr(
            "Battery optimization is active and may stop auto-tracking in the background.",
            "توفير البطارية مفعّل وقد يوقف التتبع التلقائي في الخلفية.",
            "Akkuoptimierung ist aktiv und kann das Tracking im Hintergrund stoppen.",
            "L'optimisation batterie est active et peut couper le suivi en arrière-plan."
        ) to {
            runCatching {
                context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }
        }
        staleSms || staleNotif -> tr(
            "No new bank alerts captured in the last 7 days. Check permissions or battery settings.",
            "لم يتم التقاط أي رسائل بنكية آخر 7 أيام. راجع الصلاحيات أو إعدادات البطارية.",
            "Seit 7 Tagen keine neuen Bank-Meldungen erfasst. Prüfe Berechtigungen.",
            "Aucune alerte bancaire reçue depuis 7 jours. Vérifiez les réglages."
        ) to {
            runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        }
        else -> null
    }

    if (issue == null) return

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { issue.second() },
        shape = RoundedCornerShape(14.dp),
        color = ExpenseRed.copy(alpha = 0.12f)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = ExpenseRed)
            Spacer(Modifier.width(10.dp))
            Text(
                issue.first,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                tr("Fix", "إصلاح", "Beheben", "Corriger"),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = ExpenseRed
            )
        }
    }
}

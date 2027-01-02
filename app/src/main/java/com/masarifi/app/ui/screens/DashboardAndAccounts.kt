package com.masarifi.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import android.widget.Toast
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material.icons.outlined.Close
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DatePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Wallet
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.FlightTakeoff
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.masarifi.app.domain.parseMoneyToPiasters
import com.masarifi.app.domain.toMoneyInputText
import com.masarifi.app.data.model.AccountEntity
import com.masarifi.app.data.model.AccountType
import com.masarifi.app.data.model.CommitmentEntity
import com.masarifi.app.domain.calculateSafeToSpend
import com.masarifi.app.data.model.EgyptianPresets
import com.masarifi.app.data.model.TransactionEntity
import com.masarifi.app.data.model.TransactionType
import com.masarifi.app.ui.BrandBlue
import com.masarifi.app.ui.BrandTeal
import com.masarifi.app.ui.CategoryIconBadge
import com.masarifi.app.ui.categoryIcon
import com.masarifi.app.ui.ExpenseRed
import com.masarifi.app.ui.IncomeGreen
import com.masarifi.app.ui.formatEgp
import com.masarifi.app.ui.formatMonthYear
import com.masarifi.app.ui.formatShortDate
import com.masarifi.app.ui.startOfTodayMillis
import com.masarifi.app.ui.tr
import com.masarifi.app.ui.AppLanguage
import com.masarifi.app.ui.LocalAppLanguage

private data class AnswerCard(val id: String, val title: String, val body: String, val action: String, val onAction: () -> Unit)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    accounts: List<AccountEntity>,
    transactions: List<TransactionEntity>,
    commitments: List<CommitmentEntity> = emptyList(),
    paidKeysCsv: String = "",
    pausedIdsCsv: String = "",
    missedMessagesCount: Int = 0,
    missedRawTexts: List<String> = emptyList(),
    ignoredCardsCsv: String = "",
    dismissedNeedsAnswerCsv: String = "",
    onDismissNeedsAnswer: (String) -> Unit = {},
    lastSmsIngestAt: Long = 0L,
    lastNotifIngestAt: Long = 0L,
    userName: String = "",
    defaultAccountId: Long = -1L,
    openQuickAddInitially: Boolean = false,
    onQuickAddConsumed: () -> Unit = {},
    hideAmounts: Boolean = false,
    monthStartDay: Int = 1,
    monthStartSalaryMode: Boolean = false,
    customCategories: com.masarifi.app.domain.CustomCategoriesState = com.masarifi.app.domain.CustomCategoriesState(),
    askSaveMerchantRule: Boolean = true,
    onTogglePrivacy: () -> Unit = {},
    atmToCashWallet: Boolean = false,
    onAtmToCashChange: (Boolean) -> Unit = {},
    autoInstapayFee: Boolean = false,
    onAutoInstapayFeeChange: (Boolean) -> Unit = {},
    onOpenAccounts: () -> Unit,
    onOpenAccountDetail: (Long) -> Unit = {},
    onOpenBills: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenMissedMessages: () -> Unit = {},
    onAddTransaction: (Long, TransactionType, Long, String, String, String, Long?, String, String, Long) -> Unit,
    onSaveAccount: (AccountEntity) -> Unit,
    onUpdateCategory: (Long, String) -> Unit,
    onUpdateTransactionDetails: (Long, String, String, String, String) -> Unit = { _, _, _, _, _ -> },
    onUpdateTransactionFull: (TransactionEntity) -> Unit = {},
    onSaveMerchantRule: (String, String) -> Unit = { _, _ -> },
    onMarkAsTransfer: (Long) -> Unit,
    onDeleteTransaction: (Long) -> Unit
) {
    val totalBalance = remember(accounts) {
        accounts.filter { !it.excludeFromTotal && it.type != AccountType.CREDIT_CARD }.sumOf { it.balance }
    }
    val totalCreditOwed = remember(accounts) {
        accounts.filter { it.type == AccountType.CREDIT_CARD }.sumOf { it.creditSpent }
    }
    val todayStart = remember { startOfTodayMillis() }
    val todaySpend = remember(transactions, todayStart) {
        transactions
            .filter { it.timestamp >= todayStart && it.type == TransactionType.EXPENSE }
            .sumOf { it.amount }
    }
    val safeToSpend = remember(transactions, commitments, paidKeysCsv, pausedIdsCsv) {
        val cal = Calendar.getInstance()
        val paidSet = paidKeysCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        val pausedSet = pausedIdsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        calculateSafeToSpend(
            transactions = transactions,
            commitments = commitments,
            year = cal.get(Calendar.YEAR),
            monthZeroBased = cal.get(Calendar.MONTH),
            dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
            maxDayInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH),
            paidCommitmentKeys = paidSet,
            pausedCommitmentIds = pausedSet
        )
    }
    var selectedAccountId by remember(accounts, defaultAccountId) {
        mutableStateOf(
            accounts.firstOrNull { it.id == defaultAccountId }?.id ?: accounts.firstOrNull()?.id
        )
    }
    val activeAccount = accounts.firstOrNull { it.id == selectedAccountId } ?: accounts.firstOrNull()

    var showTxDialog by remember { mutableStateOf(openQuickAddInitially) }
    var dialogInitialType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var dialogPresetAccountId by remember { mutableStateOf<Long?>(null) }
    androidx.compose.runtime.LaunchedEffect(openQuickAddInitially) {
        if (openQuickAddInitially) {
            showTxDialog = true
            onQuickAddConsumed()
        }
    }
    var showAccountDialog by remember { mutableStateOf(false) }
    var accountPresetLast4 by remember { mutableStateOf("") }
    var showAtmChoiceDialog by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<TransactionEntity?>(null) }
    var scannedDraft by remember { mutableStateOf<com.masarifi.app.data.ScannedReceipt?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf<TransactionType?>(null) }
    var tripFilter by remember { mutableStateOf<String?>(null) }
    var startDateMillis by remember { mutableStateOf<Long?>(null) }
    var endDateMillis by remember { mutableStateOf<Long?>(null) }
    var showDateRangeDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val ctx = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val tripTags = remember(transactions) {
        transactions.map { it.tripTag.trim() }.filter { it.isNotEmpty() }.distinct().sorted()
    }
    val filteredTransactions = remember(transactions, searchQuery, typeFilter, tripFilter, startDateMillis, endDateMillis) {
        transactions.filter { tx ->
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                tx.merchant.contains(q, ignoreCase = true) ||
                tx.category.contains(q, ignoreCase = true) ||
                tx.note.contains(q, ignoreCase = true) ||
                tx.tripTag.contains(q, ignoreCase = true)
            val matchesType = typeFilter == null || tx.type == typeFilter
            val matchesTrip = tripFilter == null || tx.tripTag.equals(tripFilter, ignoreCase = true)
            val matchesDate = (startDateMillis == null || tx.timestamp >= startDateMillis!!) &&
                (endDateMillis == null || tx.timestamp <= endDateMillis!! + 86_399_999L)
            matchesQuery && matchesType && matchesTrip && matchesDate
        }
    }
    val transactionSections = remember(filteredTransactions) {
        val today = dayStartMillis(System.currentTimeMillis())
        val yesterday = today - 86_400_000L
        val lastWeekStart = today - 7 * 86_400_000L
        val shown = filteredTransactions.take(80)
        listOf(
            "today" to shown.filter { it.timestamp >= today },
            "yesterday" to shown.filter { it.timestamp in yesterday until today },
            "lastweek" to shown.filter { it.timestamp in lastWeekStart until yesterday },
            "earlier" to shown.filter { it.timestamp < lastWeekStart }
        ).filter { it.second.isNotEmpty() }
    }
    val monthTotals = remember(filteredTransactions, transactions, monthStartDay, monthStartSalaryMode) {
        val start = com.masarifi.app.domain.cycleStartMillis(transactions, monthStartSalaryMode, monthStartDay)
        val inMonth = filteredTransactions.filter { it.timestamp >= start }
        Triple(
            start,
            inMonth.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount },
            inMonth.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        )
    }
    val receiptPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = com.masarifi.app.data.ReceiptScanner.scan(ctx, uri).getOrNull()
                if (res != null) scannedDraft = res
            }
        }
    }

    val cashAccount = accounts.firstOrNull { it.type == AccountType.CASH }

    Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 72.dp)
    ) {
        item {
            val hour = remember { java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) }
            val greeting = when (hour) {
                in 5..11 -> tr("Good Morning", "صباح الخير", "Guten Morgen", "Bonjour")
                in 12..17 -> tr("Good Afternoon", "مساء الخير", "Guten Tag", "Bon après-midi")
                else -> tr("Good Evening", "مساء النور", "Guten Abend", "Bonsoir")
            }
            val initials = userName.trim().split(Regex("\\s+"))
                .filter { it.isNotEmpty() }
                .take(2)
                .joinToString("") { it.first().uppercaseChar().toString() }
                .ifBlank { "P" }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Top Bar: Logo + Poundy on left, Profile/Settings initials on right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Brush.linearGradient(listOf(Color(0xFF0B1F44), BrandTeal))),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("P", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "Poundy",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .clickable { onOpenSettings() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            initials,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }

                CaptureHealthBanner(
                    lastSmsIngestAt = lastSmsIngestAt,
                    lastNotifIngestAt = lastNotifIngestAt
                )
                // Greeting
                Column {
                    Text(
                        text = if (userName.isNotBlank()) "$greeting, $userName!" else "$greeting!",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = tr("Your finances, at a glance", "ملخص أموالك في نظرة واحدة", "Deine Finanzen auf einen Blick", "Vos finances en un coup d'œil"),
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Navy Gradient Hero Balance Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF071630), Color(0xFF0B2F5A), Color(0xFF0E5E82))
                            )
                        )
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { onTogglePrivacy() }
                            ) {
                                Text(
                                    text = tr("Available Balance", "الرصيد المتاح", "Verfügbares Guthaben", "Solde disponible"),
                                    color = Color.White.copy(alpha = 0.82f),
                                    fontSize = 13.sp
                                )
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    imageVector = if (hideAmounts) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = "Toggle privacy",
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Surface(
                                color = Color(0xFF10B981).copy(alpha = 0.2f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "${tr("Today", "اليوم", "Heute", "Aujourd'hui")}: ${formatEgp(todaySpend, showDecimals = false, hidden = hideAmounts)}",
                                    color = Color(0xFF6EE7B7),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        val animatedBalance by androidx.compose.animation.core.animateFloatAsState(
                            targetValue = totalBalance.toFloat(),
                            animationSpec = androidx.compose.animation.core.tween(durationMillis = 500),
                            label = "hero_balance"
                        )
                        Text(
                            text = formatEgp(animatedBalance.toLong(), hidden = hideAmounts),
                            color = Color.White,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { onTogglePrivacy() }
                        )
                        if (totalCreditOwed > 0L) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${tr("You owe", "عليك", "Du schuldest", "Vous devez")} -${formatEgp(totalCreditOwed, showDecimals = false, hidden = hideAmounts)}",
                                color = Color(0xFFF87171),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (safeToSpend.isOversubscribed) {
                                tr(
                                    "Over budget by ${formatEgp(safeToSpend.oversubscribedBy, showDecimals = false, hidden = hideAmounts)}",
                                    "تجاوزت الميزانية بـ ${formatEgp(safeToSpend.oversubscribedBy, showDecimals = false, hidden = hideAmounts)}",
                                    "Überzogen um ${formatEgp(safeToSpend.oversubscribedBy, showDecimals = false, hidden = hideAmounts)}",
                                    "Dépassé de ${formatEgp(safeToSpend.oversubscribedBy, showDecimals = false, hidden = hideAmounts)}"
                                )
                            } else {
                                "${tr("Safe daily spend", "المصروف اليومي الآمن", "Sicherer Tagessatz", "Budget jour sûr")}: ${formatEgp(safeToSpend.dailyAmount, showDecimals = false, hidden = hideAmounts)}/${tr("day", "يوم", "Tag", "jour")} • ${safeToSpend.daysLeft} ${tr("days left", "يوم متبقي", "Tage übrig", "jours restants")}"
                            },
                            color = if (safeToSpend.isOversubscribed) Color(0xFFFCA5A5) else Color(0xFFBAE6FD),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (activeAccount != null) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "${activeAccount.name} • ${formatEgp(activeAccount.balance, hidden = hideAmounts)}",
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                // Unified Quick Actions Card with subtle vertical dividers
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CleanActionCell("Add", Icons.Outlined.Add, Modifier.weight(1f)) {
                            dialogInitialType = TransactionType.EXPENSE
                            dialogPresetAccountId = activeAccount?.id
                            showTxDialog = true
                        }
                        ActionDivider()
                        CleanActionCell("Transfer", Icons.Outlined.SwapHoriz, Modifier.weight(1f)) {
                            dialogInitialType = TransactionType.TRANSFER
                            dialogPresetAccountId = activeAccount?.id
                            showTxDialog = true
                        }
                        ActionDivider()
                        CleanActionCell("Bills", Icons.AutoMirrored.Outlined.ReceiptLong, Modifier.weight(1f), onOpenBills)
                        ActionDivider()
                        CleanActionCell("Scan", Icons.Outlined.DocumentScanner, Modifier.weight(1f)) {
                            runCatching {
                                receiptPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        }
                    }
                }

                if (cashAccount != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.clickable {
                            dialogInitialType = TransactionType.EXPENSE
                            dialogPresetAccountId = cashAccount.id
                            showTxDialog = true
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Outlined.Payments,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "Quick Cash Expense",
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Accounts",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "See all >",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clickable { onOpenAccounts() }
                )
            }
        }

        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(accounts, key = { it.id }) { account ->
                    val isSelected = account.id == activeAccount?.id
                    Surface(
                        modifier = Modifier
                            .width(164.dp)
                            .height(144.dp)
                            .clickable { selectedAccountId = account.id; onOpenAccountDetail(account.id) },
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = if (isSelected) BorderStroke(1.5.dp, Color(account.colorHex)) else null,
                        shadowElevation = if (isSelected) 3.dp else 1.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                BankLogoBadge(
                                    bankKey = account.bankKey,
                                    shortName = EgyptianPresets.banks.firstOrNull { it.key == account.bankKey }?.shortName ?: account.name.take(2),
                                    colorHex = account.colorHex,
                                    sizeDp = 36
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (account.id == defaultAccountId)
                                        tr("Main Account", "الحساب الرئيسي", "Hauptkonto", "Compte principal")
                                    else
                                        account.name,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            if (account.type == AccountType.CREDIT_CARD) {
                                // A credit card's balance is available credit, not money owned:
                                // show what is owed first, available credit second.
                                if (account.creditLimit > 0L) {
                                    Text(
                                        if (account.creditSpent > 0L)
                                            "-${formatEgp(account.creditSpent, hidden = hideAmounts)}"
                                        else formatEgp(0L, hidden = hideAmounts),
                                        color = if (account.creditSpent > 0L) ExpenseRed
                                            else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                    Text(
                                        tr("Available", "المتاح", "Verfügbar", "Disponible") +
                                            " ${formatEgp(account.creditAvailable, hidden = hideAmounts)}",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 12.sp
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(
                                                    (account.creditSpent.toFloat() / account.creditLimit.toFloat())
                                                        .coerceIn(0f, 1f)
                                                )
                                                .height(5.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(ExpenseRed)
                                        )
                                    }
                                } else {
                                    Text(
                                        tr("Set credit limit", "حدد حد الكارت", "Limit festlegen", "Définir la limite"),
                                        color = ExpenseRed,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        tr("Available", "المتاح", "Verfügbar", "Disponible") +
                                            " ${formatEgp(account.balance, hidden = hideAmounts)}",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 12.sp
                                    )
                                }
                            } else {
                                Text(
                                    formatEgp(account.balance, hidden = hideAmounts),
                                    color = if (account.balance < 0L) ExpenseRed
                                        else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            if (account.last4.isNotBlank()) {
                                Text(
                                    "•••• ${account.last4}",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }

                item {
                    Surface(
                        modifier = Modifier
                            .width(74.dp)
                            .height(144.dp)
                            .clickable { accountPresetLast4 = ""; showAccountDialog = true },
                        shape = RoundedCornerShape(18.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Outlined.Add,
                                contentDescription = "Add account",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }


        item {
            val dismissed = com.masarifi.app.domain.parseDismissedNeedsAnswer(dismissedNeedsAnswerCsv)
            val cards = mutableListOf<AnswerCard>()
            if (missedMessagesCount > 0 && "missed" !in dismissed) {
                cards += AnswerCard(
                    "missed",
                    tr("$missedMessagesCount message(s) to sort", "$missedMessagesCount رسالة محتاجة مراجعة", "$missedMessagesCount Nachricht(en) zu prüfen", "$missedMessagesCount message(s) à trier"),
                    tr("Bank messages Poundy could not record. Review or convert them.", "رسائل بنك ما اتسجلتش. راجعها أو حوّلها لمعاملات.", "Nicht erfasste Banknachrichten prüfen.", "Messages bancaires non enregistrés à vérifier."),
                    tr("Review now", "راجع دلوقتي", "Jetzt prüfen", "Vérifier"),
                    onOpenMissedMessages
                )
            }
            accounts.filter { it.type == AccountType.CREDIT_CARD && it.creditLimit <= 0L }
                .forEach { card ->
                    val id = "limit:${card.id}"
                    if (id !in dismissed) cards += AnswerCard(
                        id,
                        tr("Set the limit for ${card.name}", "حدد ليميت ${card.name}", "Limit für ${card.name} festlegen", "Définir la limite de ${card.name}"),
                        tr("Without a limit Poundy cannot show what you owe on this card.", "من غير ليميت مش هنعرف نحسب عليك كام في الكارت ده.", "Ohne Limit ist der offene Betrag unbekannt.", "Sans limite, le montant dû est inconnu."),
                        tr("Set limit", "حدد الليميت", "Limit festlegen", "Définir"),
                        { onOpenAccountDetail(card.id) }
                    )
                }
            val unknownCards = remember(accounts, transactions, missedRawTexts, ignoredCardsCsv) {
                com.masarifi.app.domain.unknownLast4s(
                    missedRawTexts + transactions.map { it.rawMessage },
                    accounts.map { it.last4 },
                    ignoredCardsCsv
                )
            }
            unknownCards.forEach { last4 ->
                val id = "unknown:$last4"
                if (id !in dismissed) cards += AnswerCard(
                    id,
                    "•••• $last4 " + tr("isn't in Poundy", "مش موجود في Poundy", "ist nicht in Poundy", "n'est pas dans Poundy"),
                    tr("Its transactions land in your main account. Add it so they go to the right place.", "معاملاته بتروح للحساب الرئيسي. ضيفه عشان تروح مكانها الصح.", "Seine Buchungen landen im Hauptkonto.", "Ses transactions vont sur le compte principal."),
                    tr("Add it", "ضيفه", "Hinzufügen", "Ajouter"),
                    { accountPresetLast4 = last4; showAccountDialog = true }
                )
            }
            if (!atmToCashWallet && "atm" !in dismissed) {
                val cycleStart = com.masarifi.app.domain.cycleStartMillis(transactions, monthStartSalaryMode, monthStartDay)
                val withdrawals = transactions.filter {
                    it.timestamp >= cycleStart && it.type == TransactionType.EXPENSE &&
                        it.category.equals("ATM Withdrawal", ignoreCase = true)
                }
                if (withdrawals.isNotEmpty()) {
                    cards += AnswerCard(
                        "atm",
                        tr("${withdrawals.size} cash withdrawal(s) • ${formatEgp(withdrawals.sumOf { it.amount }, hidden = hideAmounts)}",
                           "${withdrawals.size} سحب كاش • ${formatEgp(withdrawals.sumOf { it.amount }, hidden = hideAmounts)}",
                           "${withdrawals.size} Bargeldabhebung(en)", "${withdrawals.size} retrait(s)"),
                        tr("Put it in a Cash wallet, or count it as spent?", "يتحط في محفظة كاش ولا يتحسب مصروف؟", "In Cash-Wallet oder als Ausgabe?", "Portefeuille espèces ou dépense ?"),
                        tr("Choose now", "اختار دلوقتي", "Jetzt wählen", "Choisir"),
                        { showAtmChoiceDialog = true }
                    )
                }
            }
            if (cards.isNotEmpty()) {
                Column(modifier = Modifier.padding(top = 6.dp)) {
                    Text(
                        tr("Needs an answer", "محتاج إجابة", "Braucht eine Antwort", "Besoin d'une réponse"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(cards, key = { it.id }) { card ->
                            Surface(
                                modifier = Modifier.width(300.dp),
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                shadowElevation = 1.dp
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(card.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f))
                                        IconButton(onClick = { onDismissNeedsAnswer(card.id) }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Outlined.Close, contentDescription = "Dismiss", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(card.body, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.height(14.dp))
                                    Surface(
                                        modifier = Modifier.fillMaxWidth().clickable { card.onAction() },
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                    ) {
                                        Text(
                                            card.action,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp,
                                            modifier = Modifier.padding(vertical = 10.dp),
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        tr("Recent Transactions", "أحدث المعاملات", "Letzte Transaktionen", "Transactions récentes"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (startDateMillis != null || endDateMillis != null) {
                            TextButton(onClick = { startDateMillis = null; endDateMillis = null }) {
                                Text("Clear", fontSize = 12.sp)
                            }
                        }
                        IconButton(onClick = { showDateRangeDialog = true }) {
                            Icon(Icons.Outlined.DateRange, contentDescription = "Filter date range")
                        }
                    }
                }
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(tr("Search merchant, category...", "ابحث بالتاجر أو الفئة...", "Händler, Kategorie suchen...", "Rechercher commerçant, catégorie...")) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(selected = typeFilter == null, onClick = { typeFilter = null }, label = { Text(tr("All", "الكل", "Alle", "Tout")) })
                    }
                    items(TransactionType.entries) { t ->
                        FilterChip(
                            selected = typeFilter == t,
                            onClick = { typeFilter = if (typeFilter == t) null else t },
                            label = { Text(t.name.lowercase().replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
                if (tripTags.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(tripTags) { tag ->
                            FilterChip(
                                selected = tripFilter == tag,
                                onClick = { tripFilter = if (tripFilter == tag) null else tag },
                                leadingIcon = { Icon(Icons.Outlined.FlightTakeoff, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text(tag) }
                            )
                        }
                    }
                    if (tripFilter != null) {
                        val tripSpent = filteredTransactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "Trip: $tripFilter • ${if (hideAmounts) "EGP ••••" else formatEgp(tripSpent)} spent (${filteredTransactions.size} item(s))",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        if (filteredTransactions.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val emptyComp by com.airbnb.lottie.compose.rememberLottieComposition(
                            com.airbnb.lottie.compose.LottieCompositionSpec.RawRes(com.masarifi.app.R.raw.empty_wallet)
                        )
                        com.airbnb.lottie.compose.LottieAnimation(
                            composition = emptyComp,
                            iterations = com.airbnb.lottie.compose.LottieConstants.IterateForever,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (transactions.isEmpty())
                                tr(
                                    "No transactions yet. Tap Add or enable SMS & Notification reading in More > Settings.",
                                    "لا توجد معاملات بعد. اضغط Add أو فعّل قراءة الرسايل والإشعارات من الإعدادات.",
                                    "Noch keine Transaktionen. Tippe auf Hinzufügen oder aktiviere SMS-Tracking in den Einstellungen.",
                                    "Aucune transaction. Appuyez sur Ajouter ou activez la lecture des SMS dans Paramètres."
                                )
                            else
                                tr(
                                    "No transactions match your search or filter.",
                                    "لا توجد معاملات تطابق البحث أو الفلتر.",
                                    "Keine Transaktionen passen zur Suche.",
                                    "Aucune transaction ne correspond à votre recherche."
                                ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            item(key = "month_header") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        formatMonthYear(monthTotals.first),
                        fontSize = 13.sp, fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            tr("Spent", "المصروف", "Ausgegeben", "Dépensé") + " " +
                                if (monthTotals.second > 0L) "-${formatEgp(monthTotals.second, hidden = hideAmounts)}"
                                else formatEgp(0L, hidden = hideAmounts),
                            color = if (monthTotals.second > 0L) ExpenseRed else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp, fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            tr("Received", "المستلم", "Erhalten", "Reçu") + " +" + formatEgp(monthTotals.third, hidden = hideAmounts),
                            color = IncomeGreen, fontSize = 12.sp, fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            transactionSections.forEach { (sectionKey, sectionTxs) ->
                val sectionExpense = sectionTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
                item(key = "section_$sectionKey") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            when (sectionKey) {
                                "today" -> tr("Today", "اليوم", "Heute", "Aujourd'hui")
                                "yesterday" -> tr("Yesterday", "أمس", "Gestern", "Hier")
                                "lastweek" -> tr("Last week", "الأسبوع اللي فات", "Letzte Woche", "La semaine dernière")
                                else -> tr("Earlier", "قبل كدة", "Früher", "Plus tôt")
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (sectionExpense > 0L) {
                            Text(
                                if (hideAmounts) "••••" else "-${formatEgp(sectionExpense)}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ExpenseRed.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
                item(key = "section_card_$sectionKey") {
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column {
                            sectionTxs.forEachIndexed { index, tx ->
                                androidx.compose.runtime.key(tx.id) {
                                val acc = accounts.firstOrNull { it.id == tx.accountId }
                                val accLabel = acc?.let {
                                    if (it.last4.isNotBlank()) "${it.name} •••• ${it.last4}" else it.name
                                } ?: "Account"
                                val dismissState = rememberSwipeToDismissBoxState(
                                    confirmValueChange = { value ->
                                        if (value == SwipeToDismissBoxValue.EndToStart) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onDeleteTransaction(tx.id)
                                            scope.launch {
                                                val res = snackbarHostState.showSnackbar(
                                                    message = "Deleted ${tx.merchant}",
                                                    actionLabel = "Undo",
                                                    duration = SnackbarDuration.Short
                                                )
                                                if (res == SnackbarResult.ActionPerformed) {
                                                    onAddTransaction(tx.accountId, tx.type, tx.amount, tx.category, tx.merchant, tx.note, tx.toAccountId, tx.photoUri, tx.tripTag, System.currentTimeMillis())
                                                }
                                            }
                                            true
                                        } else {
                                            false
                                        }
                                    }
                                )
                                SwipeToDismissBox(
                                    state = dismissState,
                                    enableDismissFromStartToEnd = false,
                                    backgroundContent = {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(ExpenseRed),
                                            contentAlignment = Alignment.CenterEnd
                                        ) {
                                            Icon(
                                                Icons.Outlined.Delete,
                                                contentDescription = "Delete",
                                                tint = Color.White,
                                                modifier = Modifier.padding(end = 18.dp)
                                            )
                                        }
                                    }
                                ) {
                                    TransactionRow(tx, accLabel, hideAmounts, inCard = true, account = acc) { editingTx = tx }
                                }
                                if (index < sectionTxs.lastIndex) {
                                    Box(
                                        Modifier.fillMaxWidth().padding(start = 64.dp, end = 12.dp)
                                            .height(1.dp)
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                    )
                                }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier.align(Alignment.BottomCenter)
    )
    }

    if (showDateRangeDialog) {
        val pickerState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = startDateMillis,
            initialSelectedEndDateMillis = endDateMillis
        )
        DatePickerDialog(
            onDismissRequest = { showDateRangeDialog = false },
            confirmButton = {
                TextButton(onClick = {
                    startDateMillis = pickerState.selectedStartDateMillis
                    endDateMillis = pickerState.selectedEndDateMillis
                    showDateRangeDialog = false
                }) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showDateRangeDialog = false }) { Text("Cancel") }
            }
        ) {
            DateRangePicker(state = pickerState, modifier = Modifier.weight(1f))
        }
    }

    if (showTxDialog && accounts.isNotEmpty()) {
        AddTransactionDialog(
            accounts = accounts,
            customCategories = customCategories,
            initialType = dialogInitialType,
            initialAccountId = dialogPresetAccountId ?: accounts.first().id,
            onDismiss = { showTxDialog = false },
            onSave = { accId, type, amount, cat, merchant, note, toId, photoUri, tripTag, timestamp ->
                onAddTransaction(accId, type, amount, cat, merchant, note, toId, photoUri, tripTag, timestamp)
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                Toast.makeText(ctx, "Saved ✓", Toast.LENGTH_SHORT).show()
                showTxDialog = false
            }
        )
    }

    if (showAccountDialog) {
        AddEditAccountDialog(
            initial = null,
            presetLast4 = accountPresetLast4,
            atmToCashWallet = atmToCashWallet,
            onAtmToCashChange = onAtmToCashChange,
            autoInstapayFee = autoInstapayFee,
            onAutoInstapayFeeChange = onAutoInstapayFeeChange,
            onDismiss = { showAccountDialog = false },
            onSave = {
                onSaveAccount(it)
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                Toast.makeText(ctx, "Account saved ✓", Toast.LENGTH_SHORT).show()
                showAccountDialog = false
            }
        )
    }

    if (showAtmChoiceDialog) {
        AlertDialog(
            onDismissRequest = { showAtmChoiceDialog = false },
            title = { Text(tr("Cash withdrawals", "سحوبات الكاش", "Bargeldabhebungen", "Retraits")) },
            text = { Text(tr("Send future ATM withdrawals to your Cash wallet instead of counting them as spent right away?", "سحوبات الـATM الجاية تروح لمحفظة الكاش بدل ما تتحسب مصروف على طول؟", "Zukünftige Abhebungen ins Cash-Wallet?", "Envoyer les retraits vers le portefeuille espèces ?")) },
            confirmButton = {
                TextButton(onClick = { onAtmToCashChange(true); showAtmChoiceDialog = false }) {
                    Text(tr("Use Cash wallet", "استخدم محفظة الكاش", "Cash-Wallet nutzen", "Utiliser espèces"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAtmChoiceDialog = false }) {
                    Text(tr("Keep as spent", "خليه مصروف", "Als Ausgabe lassen", "Garder en dépense"))
                }
            }
        )
    }

    editingTx?.let { tx ->
        EditTransactionDialog(
            tx = tx,
            accounts = accounts,
            customCategories = customCategories,
            onDismiss = { editingTx = null },
            onSaveFull = { updated ->
                onUpdateTransactionFull(updated)
                if (askSaveMerchantRule && updated.category != tx.category && updated.merchant.isNotBlank()) {
                    onSaveMerchantRule(updated.merchant, updated.category)
                }
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                Toast.makeText(ctx, "Updated ✓", Toast.LENGTH_SHORT).show()
                editingTx = null
            },
            onMarkTransfer = {
                onMarkAsTransfer(tx.id)
                editingTx = null
            },
            onDelete = {
                onDeleteTransaction(tx.id)
                editingTx = null
            },
            onDuplicate = {
                onAddTransaction(tx.accountId, tx.type, tx.amount, tx.category, tx.merchant, tx.note, tx.toAccountId, tx.photoUri, tx.tripTag, System.currentTimeMillis())
                Toast.makeText(ctx, "Duplicated ✓", Toast.LENGTH_SHORT).show()
                editingTx = null
            }
        )
    }

    scannedDraft?.let { draft ->
        var amountText by remember(draft) { mutableStateOf(draft.amount?.toMoneyInputText() ?: "") }
        var merchantText by remember(draft) { mutableStateOf(draft.merchant) }
        val targetAcc = activeAccount ?: accounts.firstOrNull()
        AlertDialog(
            onDismissRequest = { scannedDraft = null },
            title = { Text("Receipt Scanned (OCR)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = merchantText,
                        onValueChange = { merchantText = it },
                        label = { Text("Merchant") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("Total (EGP)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    Text(
                        "Verify the detected total before saving.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = parseMoneyToPiasters(amountText) ?: return@Button
                    val acc = targetAcc ?: return@Button
                    if (amt > 0L) {
                        onAddTransaction(acc.id, TransactionType.EXPENSE, amt, "Shopping", merchantText, "Scanned receipt", null, "", "", System.currentTimeMillis())
                    }
                    scannedDraft = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { scannedDraft = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun CleanActionCell(label: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun ActionDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(36.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant)
    )
}

@Composable
private fun QuickActionButton(label: String, icon: ImageVector, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.2f))
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = Color.White)
        }
        Spacer(Modifier.height(6.dp))
        Text(label, color = Color.White, fontSize = 12.sp)
    }
}

@Composable
internal fun TransactionRow(
    tx: TransactionEntity,
    accountName: String,
    hideAmounts: Boolean = false,
    inCard: Boolean = false,
    account: AccountEntity? = null,
    onClick: () -> Unit
) {
    val (color, prefix) = when (tx.type) {
        TransactionType.EXPENSE -> ExpenseRed to "-"
        TransactionType.INCOME -> IncomeGreen to "+"
        TransactionType.TRANSFER -> BrandTeal to ""
        TransactionType.ADJUSTMENT -> Color(0xFFD97706) to if (tx.amount >= 0) "+" else "-"
    }
    val rowContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryIconBadge(tx.category)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(tx.merchant, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    tx.category,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(top = 1.dp)
                ) {
                    if (account != null) {
                        BankLogoBadge(
                            bankKey = account.bankKey,
                            shortName = EgyptianPresets.banks.firstOrNull { it.key == account.bankKey }?.shortName ?: account.name.take(2),
                            colorHex = account.colorHex,
                            sizeDp = 16
                        )
                    }
                    Text(
                        accountName,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (tx.tripTag.isNotBlank() || tx.photoUri.isNotBlank()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        if (tx.tripTag.isNotBlank()) {
                            Text(
                                "Trip: ${tx.tripTag}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (tx.photoUri.isNotBlank()) {
                            Icon(
                                Icons.Outlined.PhotoCamera,
                                contentDescription = "Has photo",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    if (hideAmounts) "EGP ••••" else "$prefix${formatEgp(kotlin.math.abs(tx.amount))}",
                    color = color,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Text(
                    formatShortDate(tx.timestamp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp
                )
            }
        }
    }
    if (inCard) {
        rowContent()
    } else {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 1.dp
        ) {
            rowContent()
        }
    }
}

@Composable
fun AccountsScreen(
    accounts: List<AccountEntity>,
    transactions: List<TransactionEntity> = emptyList(),
    defaultAccountId: Long = -1L,
    atmToCashWallet: Boolean = false,
    onAtmToCashChange: (Boolean) -> Unit = {},
    autoInstapayFee: Boolean = false,
    onAutoInstapayFeeChange: (Boolean) -> Unit = {},
    onSetDefault: (Long) -> Unit = {},
    onBack: () -> Unit,
    onSaveAccount: (AccountEntity) -> Unit,
    onDeleteAccount: (AccountEntity) -> Unit,
    onMoveTransactionsAndDelete: (AccountEntity, AccountEntity) -> Unit = { _, _ -> },
    onReconcileAccount: (Long) -> Unit = {},
    onMoveAccount: (Long, Int) -> Unit = { _, _ -> },
    onOpenAccountDetail: (Long) -> Unit = {}
) {
    var editing by remember { mutableStateOf<AccountEntity?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<AccountEntity?>(null) }
    var arranging by remember { mutableStateOf(false) }
    val accCtx = LocalContext.current
    val accHaptic = LocalHapticFeedback.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
            }
            Text(
                "Accounts",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = { arranging = !arranging }) {
                Text(if (arranging) tr("Done", "تم", "Fertig", "Terminé") else tr("Arrange", "ترتيب", "Sortieren", "Organiser"))
            }
            Button(onClick = { showAdd = true }, modifier = Modifier.padding(end = 8.dp)) {
                Text("Add")
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val grouped = if (arranging) {
                listOf(null to accounts)
            } else {
                AccountType.entries
                    .map { t -> t to accounts.filter { it.type == t } }
                    .filter { it.second.isNotEmpty() }
                    .map { (t, list) -> t as AccountType? to list }
            }

            grouped.forEach { (groupType, groupAccounts) ->
                if (groupType != null) item(key = "hdr_${groupType.name}") {
                    Text(
                        groupType.label.uppercase(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                    )
                }
                items(groupAccounts, key = { it.id }) { account ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { if (!arranging) onOpenAccountDetail(account.id) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                BankLogoBadge(
                                    bankKey = account.bankKey,
                                    shortName = EgyptianPresets.banks.firstOrNull { it.key == account.bankKey }?.shortName ?: account.name.take(2),
                                    colorHex = account.colorHex,
                                    sizeDp = 40
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(account.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                    Text(
                                        buildString {
                                            if (account.id == defaultAccountId) append("Main Account • ")
                                            append(account.type.label)
                                            if (account.last4.isNotBlank()) append(" •••• ${account.last4}")
                                        },
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 12.sp
                                    )
                                }
                                if (arranging) {
                                    val index = accounts.indexOf(account)
                                    IconButton(onClick = { onMoveAccount(account.id, -1) }, enabled = index > 0) {
                                        Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move up")
                                    }
                                    IconButton(onClick = { onMoveAccount(account.id, 1) }, enabled = index < accounts.lastIndex) {
                                        Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move down")
                                    }
                                }
                                IconButton(onClick = { onSetDefault(account.id) }) {
                                    val isDef = account.id == defaultAccountId
                                    Icon(
                                        if (isDef) Icons.Outlined.Star else Icons.Outlined.StarOutline,
                                        contentDescription = "Set default",
                                        tint = if (isDef) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { editing = account }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit")
                                }
                                IconButton(onClick = { deleting = account }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete")
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(formatEgp(account.balance), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            val reported = account.lastReportedBalance
                            if (reported != null && kotlin.math.abs(reported - account.balance) > 100L) {
                                val diff = reported - account.balance
                                Spacer(Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFD97706).copy(alpha = 0.14f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            tr(
                                                "Recorded ${formatEgp(account.balance, showDecimals = false)}, bank said ${formatEgp(reported, showDecimals = false)} on ${formatShortDate(account.lastReportedAt)}. ${formatEgp(kotlin.math.abs(diff), showDecimals = false)} unaccounted.",
                                                "المسجل ${formatEgp(account.balance, showDecimals = false)}، البنك قال ${formatEgp(reported, showDecimals = false)} في ${formatShortDate(account.lastReportedAt)}. فرق ${formatEgp(kotlin.math.abs(diff), showDecimals = false)}.",
                                                "Erfasst ${formatEgp(account.balance, showDecimals = false)}, Bank meldete ${formatEgp(reported, showDecimals = false)}. Differenz ${formatEgp(kotlin.math.abs(diff), showDecimals = false)}.",
                                                "Enregistré ${formatEgp(account.balance, showDecimals = false)}, banque ${formatEgp(reported, showDecimals = false)}. Écart ${formatEgp(kotlin.math.abs(diff), showDecimals = false)}."
                                            ),
                                            fontSize = 11.sp,
                                            color = Color(0xFFD97706),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        TextButton(
                                            onClick = { onReconcileAccount(account.id) },
                                            contentPadding = PaddingValues(0.dp)
                                        ) {
                                            Text(
                                                tr("Accept bank figure (add Adjustment)", "اعتماد رصيد البنك (إضافة تسوية)", "Bankbetrag übernehmen", "Accepter le solde bancaire"),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                            if (account.type == AccountType.CREDIT_CARD && account.creditLimit > 0) {
                                val ratio = (account.creditSpent.toDouble() / account.creditLimit.toDouble()).toFloat().coerceIn(0f, 1f)
                                Spacer(Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Spent ${formatEgp(account.creditSpent)} • Available ${formatEgp(account.creditAvailable)} of ${formatEgp(account.creditLimit)}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd || editing != null) {
        AddEditAccountDialog(
            initial = editing,
            atmToCashWallet = atmToCashWallet,
            onAtmToCashChange = onAtmToCashChange,
            autoInstapayFee = autoInstapayFee,
            onAutoInstapayFeeChange = onAutoInstapayFeeChange,
            onDismiss = {
                showAdd = false
                editing = null
            },
            onSave = {
                onSaveAccount(it)
                accHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
                Toast.makeText(accCtx, "Account saved ✓", Toast.LENGTH_SHORT).show()
                showAdd = false
                editing = null
            }
        )
    }

    deleting?.let { account ->
        val affected = transactions.count { it.accountId == account.id || it.toAccountId == account.id }
        val others = accounts.filter { it.id != account.id }
        var moveToId by remember(account.id) { mutableStateOf<Long?>(null) }
        val moveTarget = others.firstOrNull { it.id == moveToId }
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(tr("Delete ${account.name}?", "حذف ${account.name}؟", "${account.name} löschen?", "Supprimer ${account.name} ?")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        tr(
                            if (affected == 1) "1 transaction is recorded on this account and will be deleted with it. This cannot be undone."
                            else "$affected transactions are recorded on this account and will be deleted with it. This cannot be undone.",
                            if (affected == 1) "هناك معاملة واحدة مسجلة على هذا الحساب وسيتم حذفها معه. لا يمكن التراجع عن ذلك."
                            else "هناك $affected معاملة مسجلة على هذا الحساب وسيتم حذفها معه. لا يمكن التراجع عن ذلك.",
                            if (affected == 1) "1 Buchung gehört zu diesem Konto und wird mitgelöscht. Das kann nicht rückgängig gemacht werden."
                            else "$affected Buchungen gehören zu diesem Konto und werden mitgelöscht. Das kann nicht rückgängig gemacht werden.",
                            if (affected == 1) "1 transaction est enregistrée sur ce compte et sera supprimée avec lui. Cette action est irréversible."
                            else "$affected transactions sont enregistrées sur ce compte et seront supprimées avec lui. Cette action est irréversible."
                        )
                    )
                    if (affected > 0 && others.isNotEmpty()) {
                        Text(tr("Keep the history instead:", "يمكنك الاحتفاظ بالسجل بدلاً من ذلك:", "Verlauf stattdessen behalten:", "Conserver l'historique :"))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                FilterChip(
                                    selected = moveToId == null,
                                    onClick = { moveToId = null },
                                    label = { Text(tr("Delete them", "حذفها", "Löschen", "Les supprimer")) }
                                )
                            }
                            items(others) { other ->
                                FilterChip(
                                    selected = moveToId == other.id,
                                    onClick = { moveToId = other.id },
                                    label = { Text(tr("Move to ${other.name}", "نقل إلى ${other.name}", "Nach ${other.name}", "Vers ${other.name}")) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (moveTarget != null) onMoveTransactionsAndDelete(account, moveTarget) else onDeleteAccount(account)
                    accHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    deleting = null
                }) {
                    Text(
                        if (moveTarget != null) tr("Move & delete", "نقل وحذف", "Verschieben & löschen", "Déplacer et supprimer")
                        else tr("Delete", "حذف", "Löschen", "Supprimer"),
                        color = ExpenseRed
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text(tr("Cancel", "إلغاء", "Abbrechen", "Annuler")) }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AddTransactionDialog(
    accounts: List<AccountEntity>,
    customCategories: com.masarifi.app.domain.CustomCategoriesState = com.masarifi.app.domain.CustomCategoriesState(),
    initialType: TransactionType,
    initialAccountId: Long,
    onDismiss: () -> Unit,
    onSave: (Long, TransactionType, Long, String, String, String, Long?, String, String, Long) -> Unit
) {
    val ctx = LocalContext.current
    var type by remember { mutableStateOf(initialType) }
    var accountId by remember { mutableStateOf(initialAccountId) }
    var toAccountId by remember { mutableStateOf(accounts.firstOrNull { it.id != initialAccountId }?.id) }
    var amountText by remember { mutableStateOf("") }
    var merchant by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var tripTag by remember { mutableStateOf("") }
    var photoPath by remember { mutableStateOf("") }
    var dateMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var expandedSection by remember { mutableStateOf("") }
    val categories = if (type == TransactionType.INCOME) com.masarifi.app.domain.mergedIncomeCategories(customCategories) else com.masarifi.app.domain.mergedExpenseCategories(customCategories)
    var category by remember(type) { mutableStateOf(categories.first()) }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) photoPath = saveTxPhotoCopy(ctx, uri) ?: ""
    }
    val amountColor = when (type) {
        TransactionType.EXPENSE -> ExpenseRed
        TransactionType.INCOME -> IncomeGreen
        else -> BrandTeal
    }
    val selectedAccount = accounts.firstOrNull { it.id == accountId }
    val selectedToAccount = accounts.firstOrNull { it.id == toAccountId }

    @Composable
    fun selectorRow(label: String, value: String, section: String, leading: @Composable () -> Unit) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Card(
            modifier = Modifier.fillMaxWidth().clickable { expandedSection = if (expandedSection == section) "" else section },
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                leading()
                Spacer(Modifier.width(10.dp))
                Text(value, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text("›", fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }


    @Composable
    fun accountList(list: List<AccountEntity>, selectedId: Long?, onPick: (Long) -> Unit) {
        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column {
                list.forEachIndexed { index, acc ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onPick(acc.id) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Wallet, contentDescription = null, tint = BrandTeal, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(if (acc.last4.isNotBlank()) "${acc.name} •••• ${acc.last4}" else acc.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text(acc.type.name.lowercase().replace('_', ' '), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (acc.id == selectedId) Text("✓", fontSize = 20.sp, color = BrandTeal, fontWeight = FontWeight.Bold)
                    }
                    if (index < list.lastIndex) Box(Modifier.fillMaxWidth().padding(start = 54.dp).height(1.dp).background(MaterialTheme.colorScheme.surfaceVariant))
                }
            }
        }
    }

    FullScreenFormDialog(
        title = "New Transaction",
        confirmLabel = "Save Transaction",
        onDismiss = onDismiss,
        onConfirm = {
            val amount = parseMoneyToPiasters(amountText) ?: return@FullScreenFormDialog
            if (amount <= 0L) return@FullScreenFormDialog
            onSave(accountId, type, amount, category, merchant, note, if (type == TransactionType.TRANSFER) toAccountId else null, photoPath, tripTag, dateMillis)
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(TransactionType.EXPENSE, TransactionType.INCOME, TransactionType.TRANSFER).forEach { t ->
                val selected = type == t
                Box(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(11.dp))
                        .background(if (selected) BrandTeal else Color.Transparent)
                        .clickable { type = t; expandedSection = "" }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        t.name.lowercase().replaceFirstChar { it.uppercase() },
                        fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("EGP", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.width(10.dp))
            Box(contentAlignment = Alignment.Center) {
                if (amountText.isEmpty()) {
                    Text("0", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                }
                BasicTextField(
                    value = amountText,
                    onValueChange = { v -> amountText = v.filter { it.isDigit() || it == '.' } },
                    textStyle = TextStyle(fontSize = 40.sp, fontWeight = FontWeight.Bold, color = amountColor, textAlign = TextAlign.Center),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.width(180.dp)
                )
            }
        }
        if (type == TransactionType.TRANSFER) {
            selectorRow("FROM ACCOUNT", selectedAccount?.let { if (it.last4.isNotBlank()) "${it.name} ••••${it.last4}" else it.name } ?: "Select source account", "from") {
                Icon(Icons.Outlined.ArrowUpward, contentDescription = null, tint = BrandTeal)
            }
            if (expandedSection == "from") {
                accountList(accounts, accountId) { accountId = it; expandedSection = "" }
            }
            selectorRow("TO ACCOUNT", selectedToAccount?.let { if (it.last4.isNotBlank()) "${it.name} ••••${it.last4}" else it.name } ?: "Select destination account", "to") {
                Icon(Icons.Outlined.ArrowDownward, contentDescription = null, tint = BrandTeal)
            }
            if (expandedSection == "to") {
                accountList(accounts.filter { it.id != accountId }, toAccountId) { toAccountId = it; expandedSection = "" }
            }
        } else {
            selectorRow("CATEGORY", category, "category") { CategoryIconBadge(category, sizeDp = 36) }
            if (expandedSection == "category") {
                var catSearch by remember { mutableStateOf("") }
                OutlinedTextField(
                    value = catSearch, onValueChange = { catSearch = it },
                    label = { Text("Search categories...") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                val groups: Map<String, List<String>> = if (type == TransactionType.INCOME)
                    mapOf("Income" to categories) else com.masarifi.app.domain.mergedCategoryGroups(customCategories)
                groups.forEach { (group, catsInGroup) ->
                    val visible = catsInGroup.filter { catSearch.isBlank() || it.contains(catSearch, ignoreCase = true) }
                    if (visible.isNotEmpty()) {
                        Text(group.uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column {
                                visible.forEachIndexed { index, c ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clickable { category = c; expandedSection = "" }
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CategoryIconBadge(c, sizeDp = 36, emoji = customCategories.emojiFor(c))
                                        Spacer(Modifier.width(12.dp))
                                        Text(c, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                        if (c == category) Text("✓", fontSize = 20.sp, color = BrandTeal, fontWeight = FontWeight.Bold)
                                    }
                                    if (index < visible.lastIndex) Box(Modifier.fillMaxWidth().padding(start = 62.dp).height(1.dp).background(MaterialTheme.colorScheme.surfaceVariant))
                                }
                            }
                        }
                    }
                }
            }
            selectorRow("ACCOUNT", selectedAccount?.let { if (it.last4.isNotBlank()) "${it.name} ••••${it.last4}" else it.name } ?: "Select account", "account") {
                Icon(Icons.Outlined.Wallet, contentDescription = null, tint = BrandTeal)
            }
            if (expandedSection == "account") {
                accountList(accounts, accountId) { accountId = it; expandedSection = "" }
            }
            OutlinedTextField(
                value = merchant, onValueChange = { merchant = it },
                label = { Text(if (type == TransactionType.INCOME) "What did you earn from?" else "What did you spend on?") },
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
        }
        OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        selectorRow("DATE", SimpleDateFormat("MMMM d, yyyy", Locale.ENGLISH).format(Date(dateMillis)), "date") {
            Icon(Icons.Outlined.DateRange, contentDescription = null, tint = BrandTeal)
        }
        if (expandedSection == "date") {
            OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth()) { Text("Pick date") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (photoPath.isBlank()) "Attach Photo" else "Change Photo")
            }
            if (photoPath.isNotBlank()) TextButton(onClick = { photoPath = "" }) { Text("Remove", color = ExpenseRed) }
        }
        if (photoPath.isNotBlank()) TxPhotoPreview(photoPath)
        OutlinedTextField(value = tripTag, onValueChange = { tripTag = it }, label = { Text("Trip tag (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    }
    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = dateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { dateMillis = it + 12 * 60 * 60 * 1000L }
                    showDatePicker = false; expandedSection = ""
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = pickerState) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditTransactionDialog(
    tx: TransactionEntity,
    accounts: List<AccountEntity>,
    customCategories: com.masarifi.app.domain.CustomCategoriesState = com.masarifi.app.domain.CustomCategoriesState(),
    onDismiss: () -> Unit,
    onSaveFull: (TransactionEntity) -> Unit,
    onMarkTransfer: () -> Unit,
    onDelete: () -> Unit,
    onDuplicate: (() -> Unit)? = null
) {
    val ctx = LocalContext.current
    var type by remember(tx.id) { mutableStateOf(tx.type) }
    var accountId by remember(tx.id) { mutableStateOf(tx.accountId) }
    var toAccountId by remember(tx.id) {
        mutableStateOf(tx.toAccountId ?: accounts.firstOrNull { it.id != tx.accountId }?.id)
    }
    var amountText by remember(tx.id) { mutableStateOf(kotlin.math.abs(tx.amount).toMoneyInputText()) }
    var merchant by remember(tx.id) { mutableStateOf(tx.merchant) }
    var category by remember(tx.id) { mutableStateOf(tx.category) }
    var note by remember(tx.id) { mutableStateOf(tx.note) }
    var tripTag by remember(tx.id) { mutableStateOf(tx.tripTag) }
    var photoPath by remember(tx.id) { mutableStateOf(tx.photoUri) }
    var dateMillis by remember(tx.id) { mutableStateOf(tx.timestamp) }
    var showDatePicker by remember { mutableStateOf(false) }
    var expandedSection by remember { mutableStateOf("") }
    val categories = if (type == TransactionType.INCOME) com.masarifi.app.domain.mergedIncomeCategories(customCategories) else com.masarifi.app.domain.mergedExpenseCategories(customCategories)
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) photoPath = saveTxPhotoCopy(ctx, uri) ?: photoPath
    }
    val amountColor = when (type) {
        TransactionType.EXPENSE -> ExpenseRed
        TransactionType.INCOME -> IncomeGreen
        else -> BrandTeal
    }
    val selectedAccount = accounts.firstOrNull { it.id == accountId }
    val selectedToAccount = accounts.firstOrNull { it.id == toAccountId }

    @Composable
    fun selectorRow(label: String, value: String, section: String, leading: @Composable () -> Unit) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Card(
            modifier = Modifier.fillMaxWidth().clickable { expandedSection = if (expandedSection == section) "" else section },
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                leading()
                Spacer(Modifier.width(10.dp))
                Text(value, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text("›", fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    @Composable
    fun accountList(list: List<AccountEntity>, selectedId: Long?, onPick: (Long) -> Unit) {
        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column {
                list.forEachIndexed { index, acc ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onPick(acc.id) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Wallet, contentDescription = null, tint = BrandTeal, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(if (acc.last4.isNotBlank()) "${acc.name} •••• ${acc.last4}" else acc.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text(acc.type.name.lowercase().replace('_', ' '), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (acc.id == selectedId) Text("✓", fontSize = 20.sp, color = BrandTeal, fontWeight = FontWeight.Bold)
                    }
                    if (index < list.lastIndex) Box(Modifier.fillMaxWidth().padding(start = 54.dp).height(1.dp).background(MaterialTheme.colorScheme.surfaceVariant))
                }
            }
        }
    }

    FullScreenFormDialog(
        title = when (type) {
            TransactionType.INCOME -> "Edit Income"
            TransactionType.TRANSFER -> "Edit Transfer"
            else -> "Edit Expense"
        },
        confirmLabel = "Save Changes",
        onDismiss = onDismiss,
        onConfirm = {
            val amount = parseMoneyToPiasters(amountText) ?: return@FullScreenFormDialog
            if (amount <= 0L) return@FullScreenFormDialog
            onSaveFull(
                tx.copy(
                    type = type,
                    amount = amount,
                    accountId = accountId,
                    toAccountId = if (type == TransactionType.TRANSFER) toAccountId else null,
                    category = if (type == TransactionType.TRANSFER) "Transfer" else category,
                    merchant = merchant.ifBlank { category },
                    note = note,
                    tripTag = tripTag.trim(),
                    photoUri = photoPath,
                    timestamp = dateMillis
                )
            )
        },
        secondaryAction = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (onDuplicate != null) {
                    TextButton(onClick = onDuplicate, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Duplicate Transaction", "تكرار المعاملة", "Transaktion duplizieren", "Dupliquer la transaction"))
                    }
                }
                TextButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Delete, contentDescription = null, tint = ExpenseRed, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("Delete Transaction", "حذف المعاملة", "Transaktion löschen", "Supprimer la transaction"), color = ExpenseRed)
                }
            }
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(TransactionType.EXPENSE, TransactionType.INCOME, TransactionType.TRANSFER).forEach { t ->
                val selected = type == t
                Box(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(11.dp))
                        .background(if (selected) BrandTeal else Color.Transparent)
                        .clickable {
                            type = t
                            expandedSection = ""
                            val cats = if (t == TransactionType.INCOME) EgyptianPresets.incomeCategories else EgyptianPresets.expenseCategories
                            if (category !in cats) category = cats.first()
                        }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        t.name.lowercase().replaceFirstChar { it.uppercase() },
                        fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("EGP", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.width(10.dp))
            Box(contentAlignment = Alignment.Center) {
                if (amountText.isEmpty()) {
                    Text("0", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                }
                BasicTextField(
                    value = amountText,
                    onValueChange = { v -> amountText = v.filter { it.isDigit() || it == '.' } },
                    textStyle = TextStyle(fontSize = 40.sp, fontWeight = FontWeight.Bold, color = amountColor, textAlign = TextAlign.Center),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.width(180.dp)
                )
            }
        }
        if (type == TransactionType.TRANSFER) {
            selectorRow("FROM ACCOUNT", selectedAccount?.let { if (it.last4.isNotBlank()) "${it.name} ••••${it.last4}" else it.name } ?: "Select source account", "from") {
                Icon(Icons.Outlined.ArrowUpward, contentDescription = null, tint = BrandTeal)
            }
            if (expandedSection == "from") {
                accountList(accounts, accountId) { accountId = it; expandedSection = "" }
            }
            selectorRow("TO ACCOUNT", selectedToAccount?.let { if (it.last4.isNotBlank()) "${it.name} ••••${it.last4}" else it.name } ?: "Select destination account", "to") {
                Icon(Icons.Outlined.ArrowDownward, contentDescription = null, tint = BrandTeal)
            }
            if (expandedSection == "to") {
                accountList(accounts.filter { it.id != accountId }, toAccountId) { toAccountId = it; expandedSection = "" }
            }
        } else {
            selectorRow("CATEGORY", category, "category") { CategoryIconBadge(category, sizeDp = 36) }
            if (expandedSection == "category") {
                var catSearch by remember { mutableStateOf("") }
                OutlinedTextField(
                    value = catSearch, onValueChange = { catSearch = it },
                    label = { Text("Search categories...") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                val groups: Map<String, List<String>> = if (type == TransactionType.INCOME)
                    mapOf("Income" to categories) else com.masarifi.app.domain.mergedCategoryGroups(customCategories)
                groups.forEach { (group, catsInGroup) ->
                    val visible = catsInGroup.filter { catSearch.isBlank() || it.contains(catSearch, ignoreCase = true) }
                    if (visible.isNotEmpty()) {
                        Text(group.uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column {
                                visible.forEachIndexed { index, c ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clickable { category = c; expandedSection = "" }
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CategoryIconBadge(c, sizeDp = 36, emoji = customCategories.emojiFor(c))
                                        Spacer(Modifier.width(12.dp))
                                        Text(c, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                        if (c == category) Text("✓", fontSize = 20.sp, color = BrandTeal, fontWeight = FontWeight.Bold)
                                    }
                                    if (index < visible.lastIndex) Box(Modifier.fillMaxWidth().padding(start = 62.dp).height(1.dp).background(MaterialTheme.colorScheme.surfaceVariant))
                                }
                            }
                        }
                    }
                }
            }
            selectorRow("ACCOUNT", selectedAccount?.let { if (it.last4.isNotBlank()) "${it.name} ••••${it.last4}" else it.name } ?: "Select account", "account") {
                Icon(Icons.Outlined.Wallet, contentDescription = null, tint = BrandTeal)
            }
            if (expandedSection == "account") {
                accountList(accounts, accountId) { accountId = it; expandedSection = "" }
            }
        }
        OutlinedTextField(
            value = merchant, onValueChange = { merchant = it },
            label = { Text("Description") }, singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        selectorRow("DATE", SimpleDateFormat("MMMM d, yyyy", Locale.ENGLISH).format(Date(dateMillis)), "date") {
            Icon(Icons.Outlined.DateRange, contentDescription = null, tint = BrandTeal)
        }
        if (expandedSection == "date") {
            OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth()) { Text("Pick date") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(
                onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (photoPath.isBlank()) "Attach Photo" else "Change Photo")
            }
            if (photoPath.isNotBlank()) {
                TextButton(onClick = { photoPath = "" }) { Text("Remove", color = ExpenseRed) }
            }
        }
        if (photoPath.isNotBlank()) TxPhotoPreview(photoPath)
        OutlinedTextField(value = tripTag, onValueChange = { tripTag = it }, label = { Text("Trip tag (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        if (tx.type != TransactionType.TRANSFER && type != TransactionType.TRANSFER) {
            OutlinedButton(onClick = onMarkTransfer, modifier = Modifier.fillMaxWidth()) {
                Text("Mark as Internal Transfer")
            }
        }
        if (tx.rawMessage.isNotBlank()) {
            Text(
                "Source (${tx.source.name}): ${tx.rawMessage}",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = dateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { dateMillis = it + 12 * 60 * 60 * 1000L }
                    showDatePicker = false; expandedSection = ""
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = pickerState) }
    }
}

@Composable
private fun TxPhotoPreview(path: String) {
    val bmp = remember(path) {
        runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
    }
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = "Transaction photo",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clip(RoundedCornerShape(12.dp))
        )
    }
}

private fun saveTxPhotoCopy(context: android.content.Context, uri: Uri): String? = runCatching {
    val dir = File(context.filesDir, "tx_photos").apply { mkdirs() }
    val dest = File(dir, "tx_${System.currentTimeMillis()}.jpg")
    context.contentResolver.openInputStream(uri)?.use { input ->
        dest.outputStream().use { output -> input.copyTo(output) }
    } ?: return null
    dest.absolutePath
}.getOrNull()

internal fun dayStartMillis(ts: Long): Long {
    val cal = Calendar.getInstance()
    cal.timeInMillis = ts
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

internal fun formatTimelineDay(dayStartMs: Long, lang: AppLanguage = AppLanguage.EN): String {
    val today = dayStartMillis(System.currentTimeMillis())
    val yesterday = today - 86_400_000L
    return when (dayStartMs) {
        today -> when (lang) {
            AppLanguage.AR -> "اليوم"
            AppLanguage.DE -> "Heute"
            AppLanguage.FR -> "Aujourd'hui"
            AppLanguage.EN -> "Today"
        }
        yesterday -> when (lang) {
            AppLanguage.AR -> "أمس"
            AppLanguage.DE -> "Gestern"
            AppLanguage.FR -> "Hier"
            AppLanguage.EN -> "Yesterday"
        }
        else -> SimpleDateFormat("EEE, dd MMM yyyy", Locale(lang.code)).format(Date(dayStartMs))
    }
}

internal fun accountIcon(type: AccountType): ImageVector = when (type) {
    AccountType.BANK -> Icons.Outlined.AccountBalance
    AccountType.CREDIT_CARD -> Icons.Outlined.CreditCard
    AccountType.MOBILE_WALLET -> Icons.Outlined.Wallet
    AccountType.PREPAID -> Icons.Outlined.CreditCard
    AccountType.CASH -> Icons.Outlined.Payments
    AccountType.GOLD, AccountType.SILVER, AccountType.INVESTMENT, AccountType.CERTIFICATE -> Icons.Outlined.AccountBalance
}


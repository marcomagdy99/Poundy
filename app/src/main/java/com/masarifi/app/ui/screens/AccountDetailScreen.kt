package com.masarifi.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.masarifi.app.data.model.AccountEntity
import com.masarifi.app.data.model.AccountType
import com.masarifi.app.data.model.EgyptianPresets
import com.masarifi.app.data.model.TransactionEntity
import com.masarifi.app.data.model.TransactionType
import com.masarifi.app.ui.ExpenseRed
import com.masarifi.app.ui.IncomeGreen
import com.masarifi.app.ui.LocalAppLanguage
import com.masarifi.app.ui.formatEgp
import com.masarifi.app.ui.formatMonthYear
import com.masarifi.app.ui.tr
import java.util.Calendar

@Composable
fun AccountDetailScreen(
    account: AccountEntity,
    accounts: List<AccountEntity>,
    transactions: List<TransactionEntity>,
    hideAmounts: Boolean = false,
    customCategories: com.masarifi.app.domain.CustomCategoriesState = com.masarifi.app.domain.CustomCategoriesState(),
    atmToCashWallet: Boolean = false,
    onAtmToCashChange: (Boolean) -> Unit = {},
    autoInstapayFee: Boolean = false,
    onAutoInstapayFeeChange: (Boolean) -> Unit = {},
    onBack: () -> Unit,
    onSaveAccount: (AccountEntity) -> Unit,
    onAddTransaction: (Long, TransactionType, Long, String, String, String, Long?, String, String, Long) -> Unit,
    onUpdateTransactionFull: (TransactionEntity) -> Unit = {},
    onMarkAsTransfer: (Long) -> Unit = {},
    onDeleteTransaction: (Long) -> Unit = {}
) {
    var editingAccount by remember { mutableStateOf(false) }
    var showAddTx by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<TransactionEntity?>(null) }
    var monthOffset by remember(account.id) { mutableStateOf(0) }

    val monthCal = remember(monthOffset) {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            add(Calendar.MONTH, monthOffset)
        }
    }
    val monthStart = monthCal.timeInMillis
    val monthEnd = remember(monthOffset) {
        (monthCal.clone() as Calendar).apply { add(Calendar.MONTH, 1) }.timeInMillis
    }
    val accountTxs = remember(transactions, account.id, monthStart, monthEnd) {
        transactions.filter {
            (it.accountId == account.id || it.toAccountId == account.id) &&
                it.timestamp in monthStart until monthEnd
        }
    }
    val spent = accountTxs.filter { it.accountId == account.id && it.type == TransactionType.EXPENSE }.sumOf { it.amount }
    val received = accountTxs.filter {
        (it.accountId == account.id && it.type == TransactionType.INCOME) ||
            (it.toAccountId == account.id && it.type == TransactionType.TRANSFER)
    }.sumOf { it.amount }
    val grouped = remember(accountTxs) { accountTxs.groupBy { dayStartMillis(it.timestamp) } }
    val isCredit = account.type == AccountType.CREDIT_CARD

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
            }
            BankLogoBadge(
                bankKey = account.bankKey,
                shortName = EgyptianPresets.banks.firstOrNull { it.key == account.bankKey }?.shortName ?: account.name.take(2),
                colorHex = account.colorHex,
                sizeDp = 36
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (account.last4.isNotBlank()) "${account.name} •••• ${account.last4}" else account.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(account.type.label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
            TextButton(onClick = { editingAccount = true }) {
                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(tr("Edit", "تعديل", "Bearbeiten", "Modifier"))
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (isCredit) {
                            Text(
                                tr("Total you owe", "إجمالي اللي عليك", "Gesamt offen", "Total dû"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp
                            )
                            Text(
                                if (account.creditSpent > 0L) "-${formatEgp(account.creditSpent, hidden = hideAmounts)}"
                                else formatEgp(0L, hidden = hideAmounts),
                                color = if (account.creditSpent > 0L) ExpenseRed else MaterialTheme.colorScheme.onSurface,
                                fontSize = 32.sp, fontWeight = FontWeight.Bold
                            )
                            if (account.creditLimit > 0L) {
                                Text(
                                    tr("Available", "المتاح", "Verfügbar", "Disponible") +
                                        " ${formatEgp(account.creditAvailable, hidden = hideAmounts)} " +
                                        tr("of", "من", "von", "sur") + " ${formatEgp(account.creditLimit, hidden = hideAmounts)}",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp
                                )
                                LinearProgressIndicator(
                                    progress = { (account.creditSpent.toFloat() / account.creditLimit.toFloat()).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                    color = ExpenseRed
                                )
                            } else {
                                Text(
                                    tr("Available", "المتاح", "Verfügbar", "Disponible") +
                                        " ${formatEgp(account.balance, hidden = hideAmounts)}",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp
                                )
                                OutlinedButton(onClick = { editingAccount = true }) {
                                    Text(
                                        tr("Set credit limit", "حدد حد الكارت", "Limit festlegen", "Définir la limite"),
                                        color = ExpenseRed, fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        } else {
                            Text(
                                tr("Balance", "الرصيد", "Saldo", "Solde"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp
                            )
                            Text(
                                formatEgp(account.balance, hidden = hideAmounts),
                                color = if (account.balance < 0L) ExpenseRed else MaterialTheme.colorScheme.onSurface,
                                fontSize = 32.sp, fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            item {
                Button(onClick = { showAddTx = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("Add a transaction", "إضافة معاملة", "Buchung hinzufügen", "Ajouter une transaction"))
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        tr("Transactions", "المعاملات", "Buchungen", "Transactions"),
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { monthOffset-- }) { Text("‹", fontSize = 20.sp) }
                        Text(formatMonthYear(monthStart), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        TextButton(onClick = { if (monthOffset < 0) monthOffset++ }, enabled = monthOffset < 0) {
                            Text("›", fontSize = 20.sp)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        tr("Spent", "المصروف", "Ausgegeben", "Dépensé") + " " +
                            if (spent > 0L) "-${formatEgp(spent, hidden = hideAmounts)}" else formatEgp(0L, hidden = hideAmounts),
                        color = if (spent > 0L) ExpenseRed else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold, fontSize = 13.sp
                    )
                    Text(
                        tr("Received", "المستلم", "Erhalten", "Reçu") + " +" + formatEgp(received, hidden = hideAmounts),
                        color = IncomeGreen, fontWeight = FontWeight.SemiBold, fontSize = 13.sp
                    )
                }
            }

            if (accountTxs.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Text(
                            tr(
                                "No transactions on this account this month.",
                                "لا توجد معاملات على هذا الحساب هذا الشهر.",
                                "Keine Buchungen auf diesem Konto in diesem Monat.",
                                "Aucune transaction sur ce compte ce mois-ci."
                            ),
                            modifier = Modifier.padding(18.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                grouped.forEach { (dayMs, dayTxs) ->
                    item(key = "day_$dayMs") {
                        Text(
                            formatTimelineDay(dayMs, LocalAppLanguage.current),
                            fontSize = 12.sp, fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                    items(dayTxs, key = { it.id }) { tx ->
                        Box(modifier = Modifier.clickable { editingTx = tx }) {
                            TransactionRow(tx, if (account.last4.isNotBlank()) "${account.name} •••• ${account.last4}" else account.name, hideAmounts, account = account) { editingTx = tx }
                        }
                    }
                }
            }
        }
    }

    if (editingAccount) {
        AddEditAccountDialog(
            initial = account,
            atmToCashWallet = atmToCashWallet,
            onAtmToCashChange = onAtmToCashChange,
            autoInstapayFee = autoInstapayFee,
            onAutoInstapayFeeChange = onAutoInstapayFeeChange,
            onDismiss = { editingAccount = false },
            onSave = {
                onSaveAccount(it)
                editingAccount = false
            }
        )
    }

    if (showAddTx && accounts.isNotEmpty()) {
        AddTransactionDialog(
            accounts = accounts,
            customCategories = customCategories,
            initialType = TransactionType.EXPENSE,
            initialAccountId = account.id,
            onDismiss = { showAddTx = false },
            onSave = { accId, type, amount, cat, merchant, note, toId, photoUri, tripTag, timestamp ->
                onAddTransaction(accId, type, amount, cat, merchant, note, toId, photoUri, tripTag, timestamp)
                showAddTx = false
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
                editingTx = null
            }
        )
    }
}

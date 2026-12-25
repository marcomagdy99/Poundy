package com.masarifi.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.masarifi.app.domain.parseMoneyToPiasters
import com.masarifi.app.domain.toPiasters
import com.masarifi.app.ui.ExpenseRed
import com.masarifi.app.ui.IncomeGreen
import com.masarifi.app.ui.formatEgp
import com.masarifi.app.ui.tr
import org.json.JSONArray
import org.json.JSONObject

data class SavingsGoal(
    val id: Long = System.currentTimeMillis(),
    val title: String,
    val targetAmount: Long,
    val savedAmount: Long = 0L,
    val targetDate: String = ""
)

data class StoreTab(
    val id: Long = System.currentTimeMillis(),
    val shopName: String,
    val owedAmount: Long = 0L,
    val note: String = ""
)

private fun encodeGoals(list: List<SavingsGoal>): String {
    val arr = JSONArray()
    list.forEach { g ->
        arr.put(JSONObject().apply {
            put("id", g.id); put("title", g.title)
            put("targetMinor", g.targetAmount); put("savedMinor", g.savedAmount)
            put("date", g.targetDate)
        })
    }
    return arr.toString()
}

private fun decodeGoals(raw: String): List<SavingsGoal> = runCatching {
    if (raw.isBlank()) return emptyList()
    val arr = JSONArray(raw)
    List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        SavingsGoal(
            id = o.optLong("id", i.toLong()),
            title = o.optString("title", "Goal"),
            targetAmount = if (o.has("targetMinor")) o.optLong("targetMinor", 0L) else o.optDouble("target", 0.0).toPiasters(),
            savedAmount = if (o.has("savedMinor")) o.optLong("savedMinor", 0L) else o.optDouble("saved", 0.0).toPiasters(),
            targetDate = o.optString("date", "")
        )
    }
}.getOrDefault(emptyList())

private fun encodeTabs(list: List<StoreTab>): String {
    val arr = JSONArray()
    list.forEach { t ->
        arr.put(JSONObject().apply {
            put("id", t.id); put("shop", t.shopName)
            put("owedMinor", t.owedAmount); put("note", t.note)
        })
    }
    return arr.toString()
}

private fun decodeTabs(raw: String): List<StoreTab> = runCatching {
    if (raw.isBlank()) return emptyList()
    val arr = JSONArray(raw)
    List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        StoreTab(
            id = o.optLong("id", i.toLong()),
            shopName = o.optString("shop", "Shop"),
            owedAmount = if (o.has("owedMinor")) o.optLong("owedMinor", 0L) else o.optDouble("owed", 0.0).toPiasters(),
            note = o.optString("note", "")
        )
    }
}.getOrDefault(emptyList())

@Composable
fun GoalsAndTabsScreen(
    goalsJson: String,
    storeTabsJson: String,
    onSaveGoalsJson: (String) -> Unit,
    onSaveStoreTabsJson: (String) -> Unit,
    onBack: () -> Unit
) {
    val goals = remember(goalsJson) { decodeGoals(goalsJson) }
    val tabs = remember(storeTabsJson) { decodeTabs(storeTabsJson) }
    var showTabs by remember { mutableStateOf(false) }
    var showAddGoal by remember { mutableStateOf(false) }
    var showAddTab by remember { mutableStateOf(false) }
    var addFundsFor by remember { mutableStateOf<SavingsGoal?>(null) }
    var chargeTabFor by remember { mutableStateOf<StoreTab?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
                Text(
                    tr("Goals & Store Tabs", "الأهداف وحسابات المحلات", "Ziele & Konten", "Objectifs & ardoises"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { if (showTabs) showAddTab = true else showAddGoal = true }) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !showTabs,
                    onClick = { showTabs = false },
                    label = { Text(tr("Savings Goals (${goals.size})", "أهداف الادخار (${goals.size})", "Sparziele (${goals.size})", "Objectifs (${goals.size})")) }
                )
                FilterChip(
                    selected = showTabs,
                    onClick = { showTabs = true },
                    label = { Text(tr("Store Tabs (${tabs.size})", "حساب المحلات (${tabs.size})", "Laden-Konten (${tabs.size})", "Ardoises (${tabs.size})")) }
                )
            }
        }

        if (!showTabs) {
            if (goals.isEmpty()) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Text(
                            tr("Tap + to add a savings goal (e.g. Laptop, Travel, Emergency Fund).", "اضغط + لإضافة هدف ادخار (مثل لابتوب أو سفر أو طوارئ).", "Tippe auf +, um ein Sparziel anzulegen.", "Appuyez sur + pour ajouter un objectif."),
                            modifier = Modifier.padding(18.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(goals, key = { it.id }) { goal ->
                    val ratio = if (goal.targetAmount > 0L) (goal.savedAmount.toDouble() / goal.targetAmount.toDouble()).toFloat().coerceIn(0f, 1f) else 0f
                    val pct = (ratio * 100).toInt()
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(goal.title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    if (goal.targetDate.isNotBlank()) {
                                        Text("Target: ${goal.targetDate}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Text("$pct%", fontWeight = FontWeight.Bold, color = IncomeGreen)
                                IconButton(onClick = { onSaveGoalsJson(encodeGoals(goals.filterNot { it.id == goal.id })) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50))
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${formatEgp(goal.savedAmount, showDecimals = false)} / ${formatEgp(goal.targetAmount, showDecimals = false)}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(onClick = { addFundsFor = goal }) {
                                    Text(tr("+ Add funds", "+ إيداع", "+ Einzahlen", "+ Ajouter"), fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val totalOwed = tabs.sumOf { it.owedAmount }
            if (totalOwed > 0L) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = ExpenseRed.copy(alpha = 0.12f))) {
                        Text(
                            "${tr("Total owed across shops", "إجمالي المستحق للمحلات", "Gesamt offen", "Total dû")}: ${formatEgp(totalOwed)}",
                            fontWeight = FontWeight.Bold,
                            color = ExpenseRed,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }
            if (tabs.isEmpty()) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Text(
                            tr("Tap + to track running credit at a local grocery, pharmacy, or bakery.", "اضغط + لتسجيل حسابك المفتوح عند البقال أو الصيدلية أو الفرن.", "Tippe auf +, um offene Laden-Konten zu verfolgen.", "Appuyez sur + pour suivre une ardoise locale."),
                            modifier = Modifier.padding(18.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(tabs, key = { it.id }) { tab ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tab.shopName, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    if (tab.note.isNotBlank()) {
                                        Text(tab.note, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Text(
                                    formatEgp(tab.owedAmount),
                                    fontWeight = FontWeight.Bold,
                                    color = if (tab.owedAmount > 0L) ExpenseRed else IncomeGreen
                                )
                                IconButton(onClick = { onSaveStoreTabsJson(encodeTabs(tabs.filterNot { it.id == tab.id })) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { chargeTabFor = tab }, modifier = Modifier.weight(1f)) {
                                    Text(tr("+ Add item", "+ إضافة", "+ Hinzufügen", "+ Ajouter"), fontSize = 12.sp)
                                }
                                if (tab.owedAmount > 0L) {
                                    OutlinedButton(
                                        onClick = {
                                            val next = tabs.map { if (it.id == tab.id) it.copy(owedAmount = 0L) else it }
                                            onSaveStoreTabsJson(encodeTabs(next))
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(tr("Settle", "تصفية", "Begleichen", "Régler"), fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddGoal) {
        var title by remember { mutableStateOf("") }
        var target by remember { mutableStateOf("") }
        var saved by remember { mutableStateOf("0") }
        var date by remember { mutableStateOf("") }
        FullScreenFormDialog(
            title = tr("New Savings Goal", "هدف ادخار جديد", "Neues Sparziel", "Nouvel objectif"),
            confirmLabel = tr("Save Goal", "حفظ الهدف", "Speichern", "Enregistrer"),
            onDismiss = { showAddGoal = false },
            onConfirm = {
                val t = parseMoneyToPiasters(target) ?: return@FullScreenFormDialog
                if (title.isBlank() || t <= 0L) return@FullScreenFormDialog
                onSaveGoalsJson(encodeGoals(goals + SavingsGoal(title = title.trim(), targetAmount = t, savedAmount = parseMoneyToPiasters(saved) ?: 0L, targetDate = date.trim())))
                showAddGoal = false
            }
        ) {
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Goal name (e.g. New Laptop)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = target, onValueChange = { target = it }, label = { Text("Target amount (EGP)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = saved, onValueChange = { saved = it }, label = { Text("Saved so far (EGP)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Target date (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
    }

    addFundsFor?.let { goal ->
        var amount by remember { mutableStateOf("") }
        FullScreenFormDialog(
            title = "Add funds • ${goal.title}",
            confirmLabel = "Add to Goal",
            onDismiss = { addFundsFor = null },
            onConfirm = {
                val a = parseMoneyToPiasters(amount) ?: return@FullScreenFormDialog
                if (a <= 0L) return@FullScreenFormDialog
                val next = goals.map { if (it.id == goal.id) it.copy(savedAmount = it.savedAmount + a) else it }
                onSaveGoalsJson(encodeGoals(next))
                addFundsFor = null
            }
        ) {
            OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Amount to add (EGP)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
        }
    }

    if (showAddTab) {
        var shop by remember { mutableStateOf("") }
        var owed by remember { mutableStateOf("0") }
        var note by remember { mutableStateOf("") }
        FullScreenFormDialog(
            title = tr("New Store Tab", "حساب محل جديد", "Neues Laden-Konto", "Nouvelle ardoise"),
            confirmLabel = tr("Save Tab", "حفظ الحساب", "Speichern", "Enregistrer"),
            onDismiss = { showAddTab = false },
            onConfirm = {
                if (shop.isBlank()) return@FullScreenFormDialog
                onSaveStoreTabsJson(encodeTabs(tabs + StoreTab(shopName = shop.trim(), owedAmount = parseMoneyToPiasters(owed) ?: 0L, note = note.trim())))
                showAddTab = false
            }
        ) {
            OutlinedTextField(value = shop, onValueChange = { shop = it }, label = { Text("Shop name (e.g. Grocery, Pharmacy)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = owed, onValueChange = { owed = it }, label = { Text("Current owed amount (EGP)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
    }

    chargeTabFor?.let { tab ->
        var amount by remember { mutableStateOf("") }
        FullScreenFormDialog(
            title = "Add item • ${tab.shopName}",
            confirmLabel = "Add to Tab",
            onDismiss = { chargeTabFor = null },
            onConfirm = {
                val a = parseMoneyToPiasters(amount) ?: return@FullScreenFormDialog
                if (a <= 0L) return@FullScreenFormDialog
                val next = tabs.map { if (it.id == tab.id) it.copy(owedAmount = it.owedAmount + a) else it }
                onSaveStoreTabsJson(encodeTabs(next))
                chargeTabFor = null
            }
        ) {
            OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Amount (EGP)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
        }
    }
}

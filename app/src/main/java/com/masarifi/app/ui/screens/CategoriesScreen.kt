package com.masarifi.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.masarifi.app.data.model.TransactionEntity
import com.masarifi.app.domain.CustomCategoriesState
import com.masarifi.app.domain.CustomCategory
import com.masarifi.app.domain.mergedCategoryGroups
import com.masarifi.app.domain.mergedIncomeCategories
import com.masarifi.app.ui.CategoryIconBadge
import com.masarifi.app.ui.tr

@Composable
fun CategoriesScreen(
    transactions: List<TransactionEntity>,
    customCategories: CustomCategoriesState,
    onAddCategory: (CustomCategory) -> Unit,
    onAddGroup: (String) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onBack: () -> Unit
) {
    var showAddCategory by remember { mutableStateOf(false) }
    var showAddGroup by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<String?>(null) }
    val counts = remember(transactions) {
        transactions.groupingBy { it.category }.eachCount()
    }
    val groups = remember(customCategories) { mergedCategoryGroups(customCategories) }
    val income = remember(customCategories) { mergedIncomeCategories(customCategories) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
                Text(
                    tr("Categories", "التصنيفات", "Kategorien", "Catégories"),
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { showAddCategory = true }, modifier = Modifier.weight(1f)) {
                    Text(tr("Add Category", "ضيف تصنيف", "Kategorie hinzufügen", "Ajouter une catégorie"))
                }
                OutlinedButton(onClick = { showAddGroup = true }, modifier = Modifier.weight(1f)) {
                    Text(tr("Add Group", "ضيف مجموعة", "Gruppe hinzufügen", "Ajouter un groupe"))
                }
            }
        }
        groups.forEach { (group, cats) ->
            item {
                Text(
                    group.uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column {
                        cats.forEach { category ->
                            CategoryRow(
                                category = category,
                                count = counts[category] ?: 0,
                                emoji = customCategories.emojiFor(category),
                                custom = customCategories.isCustom(category),
                                onDelete = { pendingDelete = category }
                            )
                        }
                        if (cats.isEmpty()) {
                            Text(
                                tr("No categories yet", "لسه مفيش تصنيفات", "Noch keine Kategorien", "Aucune catégorie"),
                                modifier = Modifier.padding(14.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
        item {
            Text(
                "INCOME", fontSize = 11.sp, fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column {
                    income.forEach { category ->
                        CategoryRow(
                            category = category,
                            count = counts[category] ?: 0,
                            emoji = customCategories.emojiFor(category),
                            custom = customCategories.isCustom(category),
                            onDelete = { pendingDelete = category }
                        )
                    }
                }
            }
        }
    }

    if (showAddCategory) {
        AddCategoryDialog(
            groups = groups.keys.toList(),
            onDismiss = { showAddCategory = false },
            onSave = { onAddCategory(it); showAddCategory = false }
        )
    }
    if (showAddGroup) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddGroup = false },
            title = { Text(tr("Add Group", "ضيف مجموعة", "Gruppe hinzufügen", "Ajouter un groupe")) },
            text = {
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    label = { Text(tr("Group name", "اسم المجموعة", "Gruppenname", "Nom du groupe")) },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    onClick = { onAddGroup(name.trim()); showAddGroup = false }
                ) { Text(tr("Add", "ضيف", "Hinzufügen", "Ajouter")) }
            },
            dismissButton = {
                TextButton(onClick = { showAddGroup = false }) {
                    Text(tr("Cancel", "إلغاء", "Abbrechen", "Annuler"))
                }
            }
        )
    }
    pendingDelete?.let { category ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(tr("Delete category?", "تمسح التصنيف؟", "Kategorie löschen?", "Supprimer la catégorie ?")) },
            text = {
                Text(
                    tr(
                        "\"$category\" will be deleted. Its ${counts[category] ?: 0} transaction(s) will move to Other.",
                        "\"$category\" هيتمسح، و${counts[category] ?: 0} معاملة هتتنقل لـ Other.",
                        "\"$category\" wird gelöscht. Transaktionen wandern zu Other.",
                        "\"$category\" sera supprimée. Ses transactions iront dans Other."
                    )
                )
            },
            confirmButton = {
                Button(onClick = { onDeleteCategory(category); pendingDelete = null }) {
                    Text(tr("Delete", "امسح", "Löschen", "Supprimer"))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(tr("Cancel", "إلغاء", "Abbrechen", "Annuler"))
                }
            }
        )
    }
}

@Composable
private fun CategoryRow(category: String, count: Int, emoji: String, custom: Boolean, onDelete: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryIconBadge(category, sizeDp = 36, emoji = emoji)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(category, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(
                "$count " + tr("transaction(s)", "معاملة", "Transaktion(en)", "transaction(s)"),
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (custom) {
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.Delete, contentDescription = "Delete $category")
            }
        }
    }
}

@Composable
private fun AddCategoryDialog(
    groups: List<String>,
    onDismiss: () -> Unit,
    onSave: (CustomCategory) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var emoji by remember { mutableStateOf("") }
    var income by remember { mutableStateOf(false) }
    var group by remember { mutableStateOf("Other") }
    val groupOptions = (groups + "Other").distinct()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Add Category", "ضيف تصنيف", "Kategorie hinzufügen", "Ajouter une catégorie")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    label = { Text(tr("Category name", "اسم التصنيف", "Kategoriename", "Nom de la catégorie")) },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = emoji, onValueChange = { emoji = it.take(4) },
                    label = { Text(tr("Emoji (optional)", "إيموجي (اختياري)", "Emoji (optional)", "Emoji (optionnel)")) },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !income, onClick = { income = false },
                        label = { Text(tr("Expense", "مصروف", "Ausgabe", "Dépense")) }
                    )
                    FilterChip(
                        selected = income, onClick = { income = true },
                        label = { Text(tr("Income", "دخل", "Einnahme", "Revenu")) }
                    )
                }
                if (!income) {
                    Text(
                        tr("Group", "المجموعة", "Gruppe", "Groupe"),
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(groupOptions) { g ->
                            FilterChip(
                                selected = group == g, onClick = { group = g },
                                label = { Text(if (g == "Other") tr("No group / Other", "من غير مجموعة", "Ohne Gruppe", "Sans groupe") else g) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(CustomCategory(name.trim(), if (income) "Income" else group, emoji.trim(), income))
                }
            ) { Text(tr("Add", "ضيف", "Hinzufügen", "Ajouter")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Cancel", "إلغاء", "Abbrechen", "Annuler"))
            }
        }
    )
}

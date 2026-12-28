package com.masarifi.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.masarifi.app.data.model.TransactionEntity
import com.masarifi.app.domain.computeYearWrapped
import com.masarifi.app.domain.wrappedYears
import com.masarifi.app.domain.yearOf
import com.masarifi.app.ui.BrandTeal
import com.masarifi.app.ui.CategoryIconBadge
import com.masarifi.app.ui.ExpenseRed
import com.masarifi.app.ui.IncomeGreen
import com.masarifi.app.ui.formatEgp
import com.masarifi.app.ui.tr
import java.text.DateFormatSymbols
import java.util.Locale

@Composable
fun WrappedScreen(
    transactions: List<TransactionEntity>,
    hideAmounts: Boolean = false,
    onBack: () -> Unit
) {
    val years = remember(transactions) { wrappedYears(transactions) }
    var selectedYear by remember(years) {
        mutableStateOf(years.firstOrNull() ?: yearOf(System.currentTimeMillis()))
    }
    val wrapped = remember(transactions, selectedYear) {
        computeYearWrapped(transactions, selectedYear)
    }
    val monthNames = remember { DateFormatSymbols(Locale.US).months }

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
                    tr("Your $selectedYear Wrapped", "ملخص سنتك $selectedYear", "Dein $selectedYear Wrapped", "Votre bilan $selectedYear"),
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold
                )
            }
        }
        if (years.size > 1) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(years) { year ->
                        FilterChip(
                            selected = year == selectedYear,
                            onClick = { selectedYear = year },
                            label = { Text(year.toString()) }
                        )
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    WrappedRow(
                        tr("Total spent", "إجمالي المصروف", "Ausgegeben", "Total dépensé"),
                        if (wrapped.totalSpent > 0) "-${formatEgp(wrapped.totalSpent, hidden = hideAmounts)}"
                        else formatEgp(0L, hidden = hideAmounts),
                        ExpenseRed
                    )
                    WrappedRow(
                        tr("Total received", "إجمالي المستلم", "Erhalten", "Total reçu"),
                        "+${formatEgp(wrapped.totalReceived, hidden = hideAmounts)}",
                        IncomeGreen
                    )
                    WrappedRow(
                        tr("Net", "الصافي", "Netto", "Net"),
                        (if (wrapped.net < 0) "-" else "+") +
                            formatEgp(kotlin.math.abs(wrapped.net), hidden = hideAmounts),
                        if (wrapped.net < 0) ExpenseRed else IncomeGreen
                    )
                    WrappedRow(
                        tr("Transactions", "عدد المعاملات", "Transaktionen", "Transactions"),
                        wrapped.transactionCount.toString(),
                        MaterialTheme.colorScheme.onSurface
                    )
                    WrappedRow(
                        tr("Average daily spend", "متوسط الصرف اليومي", "Ø Ausgaben pro Tag", "Dépense quotidienne moyenne"),
                        if (wrapped.averageDailySpend > 0) "-${formatEgp(wrapped.averageDailySpend, hidden = hideAmounts)}"
                        else formatEgp(0L, hidden = hideAmounts),
                        ExpenseRed
                    )
                }
            }
        }
        if (wrapped.topCategories.isNotEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            tr("Top categories", "أكتر تصنيفات صرفت عليها", "Top-Kategorien", "Catégories principales"),
                            fontWeight = FontWeight.Bold
                        )
                        val max = wrapped.topCategories.maxOf { it.second }.coerceAtLeast(1L)
                        wrapped.topCategories.forEach { (category, amount) ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CategoryIconBadge(category, sizeDp = 36)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row {
                                        Text(category, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                        Text(
                                            "-${formatEgp(amount, hidden = hideAmounts)}",
                                            color = ExpenseRed, fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Box(
                                        modifier = Modifier.fillMaxWidth().height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth((amount.toFloat() / max.toFloat()).coerceIn(0f, 1f))
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(BrandTeal)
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
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (wrapped.biggestMonth != null) {
                        WrappedRow(
                            tr("Biggest month", "أكبر شهر صرف", "Größter Monat", "Plus gros mois"),
                            "${monthNames[wrapped.biggestMonth]}  -${formatEgp(wrapped.biggestMonthSpent, hidden = hideAmounts)}",
                            ExpenseRed
                        )
                    }
                    if (wrapped.topMerchant != null) {
                        WrappedRow(
                            tr("Top merchant", "أكتر مكان صرفت فيه", "Top-Händler", "Marchand principal"),
                            "${wrapped.topMerchant}  -${formatEgp(wrapped.topMerchantSpent, hidden = hideAmounts)}",
                            ExpenseRed
                        )
                    }
                    if (wrapped.transactionCount == 0) {
                        Text(
                            tr("No transactions in $selectedYear yet.", "لسه مفيش معاملات في $selectedYear.",
                                "Noch keine Transaktionen in $selectedYear.", "Aucune transaction en $selectedYear."),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WrappedRow(label: String, value: String, valueColor: Color) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.Bold, color = valueColor)
    }
}

package com.masarifi.app.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import ir.ehsannarmani.compose_charts.LineChart
import ir.ehsannarmani.compose_charts.PieChart
import ir.ehsannarmani.compose_charts.models.DrawStyle
import ir.ehsannarmani.compose_charts.models.Line
import ir.ehsannarmani.compose_charts.models.Pie
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.automirrored.outlined.Rule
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
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.biometric.BiometricManager
import androidx.core.content.ContextCompat
import com.masarifi.app.data.model.EgyptianPresets
import com.masarifi.app.data.model.ParserRuleEntity
import com.masarifi.app.data.model.ThemeMode
import com.masarifi.app.data.model.TransactionEntity
import com.masarifi.app.data.model.TransactionType
import com.masarifi.app.parser.ParseOutcome
import com.masarifi.app.ui.BrandTeal
import com.masarifi.app.ui.ExpenseRed
import com.masarifi.app.ui.IncomeGreen
import com.masarifi.app.ui.formatEgp
import com.masarifi.app.ui.startOfCycleMillis
import com.masarifi.app.ui.AppLanguage
import com.masarifi.app.ui.tr

private val chartColors = listOf(
    Color(0xFF0E7490),
    Color(0xFF2563EB),
    Color(0xFF059669),
    Color(0xFFD97706),
    Color(0xFF7C3AED),
    Color(0xFFDB2777),
    Color(0xFFDC2626),
    Color(0xFF475569)
)

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    transactions: List<TransactionEntity>,
    monthStartDay: Int = 1,
    hideAmounts: Boolean = false,
    monthStartSalaryMode: Boolean = false,
    currentBalance: Long = 0L
) {
    val monthStart = remember(transactions, monthStartDay, monthStartSalaryMode) {
        com.masarifi.app.domain.cycleStartMillis(transactions, monthStartSalaryMode, monthStartDay)
    }
    val summary = remember(transactions, monthStart) {
        com.masarifi.app.domain.computeStatsSummary(transactions, monthStart)
    }
    val balanceSeries = remember(transactions, currentBalance) {
        com.masarifi.app.domain.computeBalanceSeries(transactions, currentBalance, days = 14)
    }
    var sheetCategory by remember { mutableStateOf<String?>(null) }
    val monthly = remember(transactions, monthStart) {
        transactions.filter { it.timestamp >= monthStart && it.type != TransactionType.TRANSFER }
    }
    val totalSpent = monthly.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
    val totalIncome = monthly.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
    val byCategory = remember(monthly) {
        monthly
            .filter { it.type == TransactionType.EXPENSE }
            .groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .entries
            .sortedByDescending { it.value }
    }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    val chartProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 700),
        label = "donut_progress"
    )
    // Last 6 months Income vs Expense series for the grouped bar chart.
    val sixMonthSeries = remember(transactions) {
        val cal = java.util.Calendar.getInstance()
        val labelFmt = java.text.SimpleDateFormat("MMM", java.util.Locale.US)
        (5 downTo 0).map { offset ->
            val start = (cal.clone() as java.util.Calendar).apply {
                add(java.util.Calendar.MONTH, -offset)
                set(java.util.Calendar.DAY_OF_MONTH, 1)
                set(java.util.Calendar.HOUR_OF_DAY, 0)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }
            val end = (start.clone() as java.util.Calendar).apply {
                add(java.util.Calendar.MONTH, 1)
            }
            val bucket = transactions.filter {
                it.timestamp >= start.timeInMillis && it.timestamp < end.timeInMillis &&
                    it.type != TransactionType.TRANSFER
            }
            Triple(
                labelFmt.format(start.time),
                bucket.filter { it.type == TransactionType.INCOME }.sumOf { it.amount },
                bucket.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
            )
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(tr("Monthly Stats", "إحصائيات الشهر", "Monatsstatistik", "Statistiques mensuelles"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SummaryCard(tr("Spent", "المصروف", "Ausgaben", "Dépenses"), formatEgp(totalSpent, hidden = hideAmounts), ExpenseRed, Modifier.weight(1f))
                SummaryCard(tr("Income", "الدخل", "Einnahmen", "Revenus"), formatEgp(totalIncome, hidden = hideAmounts), IncomeGreen, Modifier.weight(1f))
                SummaryCard(tr("Net", "الصافي", "Netto", "Net"), formatEgp(totalIncome - totalSpent, hidden = hideAmounts), BrandTeal, Modifier.weight(1f))
            }
        }
        item {
            val maxFlow = maxOf(totalIncome, totalSpent, 1L)
            val inRatio = (totalIncome.toDouble() / maxFlow.toDouble()).toFloat().coerceIn(0f, 1f)
            val outRatio = (totalSpent.toDouble() / maxFlow.toDouble()).toFloat().coerceIn(0f, 1f)
            val kept = (totalIncome - totalSpent).coerceAtLeast(0L)
            val keptPct = if (totalIncome > 0L) ((kept.toDouble() / totalIncome.toDouble()) * 100.0).toInt().coerceIn(0, 100) else 0
            val topCat = byCategory.firstOrNull()

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Left Bento: Money Flow
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(tr("Money Flow", "حركة الأموال", "Geldfluss", "Flux financier"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                formatEgp(totalIncome - totalSpent, showDecimals = false, hidden = hideAmounts),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            FlowMiniBar("IN", inRatio, IncomeGreen)
                            FlowMiniBar("OUT", outRatio, ExpenseRed)
                            Text(
                                if (totalIncome >= totalSpent) tr("Left over", "متبقي", "Übrig", "Restant") else tr("Over spent", "تجاوز الصرف", "Überzogen", "Dépassé"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (totalIncome >= totalSpent) IncomeGreen else ExpenseRed
                            )
                        }
                    }
                    // Right Bento: Savings Rate
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(tr("Saved Rate", "نسبة التوفير", "Sparquote", "Taux d'épargne"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                if (hideAmounts) "••%" else "$keptPct%",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (keptPct >= 20) IncomeGreen else MaterialTheme.colorScheme.onSurface
                            )
                            FlowMiniBar("IN", inRatio, IncomeGreen)
                            FlowMiniBar("OUT", outRatio, Color(0xFF64748B))
                            Text(
                                if (totalIncome > 0L) "Kept of ${formatEgp(totalIncome, showDecimals = false, hidden = hideAmounts)}"
                                else "Add income to track",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
                if (topCat != null && totalSpent > 0L) {
                    val topPct = ((topCat.value.toDouble() / totalSpent.toDouble()) * 100.0).toInt()
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(tr("Top Spending", "أعلى إنفاق", "Top-Ausgabe", "Plus grande dépense"), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${topCat.key} • $topPct%", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                formatEgp(topCat.value, showDecimals = false, hidden = hideAmounts),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = ExpenseRed
                            )
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val deltaSign = if (summary.deltaAmount > 0L) "+" else ""
                    val deltaColor = if (summary.deltaAmount > 0L) ExpenseRed else IncomeGreen
                    val deltaText = if (summary.previousSpent > 0L) {
                        "$deltaSign${summary.deltaPercent}% vs last mo."
                    } else {
                        tr("First month", "أول شهر", "Erster Monat", "1er mois")
                    }
                    SummaryCard(
                        tr("Daily Avg", "المتوسط اليومي", "Tagesdurchschnitt", "Moy. / jour"),
                        formatEgp(summary.dailyAverage, showDecimals = false, hidden = hideAmounts),
                        BrandTeal,
                        Modifier.weight(1f)
                    )
                    SummaryCard(
                        tr("vs Last Mo.", "عن الشهر الماضي", "vs. Vormonat", "vs Mois préc."),
                        if (hideAmounts) "••%" else deltaText,
                        deltaColor,
                        Modifier.weight(1f)
                    )
                }
                summary.highestExpense?.let { high ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tr("Highest Single Expense", "أعلى مصروف واحد", "Höchste Einzelausgabe", "Plus grosse dépense unique"), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(high.merchant, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(
                                formatEgp(high.amount, hidden = hideAmounts),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = ExpenseRed
                            )
                        }
                    }
                }
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        tr("Balance Trend (14 days)", "تطور الرصيد (١٤ يوم)", "Kontoverlauf (14 Tage)", "Évolution du solde (14j)"),
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(12.dp))
                    if (hideAmounts) {
                        Text("••••••", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        val values = remember(balanceSeries) { balanceSeries.map { it.second } }
                        LineChart(
                            modifier = Modifier.fillMaxWidth().height(150.dp),
                            data = listOf(
                                Line(
                                    label = "Balance",
                                    values = values,
                                    color = SolidColor(BrandTeal),
                                    firstGradientFillColor = BrandTeal.copy(alpha = 0.28f),
                                    secondGradientFillColor = Color.Transparent,
                                    curvedEdges = true,
                                    drawStyle = DrawStyle.Stroke(width = 2.5.dp)
                                )
                            )
                        )
                    }
                }
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(tr("Spending by Category", "الصرف حسب الفئة", "Ausgaben nach Kategorie", "Dépenses par catégorie"), fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(16.dp))
                    if (totalSpent <= 0L) {
                        Text("No expenses recorded this month yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        val activeEntry = byCategory.firstOrNull { it.key == selectedCategory }
                        val pieData = remember(byCategory, selectedCategory) {
                            byCategory.mapIndexed { idx, (cat, amount) ->
                                val baseColor = chartColors[idx % chartColors.size]
                                Pie(
                                    label = cat,
                                    data = amount.toDouble(),
                                    color = if (selectedCategory == null || selectedCategory == cat) baseColor else baseColor.copy(alpha = 0.3f),
                                    selectedColor = baseColor,
                                    selected = selectedCategory == cat
                                )
                            }
                        }
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(200.dp)) {
                            PieChart(
                                modifier = Modifier.size(176.dp),
                                data = pieData,
                                onPieClick = { clicked ->
                                    selectedCategory = if (selectedCategory == clicked.label) null else clicked.label
                                    sheetCategory = clicked.label
                                },
                                selectedScale = 1.12f,
                                scaleAnimEnterSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessLow
                                ),
                                spaceDegree = 2f,
                                style = Pie.Style.Stroke(width = 26.dp)
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    activeEntry?.key ?: "Total",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    formatEgp(activeEntry?.value ?: totalSpent, showDecimals = false, hidden = hideAmounts),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Tap a category below to highlight",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        item {
            val maxVal = (sixMonthSeries.maxOfOrNull { maxOf(it.second, it.third) } ?: 1L).coerceAtLeast(1L)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Last 6 Months", fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            LegendDot("In", IncomeGreen)
                            LegendDot("Out", ExpenseRed)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        sixMonthSeries.forEach { (label, inc, exp) ->
                            val incFrac = ((inc.toDouble() / maxVal.toDouble()).toFloat() * chartProgress).coerceIn(0f, 1f)
                            val expFrac = ((exp.toDouble() / maxVal.toDouble()).toFloat() * chartProgress).coerceIn(0f, 1f)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                                modifier = Modifier.height(110.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier.height(86.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(10.dp)
                                            .height((82 * incFrac).dp.coerceAtLeast(if (inc > 0) 4.dp else 0.dp))
                                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                            .background(IncomeGreen)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(10.dp)
                                            .height((82 * expFrac).dp.coerceAtLeast(if (exp > 0) 4.dp else 0.dp))
                                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                            .background(ExpenseRed)
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
        item {
            SpendingHeatmapCard(transactions = transactions)
        }
        items(byCategory.withIndex().toList(), key = { it.value.key }) { (idx, entry) ->
            val pct = if (totalSpent > 0L) ((entry.value.toDouble() / totalSpent.toDouble()) * 100).toInt() else 0
            val isPicked = selectedCategory == entry.key
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        selectedCategory = if (isPicked) null else entry.key
                        sheetCategory = entry.key
                    },
                shape = RoundedCornerShape(12.dp),
                color = if (isPicked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(chartColors[idx % chartColors.size])
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(entry.key, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                    Text("$pct%", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    Spacer(Modifier.width(10.dp))
                    Text(formatEgp(entry.value), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
    sheetCategory?.let { cat ->
        val catTxs = remember(monthly, cat) {
            monthly.filter { it.type == TransactionType.EXPENSE && it.category.equals(cat, ignoreCase = true) }
                .sortedByDescending { it.timestamp }
        }
        androidx.compose.material3.ModalBottomSheet(onDismissRequest = { sheetCategory = null }) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    com.masarifi.app.ui.CategoryIconBadge(cat, sizeDp = 36)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(cat, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("${catTxs.size} transaction(s)", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        formatEgp(catTxs.sumOf { it.amount }, hidden = hideAmounts),
                        fontWeight = FontWeight.Bold,
                        color = ExpenseRed
                    )
                }
                Spacer(Modifier.height(4.dp))
                catTxs.take(15).forEach { tx ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tx.merchant, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(com.masarifi.app.ui.formatShortDate(tx.timestamp), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("-${formatEgp(tx.amount, hidden = hideAmounts)}", fontWeight = FontWeight.Bold, color = ExpenseRed, fontSize = 13.sp)
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun SpendingHeatmapCard(transactions: List<TransactionEntity>) {
    val weeks = 12
    val dayMillis = 86_400_000L
    val grid = remember(transactions) {
        val cal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val totalsByDay = transactions
            .filter { it.type == TransactionType.EXPENSE }
            .groupBy { tx -> (tx.timestamp / dayMillis) }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
        val todayBucket = cal.timeInMillis / dayMillis
        val cells = (weeks * 7 - 1 downTo 0).map { offset ->
            totalsByDay[todayBucket - offset] ?: 0L
        }
        cells to (cells.maxOrNull() ?: 0L).coerceAtLeast(1L)
    }
    val (cells, maxDay) = grid

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Spending Heatmap (12 weeks)", fontWeight = FontWeight.Bold)
                Text("Less -> More", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                for (w in 0 until weeks) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        for (d in 0 until 7) {
                            val valAmt = cells[w * 7 + d]
                            val intensity = (valAmt.toDouble() / maxDay.toDouble()).toFloat().coerceIn(0f, 1f)
                            val cellColor = when {
                                valAmt <= 0L -> MaterialTheme.colorScheme.surfaceVariant
                                intensity < 0.25f -> Color(0xFF99F6E4)
                                intensity < 0.55f -> Color(0xFF2DD4BF)
                                intensity < 0.85f -> BrandTeal
                                else -> Color(0xFF0C4A6E)
                            }
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(cellColor)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun FlowMiniBar(label: String, ratio: Float, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(24.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(7.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio.coerceAtLeast(0.03f))
                    .height(7.dp)
                    .clip(RoundedCornerShape(50))
                    .background(color)
            )
        }
    }
}

@Composable
private fun SummaryCard(title: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(value, fontWeight = FontWeight.Bold, color = color, fontSize = 14.sp, maxLines = 1)
        }
    }
}

@Composable
fun SettingsScreen(
    userName: String = "",
    userEmail: String = "",
    themeMode: ThemeMode,
    appLanguage: String = "en",
    biometricEnabled: Boolean,
    hasPin: Boolean = false,
    onSetPin: (String) -> Unit = {},
    autoCaptureEnabled: Boolean,
    atmToCashWallet: Boolean = false,
    privacyMode: Boolean = false,
    flipToHide: Boolean = false,
    askSaveMerchantRule: Boolean = true,
    dailyReminders: Boolean = false,
    ccDueReminders: Boolean = true,
    roastEnabled: Boolean = false,
    monthStartDay: Int = 1,
    monthStartSalaryMode: Boolean = false,
    onUserNameChange: (String) -> Unit = {},
    onUserEmailChange: (String) -> Unit = {},
    onThemeChange: (ThemeMode) -> Unit,
    onLanguageChange: (String) -> Unit = {},
    onBiometricChange: (Boolean) -> Unit,
    onAutoCaptureChange: (Boolean) -> Unit,
    onAtmToCashChange: (Boolean) -> Unit = {},
    onPrivacyChange: (Boolean) -> Unit = {},
    onFlipToHideChange: (Boolean) -> Unit = {},
    onAskMerchantChange: (Boolean) -> Unit = {},
    onDailyRemindersChange: (Boolean) -> Unit = {},
    onCcRemindersChange: (Boolean) -> Unit = {},
    onRoastChange: (Boolean) -> Unit = {},
    onMonthStartDayChange: (Int) -> Unit = {},
    onMonthStartSalaryModeChange: (Boolean) -> Unit = {},
    onOpenRules: () -> Unit,
    onOpenAutoTracking: () -> Unit = {},
    onOpenIgnored: () -> Unit = {},
    onOpenMerchantRules: () -> Unit = {},
    onOpenBudgetsDebts: () -> Unit = {},
    onOpenHousehold: () -> Unit = {},
    onOpenWrapped: () -> Unit = {},
    onOpenCategories: () -> Unit = {},
    exportCycleStartMillis: Long = 0L,
    onOpenGoalsTabs: () -> Unit = {},
    onExportCsv: (Boolean) -> Unit = {},
    onExportHtml: (Boolean) -> Unit = {},
    onExportPdf: (Boolean) -> Unit = {},
    onExportBackup: () -> Unit = {},
    onEmailBackup: (String) -> Unit = {},
    statusMessage: String? = null,
    onRefreshFxRates: () -> Unit = {},
    onSaveBackupFile: (Uri, String) -> Unit = { _, _ -> },
    onRestoreBackupFile: (Uri, String) -> Unit = { _, _ -> },
    onResetAll: () -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var backupPassword by remember { mutableStateOf("") }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
    var confirmReset by remember { mutableStateOf(false) }
    val saveBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) onSaveBackupFile(uri, backupPassword) }
    val restoreBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) pendingRestoreUri = uri }
    var hasSms by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
        )
    }
    // Fail closed: the lock can only be switched on when the device can actually authenticate.
    val biometricAvailable = BiometricManager.from(context).canAuthenticate(
        BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
    ) == BiometricManager.BIOMETRIC_SUCCESS
    val smsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasSms = result[Manifest.permission.RECEIVE_SMS] == true
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") }
                Text("Settings", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Your Name", fontWeight = FontWeight.Bold)
                    var nameInput by remember(userName) { mutableStateOf(userName) }
                    var emailInput by remember(userEmail) { mutableStateOf(userEmail) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            label = { Text("Shown on Dashboard") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            onUserNameChange(nameInput)
                            onUserEmailChange(emailInput)
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            Toast.makeText(context, "Saved ✓", Toast.LENGTH_SHORT).show()
                        }) { Text("Save") }
                    }
                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { emailInput = it },
                        label = { Text("Backup Email (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr("Theme", "المظهر", "Design", "Thème"), fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { onThemeChange(mode) },
                                label = { Text(mode.label) }
                            )
                        }
                    }
                    Text(tr("Language", "اللغة", "Sprache", "Langue"), fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AppLanguage.entries) { lang ->
                            FilterChip(
                                selected = appLanguage.equals(lang.code, ignoreCase = true),
                                onClick = { onLanguageChange(lang.code) },
                                label = { Text(lang.label) }
                            )
                        }
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tr("Fingerprint / Biometric Lock", "قفل البصمة", "Fingerabdruck / Biometrie", "Verrouillage biométrique"), fontWeight = FontWeight.Bold)
                            Text(tr("Require unlock when opening the app", "طلب فتح القفل عند فتح التطبيق", "Entsperren beim Öffnen erforderlich", "Déverrouillage requis à l'ouverture"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (!biometricAvailable) {
                                Text(
                                    tr(
                                        "No fingerprint or screen lock is set up on this device, so the app lock cannot be turned on.",
                                        "لا توجد بصمة أو قفل شاشة على هذا الجهاز، لذلك لا يمكن تشغيل قفل التطبيق.",
                                        "Auf diesem Gerät sind weder Fingerabdruck noch Displaysperre eingerichtet, daher kann die App-Sperre nicht aktiviert werden.",
                                        "Aucune empreinte ni verrouillage d'écran n'est configuré sur cet appareil : le verrouillage de l'application ne peut pas être activé."
                                    ),
                                    fontSize = 12.sp,
                                    color = ExpenseRed
                                )
                            }
                        }
                        Switch(
                            checked = biometricEnabled,
                            enabled = biometricAvailable || biometricEnabled,
                            onCheckedChange = { wanted ->
                                if (wanted && !biometricAvailable) {
                                    Toast.makeText(context, "Set a screen lock or fingerprint first", Toast.LENGTH_LONG).show()
                                } else {
                                    onBiometricChange(wanted)
                                }
                            }
                        )
                    }
                    if (!biometricAvailable) {
                        OutlinedButton(
                            onClick = {
                                runCatching { context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS)) }
                                    .onFailure {
                                        Toast.makeText(context, "Could not open security settings", Toast.LENGTH_SHORT).show()
                                    }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(tr("Open security settings", "فتح إعدادات الأمان", "Sicherheitseinstellungen öffnen", "Ouvrir les réglages de sécurité"))
                        }
                    }
                    var pinInput by remember { mutableStateOf("") }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pinInput = it },
                            label = {
                                Text(
                                    if (hasPin) tr("Change PIN (4-6 digits)", "تغيير الرقم السري", "PIN ändern", "Changer le PIN")
                                    else tr("Set fallback PIN (4-6 digits)", "تعيين رقم سري احتياطي", "Ersatz-PIN setzen", "Définir un code PIN")
                                )
                            },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            enabled = pinInput.length >= 4,
                            onClick = {
                                onSetPin(pinInput)
                                pinInput = ""
                                Toast.makeText(context, "PIN saved ✓", Toast.LENGTH_SHORT).show()
                            }
                        ) { Text(tr("Save", "حفظ", "Speichern", "Enregistrer")) }
                    }
                    if (hasPin) {
                        TextButton(onClick = {
                            onSetPin("")
                            Toast.makeText(context, "PIN removed", Toast.LENGTH_SHORT).show()
                        }) {
                            Text(tr("Remove PIN", "حذف الرقم السري", "PIN entfernen", "Supprimer le PIN"), color = ExpenseRed, fontSize = 12.sp)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tr("Auto-Capture SMS & Notifications", "القراءة التلقائية للرسايل والإشعارات", "SMS & Benachrichtigungen automatisch erfassen", "Capture auto SMS et notifications"), fontWeight = FontWeight.Bold)
                            Text(tr("With OTP blocker & duplicate protection", "مع حظر أكواد OTP ومنع التكرار", "Mit OTP-Blocker & Duplikatschutz", "Avec blocage OTP et anti-doublon"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = autoCaptureEnabled, onCheckedChange = onAutoCaptureChange)
                    }
                }
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenGoalsTabs),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr("Goals & Store Tabs", "أهداف الادخار وحساب المحلات", "Sparziele & Laden-Konten", "Objectifs & ardoises"), fontWeight = FontWeight.Bold)
                        Text(tr("Savings targets & running credit at local shops", "أهداف تحويش ورصيد مفتوح عند البقال أو الصيدلية", "Sparziele & offene Beträge in Läden", "Objectifs et ardoises locales"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.Outlined.ChevronRight, contentDescription = null)
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("Android Permissions", "صلاحيات أندرويد", "Android-Berechtigungen", "Autorisations Android"), fontWeight = FontWeight.Bold)
                    OutlinedButton(
                        onClick = {
                            val perms = buildList {
                                add(Manifest.permission.RECEIVE_SMS)
                                add(Manifest.permission.READ_SMS)
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    add(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }.toTypedArray()
                            runCatching { smsLauncher.launch(perms) }
                                .onFailure {
                                    Toast.makeText(
                                        context,
                                        "Open App Info > ⋮ > Allow restricted settings first",
                                        Toast.LENGTH_LONG
                                    ).show()
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                data = Uri.fromParts("package", context.packageName, null)
                                            }
                                        )
                                    }
                                }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (hasSms) "SMS Permission Granted ✓" else "Grant SMS & Notification Permissions")
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = Uri.fromParts("package", context.packageName, null)
                                    }
                                )
                            }.onFailure {
                                Toast.makeText(context, "Could not open App Info", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open App Info (Restricted Settings)")
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                            }.onFailure {
                                Toast.makeText(context, "Could not open Notification Access", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open Notification Access Settings")
                    }
                }
            }
        }
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenRules),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Rule, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Rules & Test", fontWeight = FontWeight.Bold)
                        Text("Customize bank keywords & test any SMS", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.Outlined.ChevronRight, contentDescription = null)
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("More Tools", fontWeight = FontWeight.Bold)
                    OutlinedButton(onClick = onOpenAutoTracking, modifier = Modifier.fillMaxWidth()) { Text("Automatic Tracking & Import SMS") }
                    OutlinedButton(onClick = onOpenIgnored, modifier = Modifier.fillMaxWidth()) { Text(tr("Ignored cards", "الكروت المتجاهلة", "Ignorierte Karten", "Cartes ignorées")) }
                    OutlinedButton(onClick = onOpenMerchantRules, modifier = Modifier.fillMaxWidth()) { Text("Merchant Rules") }
                    OutlinedButton(onClick = onOpenBudgetsDebts, modifier = Modifier.fillMaxWidth()) { Text("Category Budgets & People/Debts") }
                    OutlinedButton(onClick = onOpenHousehold, modifier = Modifier.fillMaxWidth()) { Text("Household (Local Sync File)") }
                    OutlinedButton(onClick = onOpenCategories, modifier = Modifier.fillMaxWidth()) {
                        Text(tr("Categories", "التصنيفات", "Kategorien", "Catégories"))
                    }
                    OutlinedButton(onClick = onOpenWrapped, modifier = Modifier.fillMaxWidth()) {
                        Text(tr("Your ${java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)} Wrapped", "ملخص سنتك", "Dein Wrapped", "Votre bilan de l'année"))
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Preferences & Alerts", fontWeight = FontWeight.Bold)
                    Text(tr("Month starts", "الشهر يبدأ", "Monat beginnt", "Le mois commence"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = !monthStartSalaryMode,
                            onClick = { onMonthStartSalaryModeChange(false) },
                            label = { Text(tr("Fixed day", "يوم ثابت", "Fester Tag", "Jour fixe")) }
                        )
                        FilterChip(
                            selected = monthStartSalaryMode,
                            onClick = { onMonthStartSalaryModeChange(true) },
                            label = { Text(tr("When my salary arrives", "لما المرتب ينزل", "Wenn Gehalt kommt", "Quand le salaire arrive")) }
                        )
                    }
                    if (monthStartSalaryMode) {
                        Text(
                            tr("Cycle starts on your last Salary income day. No salary in 45 days falls back to the fixed day below.",
                                "الدورة تبدأ يوم آخر مرتب. لو مفيش مرتب في 45 يوم نرجع لليوم الثابت تحت.",
                                "Zyklus beginnt am letzten Gehaltstag, sonst fester Tag.",
                                "Le cycle commence le jour du dernier salaire, sinon jour fixe."),
                            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text("Month starts on day $monthStartDay", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1, 20, 25, 28).forEach { d ->
                            FilterChip(selected = monthStartDay == d, onClick = { onMonthStartDayChange(d) }, label = { Text("${d}th") })
                        }
                    }
                    SmallSwitch("ATM cash -> Cash wallet", atmToCashWallet, onAtmToCashChange)
                    SmallSwitch("Hide amounts (privacy mode)", privacyMode, onPrivacyChange)
                    SmallSwitch("Flip phone to hide amounts", flipToHide, onFlipToHideChange)
                    SmallSwitch("Ask to save merchant rule", askSaveMerchantRule, onAskMerchantChange)
                    SmallSwitch("Daily reminders", dailyReminders, onDailyRemindersChange)
                    SmallSwitch("Credit card due reminders", ccDueReminders, onCcRemindersChange)
                    SmallSwitch("Roast me when over budget", roastEnabled, onRoastChange)
                }
            }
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
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Live Currency Rates (CBE)", fontWeight = FontWeight.Bold)
                    Text(
                        "Updates USD, EUR, SAR, AED subscriptions to today's EGP rate.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(onClick = onRefreshFxRates, modifier = Modifier.fillMaxWidth()) {
                        Text("Update Exchange Rates Now")
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Export & Encrypted Backup", fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = backupPassword,
                        onValueChange = { backupPassword = it },
                        label = { Text(tr("Backup password", "كلمة سر النسخة الاحتياطية", "Backup-Passwort", "Mot de passe de sauvegarde")) },
                        singleLine = true,
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )
                    var showExportSheet by remember { mutableStateOf(false) }
                    Button(onClick = { showExportSheet = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(tr("Export Expenses", "تصدير المصروفات", "Ausgaben exportieren", "Exporter les dépenses"))
                    }
                    OutlinedButton(onClick = onExportBackup, modifier = Modifier.fillMaxWidth()) {
                        Text(tr("Share Backup (JSON)", "مشاركة النسخة الاحتياطية", "Backup teilen (JSON)", "Partager la sauvegarde (JSON)"))
                    }
                    if (showExportSheet) {
                        ExportSheetDialog(
                            cycleStartMillis = exportCycleStartMillis,
                            onDismiss = { showExportSheet = false },
                            onExport = { currentCycle, format ->
                                showExportSheet = false
                                when (format) {
                                    "CSV" -> onExportCsv(currentCycle)
                                    "PDF" -> onExportPdf(currentCycle)
                                    else -> onExportHtml(currentCycle)
                                }
                            }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { runCatching { saveBackupLauncher.launch("poundy_backup.json") } },
                            modifier = Modifier.weight(1f)
                        ) { Text("Save File") }
                        OutlinedButton(
                            onClick = { runCatching { restoreBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) } },
                            modifier = Modifier.weight(1f)
                        ) { Text("Restore File") }
                    }
                    OutlinedButton(
                        onClick = { onEmailBackup(backupPassword) },
                        enabled = backupPassword.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(tr("Send Backup to Email", "إرسال النسخة للإيميل", "Backup per E-Mail senden", "Envoyer par e-mail")) }
                    if (backupPassword.isBlank()) {
                        Text(
                            tr(
                                "Set a backup password to enable email. Emailed backups are always encrypted.",
                                "حط كلمة مرور للنسخة عشان تفعّل الإيميل. النسخ المرسلة بالإيميل مشفرة دائمًا.",
                                "Setze ein Backup-Passwort, um E-Mail zu aktivieren. E-Mail-Backups sind immer verschlüsselt.",
                                "Définis un mot de passe pour activer l'e-mail. Les sauvegardes par e-mail sont toujours chiffrées."
                            ),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = { confirmReset = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Start Fresh - Reset All Data", color = ExpenseRed)
                    }
                }
            }
        }
    }

    pendingRestoreUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestoreUri = null },
            title = { Text(tr("Restore from backup?", "استعادة من نسخة احتياطية؟", "Aus Backup wiederherstellen?", "Restaurer depuis une sauvegarde ?")) },
            text = {
                Text(
                    tr(
                        "This replaces every account, transaction, bill, budget and rule in Poundy with the contents of the file. Anything that is not in the backup is lost.",
                        "سيتم استبدال كل الحسابات والمعاملات والفواتير والميزانيات والقواعد بمحتوى الملف. أي شيء غير موجود في النسخة الاحتياطية سيضيع.",
                        "Alle Konten, Buchungen, Rechnungen, Budgets und Regeln werden durch den Inhalt der Datei ersetzt. Alles, was nicht im Backup ist, geht verloren.",
                        "Tous les comptes, transactions, factures, budgets et règles seront remplacés par le contenu du fichier. Tout ce qui n'est pas dans la sauvegarde est perdu."
                    )
                )
            },
            confirmButton = {
                Button(onClick = {
                    pendingRestoreUri = null
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onRestoreBackupFile(uri, backupPassword)
                }) { Text(tr("Restore", "استعادة", "Wiederherstellen", "Restaurer")) }
            },
            dismissButton = { TextButton(onClick = { pendingRestoreUri = null }) { Text(tr("Cancel", "إلغاء", "Abbrechen", "Annuler")) } }
        )
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text(tr("Start fresh?", "البدء من جديد؟", "Neu anfangen?", "Repartir de zéro ?")) },
            text = {
                Text(
                    tr(
                        "This deletes every account, transaction, bill, budget, debt and parser rule on this device and starts again with a single Cash account. This cannot be undone.",
                        "سيتم حذف كل الحسابات والمعاملات والفواتير والميزانيات والديون والقواعد على هذا الجهاز والبدء من جديد بحساب كاش واحد. لا يمكن التراجع عن ذلك.",
                        "Alle Konten, Buchungen, Rechnungen, Budgets, Schulden und Parser-Regeln auf diesem Gerät werden gelöscht und mit einem einzigen Bargeld-Konto neu begonnen. Das kann nicht rückgängig gemacht werden.",
                        "Tous les comptes, transactions, factures, budgets, dettes et règles seront supprimés et l'application repartira avec un seul compte espèces. Cette action est irréversible."
                    )
                )
            },
            confirmButton = {
                Button(onClick = {
                    confirmReset = false
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onResetAll()
                }) { Text(tr("Delete everything", "حذف كل شيء", "Alles löschen", "Tout supprimer"), color = ExpenseRed) }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text(tr("Cancel", "إلغاء", "Abbrechen", "Annuler")) } }
        )
    }
}

@Composable
private fun SmallSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 14.sp)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun RulesAndTestScreen(
    rules: List<ParserRuleEntity>,
    testResult: ParseOutcome?,
    rulePreview: List<String>? = null,
    onPreviewRule: (ParserRuleEntity) -> Unit = {},
    onClearPreview: () -> Unit = {},
    onRunTest: (String, String, String) -> Unit,
    onSaveRule: (ParserRuleEntity) -> Unit,
    onDeleteRule: (ParserRuleEntity) -> Unit,
    onBack: () -> Unit
) {
    var sender by remember { mutableStateOf("CIB") }
    var sampleText by remember { mutableStateOf("Your card ending with 1234 was debited EGP 250.00 at Talabat.") }
    var showAddRule by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") }
                Text("Rules & Test", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButton(onClick = { showAddRule = true }) { Icon(Icons.Outlined.Add, contentDescription = "Add rule") }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Test Any SMS / Notification", fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = sender, onValueChange = { sender = it }, label = { Text("Sender / App Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sampleText, onValueChange = { sampleText = it }, label = { Text("Message Text") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                    Button(onClick = { onRunTest(sender, sampleText, "") }, modifier = Modifier.fillMaxWidth()) {
                        Text("Test Parse")
                    }
                    testResult?.let { res ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            val summary = when (res) {
                                is ParseOutcome.Ignored -> "IGNORED: ${res.reason}"
                                is ParseOutcome.Matched -> buildString {
                                    appendLine("MATCHED: ${res.type.name} • ${formatEgp(res.amount)}")
                                    appendLine("Bank: ${res.bankName} | Merchant: ${res.merchant}")
                                    appendLine("Category: ${res.category} | Last4: ${res.last4 ?: "none"}")
                                    append("Account: ${res.matchedAccountName ?: "Default bank account"}")
                                }
                            }
                            Text(summary, modifier = Modifier.padding(12.dp), fontSize = 13.sp)
                        }
                    }
                }
            }
        }
        item {
            Text("Bank Keyword Rules (${rules.size})", fontWeight = FontWeight.Bold)
        }
        items(rules, key = { it.id }) { rule ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(rule.bankName, fontWeight = FontWeight.Bold)
                        Text("Senders: ${rule.senderPatterns}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                    Switch(checked = rule.enabled, onCheckedChange = { onSaveRule(rule.copy(enabled = it)) })
                    IconButton(onClick = { onDeleteRule(rule) }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    if (showAddRule) {
        var bankName by remember { mutableStateOf("") }
        var senders by remember { mutableStateOf("") }
        var debit by remember { mutableStateOf(EgyptianPresets.defaultDebitKeywords) }
        var credit by remember { mutableStateOf(EgyptianPresets.defaultCreditKeywords) }

        FullScreenFormDialog(
            title = "New Bank Rule",
            confirmLabel = "Save Rule",
            onDismiss = { showAddRule = false; onClearPreview() },
            onConfirm = {
                if (bankName.isBlank()) return@FullScreenFormDialog
                onSaveRule(
                    ParserRuleEntity(
                        bankName = bankName,
                        senderPatterns = senders,
                        debitKeywords = debit,
                        creditKeywords = credit,
                        ignoreKeywords = EgyptianPresets.defaultIgnoreKeywords
                    )
                )
                onClearPreview()
                showAddRule = false
            }
        ) {
            OutlinedTextField(value = bankName, onValueChange = { bankName = it }, label = { Text("Bank Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = senders, onValueChange = { senders = it }, label = { Text("Sender Aliases (comma)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = debit, onValueChange = { debit = it }, label = { Text("Debit Keywords") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = credit, onValueChange = { credit = it }, label = { Text("Credit Keywords") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            OutlinedButton(
                onClick = {
                    onPreviewRule(
                        ParserRuleEntity(
                            bankName = bankName.ifBlank { "Preview" },
                            senderPatterns = senders,
                            debitKeywords = debit,
                            creditKeywords = credit,
                            ignoreKeywords = EgyptianPresets.defaultIgnoreKeywords
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Preview on last 500 SMS") }
            rulePreview?.let { hits ->
                Text(
                    if (hits.isEmpty()) "0 matches in last 500 SMS."
                    else "Matched ${hits.size} SMS:\n" + hits.take(5).joinToString("\n"),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}


@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun ExportSheetDialog(
    cycleStartMillis: Long,
    onDismiss: () -> Unit,
    onExport: (Boolean, String) -> Unit
) {
    var currentCycle by remember { mutableStateOf(true) }
    var format by remember { mutableStateOf("HTML") }
    val dateFmt = remember { java.text.SimpleDateFormat("d MMM yyyy", java.util.Locale.US) }
    val rangeText = if (cycleStartMillis > 0L) {
        "${dateFmt.format(java.util.Date(cycleStartMillis))} - ${dateFmt.format(java.util.Date())}"
    } else ""
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                tr("Export Expenses", "تصدير المصروفات", "Ausgaben exportieren", "Exporter les dépenses"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            ExportRadioCard(
                selected = currentCycle,
                title = tr("Current month", "الشهر الحالي", "Aktueller Monat", "Mois actuel"),
                subtitle = rangeText,
                onClick = { currentCycle = true }
            )
            ExportRadioCard(
                selected = !currentCycle,
                title = tr("All expenses", "كل المصروفات", "Alle Ausgaben", "Toutes les dépenses"),
                subtitle = tr("Every transaction recorded", "كل المعاملات المسجلة", "Alle erfassten Transaktionen", "Toutes les transactions"),
                onClick = { currentCycle = false }
            )
            Spacer(Modifier.height(4.dp))
            listOf(
                Triple("HTML", Icons.Outlined.Description, tr("HTML report", "تقرير HTML", "HTML-Bericht", "Rapport HTML")),
                Triple("CSV", Icons.Outlined.TableChart, tr("CSV spreadsheet", "جدول CSV", "CSV-Tabelle", "Tableur CSV")),
                Triple("PDF", Icons.Outlined.PictureAsPdf, "PDF")
            ).forEach { (value, icon, label) ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { format = value }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Text(label, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Icon(
                        if (format == value) Icons.Outlined.RadioButtonChecked
                        else Icons.Outlined.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (format == value) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = { onExport(currentCycle, format) },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(tr("Export", "صدّر", "Exportieren", "Exporter"), fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ExportRadioCard(selected: Boolean, title: String, subtitle: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            if (selected) 1.5.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold)
                if (subtitle.isNotBlank()) {
                    Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Icon(
                if (selected) Icons.Outlined.RadioButtonChecked else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

package com.masarifi.app.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.masarifi.app.domain.parseMoneyToPiasters
import com.masarifi.app.domain.roundToPiasters
import com.masarifi.app.domain.toMoneyInputText
import com.masarifi.app.data.model.CommitmentEntity
import com.masarifi.app.data.model.TransactionEntity
import com.masarifi.app.domain.detectSubscriptions
import com.masarifi.app.data.model.CommitmentKind
import com.masarifi.app.data.model.EgyptianPresets
import com.masarifi.app.data.model.ServicePreset
import com.masarifi.app.ui.IncomeGreen
import com.masarifi.app.ui.addMonthsMillis
import com.masarifi.app.ui.formatDayMonthYear
import com.masarifi.app.ui.formatEgp
import com.masarifi.app.ui.tr
import com.masarifi.app.ui.formatMonthYear

@Composable
fun CommitmentsScreen(
    commitments: List<CommitmentEntity>,
    transactions: List<TransactionEntity> = emptyList(),
    paidKeysCsv: String = "",
    pausedIdsCsv: String = "",
    onTogglePaid: (String) -> Unit = {},
    onTogglePaused: (Long) -> Unit = {},
    onSave: (CommitmentEntity) -> Unit,
    onDelete: (CommitmentEntity) -> Unit
) {
    val paidSet = remember(paidKeysCsv) {
        paidKeysCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }
    val pausedSet = remember(pausedIdsCsv) {
        pausedIdsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }
    val currentMonthTag = remember {
        val cal = java.util.Calendar.getInstance()
        "${cal.get(java.util.Calendar.YEAR)}-${cal.get(java.util.Calendar.MONTH) + 1}"
    }
    var mode by remember { mutableStateOf("list") }
    var simpleDialogKind by remember { mutableStateOf<CommitmentKind?>(null) }
    var simpleDialogPreset by remember { mutableStateOf<ServicePreset?>(null) }
    val ctx = LocalContext.current
    val haptic = LocalHapticFeedback.current

    BackHandler(enabled = mode != "list") {
        mode = "list"
    }

    when (mode) {
        "chooser" -> WhatAreYouAddingScreen(
            onClose = { mode = "list" },
            onSelect = { kind ->
                when (kind) {
                    CommitmentKind.SUBSCRIPTION -> mode = "subscription"
                    CommitmentKind.INSTALLMENT -> mode = "installment"
                    CommitmentKind.GAM3EYA -> mode = "gam3eya"
                    else -> {
                        simpleDialogPreset = null
                        simpleDialogKind = kind
                    }
                }
            }
        )
        "subscription" -> PresetGridScreen(
            title = "Add a subscription",
            presets = EgyptianPresets.subscriptions,
            headerContent = null,
            onClose = { mode = "list" },
            onPick = { preset ->
                simpleDialogPreset = preset
                simpleDialogKind = CommitmentKind.SUBSCRIPTION
            }
        )
        "installment" -> PresetGridScreen(
            title = "Add Installment",
            presets = EgyptianPresets.installmentProviders,
            headerContent = {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .clickable {
                            simpleDialogPreset = ServicePreset("Custom Installment", "Installments", 0xFF64748B, "+")
                            simpleDialogKind = CommitmentKind.INSTALLMENT
                        },
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("No provider", fontWeight = FontWeight.Bold)
                        Text(
                            "Rent, a loan from a friend, anything else",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            onClose = { mode = "list" },
            onPick = { preset ->
                if (preset.name == "Gam3iya") mode = "gam3eya"
                else {
                    simpleDialogPreset = preset
                    simpleDialogKind = CommitmentKind.INSTALLMENT
                }
            }
        )
        "gam3eya" -> AddGam3eyaScreen(
            onBack = { mode = "list" },
            onSave = {
                onSave(it)
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                Toast.makeText(ctx, "Gam3eya saved ✓", Toast.LENGTH_SHORT).show()
                mode = "list"
            }
        )
        else -> {
            val outgoing = commitments
                .filter { !it.kind.isIncoming }
                .sortedBy { c -> if (c.id.toString() in pausedSet) 999 else daysUntilDue(c.dueDay) }
            val incoming = commitments
                .filter { it.kind.isIncoming }
                .sortedBy { c -> daysUntilDue(c.dueDay) }
            val activeOut = outgoing.filter { it.id.toString() !in pausedSet }
            var showCalendar by remember { mutableStateOf(false) }
            var selectedDay by remember {
                mutableIntStateOf(java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_MONTH))
            }
            Scaffold(
                floatingActionButton = {
                    FloatingActionButton(onClick = { mode = "chooser" }) {
                        Icon(Icons.Outlined.Add, contentDescription = "Add commitment")
                    }
                }
            ) { padding ->
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .background(MaterialTheme.colorScheme.background),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                tr("Bills & Commitments", "الفواتير والالتزامات", "Rechnungen & Pflichten", "Factures et engagements"),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = !showCalendar,
                                    onClick = { showCalendar = false },
                                    label = { Text(tr("List", "قائمة", "Liste", "Liste")) }
                                )
                                FilterChip(
                                    selected = showCalendar,
                                    onClick = { showCalendar = true },
                                    label = { Text(tr("Calendar", "تقويم", "Kalender", "Calendrier")) }
                                )
                            }
                        }
                        val monthlyOutBurn = activeOut.sumOf { monthlyEquivalentEgp(it) }
                        val yearlyOutBurn = monthlyOutBurn * 12L
                        val monthlyInBurn = incoming.filter { it.id.toString() !in pausedSet }.sumOf { monthlyEquivalentEgp(it) }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${activeOut.size} ${tr("active", "نشط", "aktiv", "actifs")} • ${formatEgp(monthlyOutBurn)}/${tr("mo", "شهر", "Mon.", "mois")} (${formatEgp(yearlyOutBurn, showDecimals = false)}/${tr("yr", "سنة", "Jahr", "an")}) • ${tr("In", "دخل", "Ein", "Entrée")}: ${formatEgp(monthlyInBurn)}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                    }
                    if (showCalendar) {
                        item {
                            MonthlyCommitmentsCalendar(
                                commitments = commitments,
                                selectedDay = selectedDay,
                                onSelectDay = { selectedDay = it }
                            )
                        }
                        val dueThatDay = commitments.filter { it.dueDay == selectedDay }
                        item { SectionLabel("DUE ON DAY $selectedDay") }
                        if (dueThatDay.isEmpty()) {
                            item { EmptyHint("Nothing due on day $selectedDay.") }
                        } else {
                            items(dueThatDay, key = { it.id }) { c ->
                                val pKey = "${c.id}:$currentMonthTag"
                                CommitmentCard(c, pKey in paidSet, c.id.toString() in pausedSet, { onTogglePaid(pKey) }, { onTogglePaused(c.id) }, onDelete)
                            }
                        }
                    } else {
                        val detectedSubs = detectSubscriptions(transactions, commitments)
                        if (detectedSubs.isNotEmpty()) {
                            item { SectionLabel("DETECTED SUBSCRIPTIONS") }
                            items(detectedSubs, key = { "sub_${it.merchant}_${it.amount}" }) { sub ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f))
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                "Looks like monthly ${formatEgp(sub.amount, showDecimals = false)} to ${sub.merchant}",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                "Seen in ${sub.distinctMonths} months around day ${sub.typicalDueDay}",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Button(onClick = {
                                            onSave(
                                                CommitmentEntity(
                                                    kind = CommitmentKind.SUBSCRIPTION,
                                                    title = sub.merchant,
                                                    amount = sub.amount,
                                                    dueDay = sub.typicalDueDay,
                                                    colorHex = 0xFF0E7490
                                                )
                                            )
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            Toast.makeText(ctx, "Tracked ${sub.merchant} ✓", Toast.LENGTH_SHORT).show()
                                        }) { Text("Track", fontSize = 12.sp) }
                                    }
                                }
                            }
                        }
                        item { SectionLabel("MONEY GOING OUT (SOONEST DUE)") }
                        if (outgoing.isEmpty()) {
                            item { EmptyHint("Tap + to add subscriptions, installments, Gam3eya, or credit card bills.") }
                        } else {
                            items(outgoing, key = { it.id }) { c ->
                                val pKey = "${c.id}:$currentMonthTag"
                                CommitmentCard(c, pKey in paidSet, c.id.toString() in pausedSet, { onTogglePaid(pKey) }, { onTogglePaused(c.id) }, onDelete)
                            }
                        }
                        item { Spacer(Modifier.height(8.dp)); SectionLabel("MONEY COMING IN") }
                        if (incoming.isEmpty()) {
                            item { EmptyHint("Tap + to add your salary or bank certificates.") }
                        } else {
                            items(incoming, key = { it.id }) { c ->
                                val pKey = "${c.id}:$currentMonthTag"
                                CommitmentCard(c, pKey in paidSet, c.id.toString() in pausedSet, { onTogglePaid(pKey) }, { onTogglePaused(c.id) }, onDelete)
                            }
                        }
                    }
                }
            }
        }
    }

    simpleDialogKind?.let { kind ->
        SimpleCommitmentDialog(
            kind = kind,
            preset = simpleDialogPreset,
            onDismiss = { simpleDialogKind = null },
            onSave = {
                onSave(it)
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                Toast.makeText(ctx, "Saved ✓", Toast.LENGTH_SHORT).show()
                simpleDialogKind = null
                mode = "list"
            }
        )
    }
}

@Composable
private fun WhatAreYouAddingScreen(
    onClose: () -> Unit,
    onSelect: (CommitmentKind) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        IconButton(onClick = onClose) {
            Icon(Icons.Outlined.Close, contentDescription = "Close")
        }
        Text(
            "What are you adding?",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
        )
        Spacer(Modifier.height(14.dp))
        SectionLabel("MONEY GOING OUT")
        Spacer(Modifier.height(8.dp))
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column {
                AddOptionRow("Subscription or bill", "Netflix, rent, internet", Icons.Outlined.Sync, Color(0xFF475569)) {
                    onSelect(CommitmentKind.SUBSCRIPTION)
                }
                AddOptionRow("Installment", "ValU, a phone, a card plan", Icons.Outlined.Layers, Color(0xFF0E7490)) {
                    onSelect(CommitmentKind.INSTALLMENT)
                }
                AddOptionRow("Gam3eya", "Your circle and your turn", Icons.Outlined.Group, Color(0xFFDB2777)) {
                    onSelect(CommitmentKind.GAM3EYA)
                }
                AddOptionRow("Credit card", "Its bill shows up here every month", Icons.Outlined.CreditCard, Color(0xFF4F46E5)) {
                    onSelect(CommitmentKind.CREDIT_CARD_BILL)
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        SectionLabel("MONEY COMING IN")
        Spacer(Modifier.height(8.dp))
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column {
                AddOptionRow("Salary or income", "Money that repeats", Icons.Outlined.Payments, IncomeGreen) {
                    onSelect(CommitmentKind.SALARY)
                }
                AddOptionRow("Bank certificate", "Interest paid on a schedule", Icons.Outlined.WorkspacePremium, Color(0xFF0F766E)) {
                    onSelect(CommitmentKind.BANK_CERTIFICATE)
                }
            }
        }
    }
}

@Composable
private fun AddOptionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint)
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        }
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PresetGridScreen(
    title: String,
    presets: List<ServicePreset>,
    headerContent: (@Composable () -> Unit)?,
    onClose: () -> Unit,
    onPick: (ServicePreset) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, presets) {
        if (query.isBlank()) presets else presets.filter { it.name.contains(query, ignoreCase = true) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) { Icon(Icons.Outlined.Close, contentDescription = "Close") }
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            placeholder = { Text("Search services...") },
            shape = RoundedCornerShape(18.dp),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        )
        headerContent?.invoke()
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filtered) { preset ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { onPick(preset) }
                ) {
                    ServiceLogoBadge(
                        name = preset.name,
                        badge = preset.badge,
                        colorHex = preset.colorHex,
                        sizeDp = 56
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        preset.name,
                        fontSize = 11.sp,
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun AddGam3eyaScreen(
    onBack: () -> Unit,
    onSave: (CommitmentEntity) -> Unit
) {
    var name by remember { mutableStateOf("Gam3iya") }
    var shareText by remember { mutableStateOf("") }
    var months by remember { mutableIntStateOf(10) }
    var turn by remember { mutableIntStateOf(1) }
    var collected by remember { mutableStateOf(false) }
    val startMillis = remember { System.currentTimeMillis() }
    val turnMillis = remember(turn, startMillis) { addMonthsMillis(startMillis, (turn - 1).coerceAtLeast(0)) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") }
        Text("Add a gam3eya", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Savings, not spending. Keeps track of your turn.", color = MaterialTheme.colorScheme.onSurfaceVariant)

        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
            value = shareText,
            onValueChange = { shareText = it },
            label = { Text("Your share each month (EGP)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth()
        )
        StepperRow("How many months", "$months months", { if (months > 2) { months--; if (turn > months) turn = months } }, { months++ })
        Text("First payment: ${formatDayMonthYear(startMillis)}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        StepperRow("Your turn", "Month $turn • ${formatMonthYear(turnMillis)}", { if (turn > 1) turn-- }, { if (turn < months) turn++ })
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Did you collect it?", fontWeight = FontWeight.Medium)
            Switch(checked = collected, onCheckedChange = { collected = it })
        }
        Spacer(Modifier.weight(1f))
        Button(
            onClick = {
                val share = parseMoneyToPiasters(shareText) ?: return@Button
                onSave(
                    CommitmentEntity(
                        kind = CommitmentKind.GAM3EYA,
                        title = name.ifBlank { "Gam3eya" },
                        provider = "Gam3eya",
                        amount = share,
                        totalMonths = months,
                        startDateMillis = startMillis,
                        gam3eyaTurn = turn,
                        gam3eyaCollected = collected,
                        colorHex = 0xFFDB2777
                    )
                )
            },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Save gam3eya")
        }
    }
}

@Composable
private fun StepperRow(label: String, valueText: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    Column {
        Text(label, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        Spacer(Modifier.height(6.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onMinus) { Icon(Icons.Outlined.Remove, contentDescription = "Decrease") }
                Text(valueText, fontWeight = FontWeight.Bold)
                IconButton(onClick = onPlus) { Icon(Icons.Outlined.Add, contentDescription = "Increase") }
            }
        }
    }
}

@Composable
private fun SimpleCommitmentDialog(
    kind: CommitmentKind,
    preset: ServicePreset?,
    onDismiss: () -> Unit,
    onSave: (CommitmentEntity) -> Unit
) {
    var title by remember { mutableStateOf(preset?.name ?: kind.label) }
    var amountText by remember { mutableStateOf("") }
    var dueDayText by remember { mutableStateOf("1") }
    var monthsText by remember { mutableStateOf(if (kind == CommitmentKind.INSTALLMENT) "12" else "") }
    var rateText by remember { mutableStateOf(if (kind == CommitmentKind.BANK_CERTIFICATE) "23.5" else "") }
    var currency by remember { mutableStateOf("EGP") }
    var fxRateText by remember { mutableStateOf("1.0") }
    var cycle by remember { mutableStateOf("MONTHLY") }
    var whoAdds by remember { mutableStateOf("SMS") }
    var remindDays by remember { mutableStateOf("1") }
    var note by remember { mutableStateOf("") }

    FullScreenFormDialog(
        title = "Add ${kind.label}",
        confirmLabel = "Save",
        onDismiss = onDismiss,
        onConfirm = {
            val rawAmount = parseMoneyToPiasters(amountText) ?: return@FullScreenFormDialog
            val annualRate = rateText.toDoubleOrNull() ?: 0.0
            val amount = if (kind == CommitmentKind.BANK_CERTIFICATE && annualRate > 0.0) {
                val divisor = when (cycle) {
                    "WEEKLY" -> 52.0
                    "QUARTERLY" -> 4.0
                    "YEARLY" -> 1.0
                    else -> 12.0
                }
                roundToPiasters(rawAmount / 100.0 * (annualRate / 100.0) / divisor)
            } else rawAmount
            val dueDay = (dueDayText.toIntOrNull() ?: 1).coerceIn(1, 28)
            val rate = if (currency == "EGP") 1.0 else (fxRateText.toDoubleOrNull() ?: 1.0)
            onSave(
                CommitmentEntity(
                    kind = kind,
                    title = title.ifBlank { kind.label },
                    provider = preset?.name ?: "",
                    amount = amount,
                    dueDay = dueDay,
                    totalMonths = monthsText.toIntOrNull() ?: 0,
                    interestRate = rateText.toDoubleOrNull() ?: 0.0,
                    colorHex = preset?.colorHex ?: 0xFF0E7490,
                    billingCycle = cycle,
                    whoAdds = whoAdds,
                    remindDaysBefore = remindDays.toIntOrNull() ?: 1,
                    currency = currency,
                    exchangeRate = rate,
                    note = note
                )
            )
        }
    ) {
        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
            value = amountText,
            onValueChange = { amountText = it },
            label = { Text(if (kind == CommitmentKind.BANK_CERTIFICATE) "Principal ($currency)" else "Amount ($currency)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (kind == CommitmentKind.SUBSCRIPTION || kind == CommitmentKind.BANK_CERTIFICATE || kind == CommitmentKind.SALARY) {
            Text("CURRENCY", fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(EgyptianPresets.supportedCurrencies) { cur ->
                    androidx.compose.material3.FilterChip(selected = currency == cur, onClick = { currency = cur }, label = { Text(cur) })
                }
            }
            if (currency != "EGP") {
                OutlinedTextField(
                    value = fxRateText,
                    onValueChange = { fxRateText = it },
                    label = { Text("1 $currency in EGP") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Text("BILLING CYCLE", fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("WEEKLY", "MONTHLY", "QUARTERLY", "YEARLY")) { c ->
                    androidx.compose.material3.FilterChip(selected = cycle == c, onClick = { cycle = c }, label = { Text(c.lowercase().replaceFirstChar { it.uppercase() }) })
                }
            }
            Text("WHO ADDS IT?", fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("ME" to "Me", "SMS" to "Bank SMS", "AUTO" to "Poundy")) { (k, label) ->
                    androidx.compose.material3.FilterChip(selected = whoAdds == k, onClick = { whoAdds = k }, label = { Text(label) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = dueDayText,
                    onValueChange = { dueDayText = it.filter(Char::isDigit).take(2) },
                    label = { Text("Day (1-28)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = remindDays,
                    onValueChange = { remindDays = it.filter(Char::isDigit).take(1) },
                    label = { Text("Remind days") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            OutlinedTextField(
                value = dueDayText,
                onValueChange = { dueDayText = it.filter(Char::isDigit).take(2) },
                label = { Text("Day of month (1-28)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (kind == CommitmentKind.INSTALLMENT) {
            OutlinedTextField(
                value = monthsText,
                onValueChange = { monthsText = it.filter(Char::isDigit) },
                label = { Text("Remaining months") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (kind == CommitmentKind.BANK_CERTIFICATE) {
            OutlinedTextField(
                value = rateText,
                onValueChange = { rateText = it },
                label = { Text("Annual Interest Rate (%)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            val principal = parseMoneyToPiasters(amountText) ?: 0L
            val annualRate = rateText.toDoubleOrNull() ?: 0.0
            val divisor = when (cycle) {
                "WEEKLY" -> 52.0
                "QUARTERLY" -> 4.0
                "YEARLY" -> 1.0
                else -> 12.0
            }
            if (principal > 0 && annualRate > 0) {
                Text(
                    "Payout per ${cycle.lowercase()}: ${formatEgp(roundToPiasters(principal / 100.0 * (annualRate / 100.0) / divisor))}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = IncomeGreen
                )
            }
        }
        OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Notes (optional)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun CommitmentCard(
    c: CommitmentEntity,
    isPaidThisMonth: Boolean,
    isPaused: Boolean,
    onTogglePaid: () -> Unit,
    onTogglePaused: () -> Unit,
    onDelete: (CommitmentEntity) -> Unit
) {
    val today = remember { java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_MONTH) }
    val isOverdue = !c.kind.isIncoming && !isPaused && !isPaidThisMonth && c.dueDay < today
    val countdown = remember(c.dueDay) { dueCountdownLabel(c.dueDay) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (isPaused) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
        shadowElevation = if (isPaused) 0.dp else 1.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ServiceLogoBadge(
                    name = c.provider.ifBlank { c.title },
                    badge = c.title.take(2).uppercase(),
                    colorHex = c.colorHex,
                    sizeDp = 40
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(c.title, fontWeight = FontWeight.Bold)
                    val detail = when (c.kind) {
                        CommitmentKind.GAM3EYA -> "Turn ${c.gam3eyaTurn}/${c.totalMonths} • ${if (c.gam3eyaCollected) "Collected" else "Waiting"}"
                        CommitmentKind.INSTALLMENT -> "Due day ${c.dueDay} • ${c.totalMonths} mo left"
                        CommitmentKind.BANK_CERTIFICATE -> "Payout day ${c.dueDay} • ${c.interestRate}%"
                        else -> "${c.billingCycle.lowercase().replaceFirstChar { it.uppercase() }} • Day ${c.dueDay}"
                    }
                    Text(detail, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    val statusLabel = when {
                        isPaused -> "Paused (excluded from burn)"
                        isPaidThisMonth -> "Paid this month ✓"
                        isOverdue -> "Overdue (was due day ${c.dueDay})"
                        else -> countdown
                    }
                    val statusColor = when {
                        isPaused -> MaterialTheme.colorScheme.onSurfaceVariant
                        isPaidThisMonth -> IncomeGreen
                        isOverdue -> Color(0xFFDC2626)
                        else -> MaterialTheme.colorScheme.primary
                    }
                    Text(
                        statusLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = statusColor
                    )
                }
                Text(
                    if (c.currency == "EGP") formatEgp(c.amount) else "${formatEgp(c.amountInEgp)} (${c.amount.toMoneyInputText()} ${c.currency})",
                    fontWeight = FontWeight.Bold,
                    color = when {
                        isPaused -> MaterialTheme.colorScheme.onSurfaceVariant
                        c.kind.isIncoming -> IncomeGreen
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )
                IconButton(onClick = { onDelete(c) }) {
                    Icon(Icons.Outlined.Delete, contentDescription = "Delete", modifier = Modifier.size(18.dp))
                }
            }
            if (!c.kind.isIncoming) {
                Spacer(Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onTogglePaused) {
                        Text(if (isPaused) "Resume" else "Pause", fontSize = 12.sp)
                    }
                    if (!isPaused) {
                        TextButton(onClick = onTogglePaid) {
                            Text(if (isPaidThisMonth) "Undo Paid" else "Mark Paid", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

private fun monthlyEquivalentEgp(c: CommitmentEntity): Long = when (c.billingCycle.uppercase()) {
    "WEEKLY" -> roundToPiasters(c.amountInEgp / 100.0 * 4.333)
    "QUARTERLY" -> roundToPiasters(c.amountInEgp / 100.0 / 3.0)
    "YEARLY" -> roundToPiasters(c.amountInEgp / 100.0 / 12.0)
    else -> c.amountInEgp
}

private fun daysUntilDue(dueDay: Int): Int {
    val cal = java.util.Calendar.getInstance()
    val today = cal.get(java.util.Calendar.DAY_OF_MONTH)
    val maxDay = cal.getActualMaximum(java.util.Calendar.DAY_OF_MONTH)
    val target = dueDay.coerceIn(1, maxDay)
    return if (target >= today) target - today else (maxDay - today) + target
}

private fun dueCountdownLabel(dueDay: Int): String = when (val days = daysUntilDue(dueDay)) {
    0 -> "Due today"
    1 -> "Due tomorrow"
    else -> "In $days days"
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun EmptyHint(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Text(
            text,
            modifier = Modifier.padding(14.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun MonthlyCommitmentsCalendar(
    commitments: List<CommitmentEntity>,
    selectedDay: Int,
    onSelectDay: (Int) -> Unit
) {
    val cal = remember { java.util.Calendar.getInstance() }
    val daysInMonth = remember { cal.getActualMaximum(java.util.Calendar.DAY_OF_MONTH) }
    val monthTitle = remember { formatMonthYear(cal.timeInMillis) }
    val firstDayOffset = remember {
        (cal.clone() as java.util.Calendar).apply {
            set(java.util.Calendar.DAY_OF_MONTH, 1)
        }.get(java.util.Calendar.DAY_OF_WEEK) - 1
    }
    val byDay = remember(commitments) { commitments.groupBy { it.dueDay } }

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(monthTitle, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                    Text(
                        d,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            val totalCells = firstDayOffset + daysInMonth
            val rows = (totalCells + 6) / 7
            for (r in 0 until rows) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (c in 0 until 7) {
                        val day = r * 7 + c - firstDayOffset + 1
                        if (day !in 1..daysInMonth) {
                            Spacer(Modifier.weight(1f))
                        } else {
                            val itemsOnDay = byDay[day].orEmpty()
                            val isSelected = day == selectedDay
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                    .clickable { onSelectDay(day) }
                                    .padding(vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    day.toString(),
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected || itemsOnDay.isNotEmpty()) FontWeight.Bold else FontWeight.Normal
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    itemsOnDay.take(3).forEach { item ->
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(if (item.kind.isIncoming) IncomeGreen else Color(item.colorHex))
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
}

@Composable
private fun ServiceLogoBadge(name: String, badge: String, colorHex: Long, sizeDp: Int) {
    val context = LocalContext.current
    val key = remember(name) {
        name.lowercase().replace("+", "").replace("&", "").trim().replace(Regex("\\s+"), "_")
    }
    val resId = remember(key) {
        context.resources.getIdentifier("svc_$key", "drawable", context.packageName)
    }
    if (resId != 0) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = name,
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape((sizeDp * 0.28f).dp))
                .background(Color.White)
                .padding((sizeDp * 0.1f).dp)
        )
    } else {
        Box(
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape((sizeDp * 0.28f).dp))
                .background(Color(colorHex)),
            contentAlignment = Alignment.Center
        ) {
            Text(badge, color = Color.White, fontWeight = FontWeight.Bold, fontSize = (sizeDp * 0.3f).sp)
        }
    }
}

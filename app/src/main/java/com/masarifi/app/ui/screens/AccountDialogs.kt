package com.masarifi.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.platform.LocalContext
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material.icons.outlined.Close
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Wallet
import androidx.compose.material.icons.outlined.CardMembership
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material.icons.outlined.Diamond
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.masarifi.app.domain.parseMoneyToPiasters
import com.masarifi.app.domain.roundToPiasters
import com.masarifi.app.domain.toMoneyInputText
import com.masarifi.app.data.model.AccountEntity
import com.masarifi.app.data.model.AccountType
import com.masarifi.app.data.model.EgyptianPresets
import com.masarifi.app.ui.ExpenseRed
import com.masarifi.app.ui.IncomeGreen
import com.masarifi.app.ui.formatEgp
import com.masarifi.app.ui.tr

@Composable
fun AddEditAccountDialog(
    initial: AccountEntity?,
    presetLast4: String = "",
    atmToCashWallet: Boolean = false,
    onAtmToCashChange: (Boolean) -> Unit = {},
    autoInstapayFee: Boolean = false,
    onAutoInstapayFeeChange: (Boolean) -> Unit = {},
    onDismiss: () -> Unit,
    onSave: (AccountEntity) -> Unit
) {
    var selectedPreset by remember {
        mutableStateOf(
            EgyptianPresets.banks.firstOrNull { it.key == initial?.bankKey } ?: EgyptianPresets.banks.first()
        )
    }
    var name by remember { mutableStateOf(initial?.name ?: selectedPreset.name) }
    var type by remember { mutableStateOf(initial?.type ?: selectedPreset.defaultType) }
    var pickingType by remember { mutableStateOf(initial == null) }
    var balanceText by remember { mutableStateOf(initial?.balance?.toMoneyInputText() ?: "") }
    var limitText by remember { mutableStateOf(initial?.creditLimit?.takeIf { it > 0L }?.toMoneyInputText() ?: "") }
    var last4 by remember { mutableStateOf(initial?.last4 ?: presetLast4) }
    var aliases by remember { mutableStateOf(initial?.senderAliases ?: selectedPreset.senderAliases) }
    var excludeFromTotal by remember { mutableStateOf(initial?.excludeFromTotal ?: false) }
    var gramsText by remember { mutableStateOf("") }
    var pricePerGramText by remember { mutableStateOf("") }
    var purity by remember(type) { mutableStateOf(if (type == AccountType.SILVER) "925" else "21K") }
    var certRateText by remember { mutableStateOf("21.5") }
    var assetSubtype by remember { mutableStateOf("Stocks / Crypto") }
    var annualChangeText by remember { mutableStateOf("") }
    var changeIsUp by remember { mutableStateOf(true) }
    var billDayText by remember { mutableStateOf("") }
    var dueDayText by remember { mutableStateOf("") }
    var minPayPctText by remember { mutableStateOf("5") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                // Full-screen header with Back, Title, and Close
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!pickingType && initial == null) {
                        IconButton(onClick = { pickingType = true }) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                        }
                    } else {
                        Spacer(Modifier.width(12.dp))
                    }
                    Text(
                        when {
                            initial != null -> tr("Edit Account", "تعديل الحساب", "Konto bearbeiten", "Modifier le compte")
                            pickingType -> tr("What are you adding?", "ماذا تريد إضافته؟", "Was möchtest du hinzufügen?", "Que souhaitez-vous ajouter ?")
                            else -> tr("Almost there", "خطوة أخيرة", "Fast fertig", "Presque terminé")
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close")
                    }
                }
                // Subtle 2-step progress indicator
                if (initial == null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (!pickingType) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                        )
                    }
                }

                if (pickingType) {
                    val pickType: (AccountType) -> Unit = { t ->
                        type = t
                        val firstInGroup = EgyptianPresets.banks.firstOrNull {
                            when (t) {
                                AccountType.BANK -> it.defaultType == AccountType.BANK
                                AccountType.CREDIT_CARD -> it.defaultType == AccountType.BANK || it.defaultType == AccountType.CREDIT_CARD
                                else -> it.defaultType == t
                            }
                        }
                        if (firstInGroup != null) {
                            selectedPreset = firstInGroup
                            name = firstInGroup.name
                            aliases = firstInGroup.senderAliases
                        }
                        pickingType = false
                    }
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 80.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Text(
                                tr("ACCOUNTS", "الحسابات", "KONTEN", "COMPTES"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                            )
                        }
                        item { AccountTypeOptionCard("Debit Card", "A debit card or bank transfer account", Color(0xFF0E7490), Icons.Outlined.Wallet) { pickType(AccountType.BANK) } }
                        item { AccountTypeOptionCard("Credit Card", "Tracks spending against a credit limit", Color(0xFF0369A1), Icons.Outlined.CreditCard) { pickType(AccountType.CREDIT_CARD) } }
                        item { AccountTypeOptionCard("Cash", "No bank, no texts - you log it yourself", Color(0xFF059669), Icons.Outlined.Payments) { pickType(AccountType.CASH) } }
                        item { AccountTypeOptionCard("E-wallet", "Vodafone Cash, Orange Cash, and similar", Color(0xFFDC2626), Icons.Outlined.PhoneAndroid) { pickType(AccountType.MOBILE_WALLET) } }
                        item { AccountTypeOptionCard("Prepaid / Digital Card", "Telda, Klivvr, Nexta, Payoneer, PayPal...", Color(0xFF7C3AED), Icons.Outlined.CardMembership) { pickType(AccountType.PREPAID) } }
                        item {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                tr("THINGS YOU OWN", "حاجات تملكها", "DINGE, DIE DU BESITZT", "CE QUE VOUS POSSÉDEZ"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        }
                        item { AccountTypeOptionCard("Property or investment", "Apartment, car, business, fund, stocks", Color(0xFF4F46E5), Icons.Outlined.Home) { pickType(AccountType.INVESTMENT) } }
                        item { AccountTypeOptionCard("Gold", "Bars or jewellery, valued at today's price", Color(0xFFD97706), Icons.Outlined.Diamond) { pickType(AccountType.GOLD) } }
                        item { AccountTypeOptionCard("Silver", "Bars, coins or jewellery", Color(0xFF64748B), Icons.Outlined.Diamond) { pickType(AccountType.SILVER) } }
                        item { AccountTypeOptionCard("Bank certificate", "Locked principal that pays interest on a schedule", Color(0xFF7C3AED), Icons.Outlined.WorkspacePremium) { pickType(AccountType.CERTIFICATE) } }
                    }
                    return@Column
                }

                val filteredPresets = remember(type) {
                    when (type) {
                        AccountType.BANK ->
                            EgyptianPresets.banks.filter { it.defaultType == AccountType.BANK }
                        AccountType.CREDIT_CARD ->
                            EgyptianPresets.banks.filter { it.defaultType == AccountType.BANK || it.defaultType == AccountType.CREDIT_CARD }
                        else ->
                            EgyptianPresets.banks.filter { it.defaultType == type }
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    var showBankPicker by remember { mutableStateOf(false) }
                    if (type != AccountType.CASH && type != AccountType.GOLD && type != AccountType.SILVER && type != AccountType.INVESTMENT) {
                        Text(
                            when (type) {
                                AccountType.BANK -> "Bank or app"
                                AccountType.CREDIT_CARD -> "Bank / Card Issuer"
                                AccountType.MOBILE_WALLET -> "Mobile Wallet"
                                AccountType.PREPAID -> "Prepaid Card"
                                else -> ""
                            },
                            fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showBankPicker = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BankLogoBadge(selectedPreset.key, selectedPreset.shortName, selectedPreset.colorHex, 36)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(selectedPreset.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text("Tap to change", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(">", color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                if (showBankPicker) {
                    var bankQuery by remember { mutableStateOf("") }
                    val popularKeys = setOf("nbe", "bm", "cib", "qnb", "bdc", "aaib", "alex", "instapay", "vfcash", "telda")
                    val intlKeys = setOf("payoneer", "paypal", "wise", "nsave", "revolut")
                    val matching = filteredPresets.filter {
                        bankQuery.isBlank() ||
                            it.name.contains(bankQuery, ignoreCase = true) ||
                            it.shortName.contains(bankQuery, ignoreCase = true)
                    }
                    val popular = matching.filter { it.key in popularKeys }
                    val more = matching.filter { it.key !in popularKeys && it.key !in intlKeys }.sortedBy { it.name }
                    val intl = matching.filter { it.key in intlKeys }.sortedBy { it.name }

                    Dialog(
                        onDismissRequest = { showBankPicker = false },
                        properties = DialogProperties(
                            usePlatformDefaultWidth = false,
                            decorFitsSystemWindows = false
                        )
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = MaterialTheme.colorScheme.background
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .statusBarsPadding()
                                    .navigationBarsPadding()
                                    .imePadding()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(start = 8.dp)) {
                                        Text(
                                            tr("Bank or app", "البنك أو التطبيق", "Bank oder App", "Banque ou appli"),
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            "${matching.size} option(s)",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { showBankPicker = false }) {
                                        Icon(Icons.Outlined.Close, contentDescription = "Close")
                                    }
                                }
                                OutlinedTextField(
                                    value = bankQuery,
                                    onValueChange = { bankQuery = it },
                                    placeholder = { Text(tr("Search bank, wallet, or app", "ابحث عن بنك أو محفظة أو تطبيق", "Bank, Wallet oder App suchen", "Rechercher banque, portefeuille ou appli")) },
                                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                                    trailingIcon = {
                                        if (bankQuery.isNotEmpty()) {
                                            IconButton(onClick = { bankQuery = "" }) {
                                                Icon(Icons.Outlined.Close, contentDescription = "Clear")
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp)
                                )
                                LazyColumn(
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 80.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (matching.isEmpty()) {
                                        item {
                                            Text(
                                                "No matching banks or apps.",
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(vertical = 24.dp, horizontal = 8.dp)
                                            )
                                        }
                                    }
                                    if (popular.isNotEmpty()) {
                                        item {
                                            Text(
                                                tr("POPULAR", "الأكثر استخداماً", "BELIEBT", "POPULAIRES"),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.8.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp, start = 4.dp)
                                            )
                                        }
                                        items(popular, key = { "pop_${it.key}" }) { preset ->
                                            BankPickerRow(preset, selected = preset.key == selectedPreset.key) {
                                                selectedPreset = preset
                                                name = preset.name
                                                if (initial == null) aliases = preset.senderAliases
                                                showBankPicker = false
                                            }
                                        }
                                    }
                                    if (more.isNotEmpty()) {
                                        item {
                                            Text(
                                                tr("MORE IN EGYPT", "بنوك أخرى في مصر", "WEITERE IN ÄGYPTEN", "PLUS EN ÉGYPTE"),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.8.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(top = 12.dp, bottom = 2.dp, start = 4.dp)
                                            )
                                        }
                                        items(more, key = { "more_${it.key}" }) { preset ->
                                            BankPickerRow(preset, selected = preset.key == selectedPreset.key) {
                                                selectedPreset = preset
                                                name = preset.name
                                                if (initial == null) aliases = preset.senderAliases
                                                showBankPicker = false
                                            }
                                        }
                                    }
                                    if (intl.isNotEmpty()) {
                                        item {
                                            Text(
                                                tr("INTERNATIONAL & FREELANCE", "دولي وفريلانس", "INTERNATIONAL & FREELANCE", "INTERNATIONAL & FREELANCE"),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.8.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(top = 12.dp, bottom = 2.dp, start = 4.dp)
                                            )
                                        }
                                        items(intl, key = { "intl_${it.key}" }) { preset ->
                                            BankPickerRow(preset, selected = preset.key == selectedPreset.key) {
                                                selectedPreset = preset
                                                name = preset.name
                                                if (initial == null) aliases = preset.senderAliases
                                                showBankPicker = false
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (initial != null || type == AccountType.INVESTMENT || type == AccountType.CERTIFICATE) {
                    if (type == AccountType.INVESTMENT) {
                        val subtypes = listOf("Stocks / Crypto", "Money Market Fund", "Apartment / Land", "Car", "Business", "Other Asset")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(subtypes) { s ->
                                FilterChip(
                                    selected = assetSubtype == s,
                                    onClick = { assetSubtype = s },
                                    label = { Text(s, fontSize = 11.sp) }
                                )
                            }
                        }
                        if (assetSubtype == "Stocks / Crypto") {
                            val quickTickers = listOf("CIB (COMI)", "Fawry (FWRY)", "Telecom Egypt", "EFG Holding", "TMG Holding", "Apple", "Tesla", "NVIDIA", "Bitcoin", "Ethereum")
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(quickTickers) { ticker ->
                                    FilterChip(
                                        selected = name == ticker,
                                        onClick = { name = ticker },
                                        label = { Text(ticker, fontSize = 11.sp) }
                                    )
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = {
                            Text(
                                when (type) {
                                    AccountType.CERTIFICATE -> "Certificate Name (e.g. NBE 27%)"
                                    AccountType.INVESTMENT -> "Asset Name ($assetSubtype)"
                                    else -> "Account Name"
                                }
                            )
                        },
                        singleLine = true
                    )
                }
                if (type == AccountType.INVESTMENT) {
                    OutlinedTextField(
                        value = annualChangeText,
                        onValueChange = { annualChangeText = it },
                        label = {
                            Text(
                                if (assetSubtype == "Money Market Fund") "Yearly return (%)"
                                else "Est. change % a year (optional)"
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    if (assetSubtype != "Money Market Fund") {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(selected = changeIsUp, onClick = { changeIsUp = true }, label = { Text("Up") })
                            FilterChip(selected = !changeIsUp, onClick = { changeIsUp = false }, label = { Text("Down") })
                        }
                    }
                    val v = parseMoneyToPiasters(balanceText) ?: 0L
                    val pct = annualChangeText.toDoubleOrNull() ?: 0.0
                    if (v > 0 && pct > 0) {
                        val yearlyPounds = v / 100.0 * (pct / 100.0) * if (changeIsUp || assetSubtype == "Money Market Fund") 1.0 else -1.0
                        val yearly = roundToPiasters(yearlyPounds)
                        Text(
                            "Est. ${if (yearly >= 0) "+" else ""}${formatEgp(yearly)} / yr (${formatEgp(roundToPiasters(yearlyPounds / 12.0))} / mo)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (yearly >= 0) IncomeGreen else ExpenseRed
                        )
                    }
                }
                if (type == AccountType.GOLD || type == AccountType.SILVER) {
                    val purityOptions = if (type == AccountType.GOLD) {
                        listOf("24K", "22K", "21K", "18K")
                    } else {
                        listOf("999", "925", "900", "800")
                    }
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(if (type == AccountType.GOLD) "Name (e.g. Family gold)" else "Name (e.g. Silver bar)") },
                        singleLine = true
                    )
                    Text(
                        if (type == AccountType.GOLD) "Karat (purity)" else "Purity",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(purityOptions) { opt ->
                            FilterChip(selected = purity == opt, onClick = { purity = opt }, label = { Text(opt) })
                        }
                    }
                    OutlinedTextField(
                        value = gramsText,
                        onValueChange = { gramsText = it },
                        label = { Text("Weight (grams)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = pricePerGramText,
                        onValueChange = { pricePerGramText = it },
                        label = { Text("Today's price per gram (EGP)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    val est = roundToPiasters((gramsText.toDoubleOrNull() ?: 0.0) * (pricePerGramText.toDoubleOrNull() ?: 0.0))
                    if (est > 0L) {
                        Text(
                            "Estimated value: ${formatEgp(est)}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (type == AccountType.GOLD) Color(0xFFD97706) else Color(0xFF475569)
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = balanceText,
                        onValueChange = { balanceText = it },
                        label = {
                            Text(
                                when (type) {
                                    AccountType.CREDIT_CARD -> "Available Balance (EGP)"
                                    AccountType.CERTIFICATE -> "Principal Amount (EGP)"
                                    else -> "Current Balance (EGP)"
                                }
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (type == AccountType.CERTIFICATE) {
                    OutlinedTextField(
                        value = certRateText,
                        onValueChange = { certRateText = it },
                        label = { Text("Annual Interest Rate (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    val p = parseMoneyToPiasters(balanceText) ?: 0L
                    val r = certRateText.toDoubleOrNull() ?: 0.0
                    if (p > 0 && r > 0) {
                        Text(
                            "Expected monthly payout: ${formatEgp(roundToPiasters(p / 100.0 * (r / 100.0) / 12.0))}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = IncomeGreen
                        )
                    }
                }
                if (type == AccountType.CREDIT_CARD) {
                    OutlinedTextField(
                        value = limitText,
                        onValueChange = { limitText = it },
                        label = { Text("Credit Limit (EGP)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = billDayText,
                            onValueChange = { billDayText = it.filter(Char::isDigit).take(2) },
                            label = { Text("Bill day") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = dueDayText,
                            onValueChange = { dueDayText = it.filter(Char::isDigit).take(2) },
                            label = { Text("Due day") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = minPayPctText,
                        onValueChange = { minPayPctText = it },
                        label = { Text("Minimum payment % (optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    val lim = parseMoneyToPiasters(limitText) ?: 0L
                    val avail = parseMoneyToPiasters(balanceText) ?: lim
                    val pct = minPayPctText.toDoubleOrNull() ?: 0.0
                    val spent = (lim - avail).coerceAtLeast(0L)
                    if (spent > 0 && pct > 0) {
                        Text(
                            "Est. min payment: ${formatEgp(roundToPiasters(spent / 100.0 * pct / 100.0))}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (type != AccountType.CASH && type != AccountType.GOLD && type != AccountType.SILVER && type != AccountType.INVESTMENT) {
                    OutlinedTextField(
                        value = last4,
                        onValueChange = { if (it.length <= 4) last4 = it.filter(Char::isDigit) },
                        label = { Text("Last 4 digits (for SMS matching)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = aliases,
                        onValueChange = { aliases = it },
                        label = { Text("Sender aliases (comma-separated)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (type == AccountType.CASH) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("ATM withdrawals land here", fontSize = 13.sp)
                        androidx.compose.material3.Switch(checked = atmToCashWallet, onCheckedChange = onAtmToCashChange)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Exclude from All Accounts", fontSize = 13.sp)
                    androidx.compose.material3.Switch(checked = excludeFromTotal, onCheckedChange = { excludeFromTotal = it })
                }
                if (type == AccountType.BANK) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Add InstaPay fee automatically", fontSize = 13.sp)
                            Text("0.1% (max 20 EGP)", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        androidx.compose.material3.Switch(checked = autoInstapayFee, onCheckedChange = onAutoInstapayFeeChange)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        val bal = if (type == AccountType.GOLD || type == AccountType.SILVER) {
                            roundToPiasters((gramsText.toDoubleOrNull() ?: 0.0) * (pricePerGramText.toDoubleOrNull() ?: 0.0))
                        } else {
                            parseMoneyToPiasters(balanceText) ?: 0L
                        }
                        val lim = parseMoneyToPiasters(limitText) ?: 0L
                        val finalName = when (type) {
                            AccountType.CASH -> name.ifBlank { "Cash" }
                            AccountType.GOLD -> "${name.ifBlank { "Gold" }} ($purity • ${gramsText.ifBlank { "0" }}g)"
                            AccountType.SILVER -> "${name.ifBlank { "Silver" }} ($purity • ${gramsText.ifBlank { "0" }}g)"
                            AccountType.INVESTMENT -> name.ifBlank { "Investment" }
                            AccountType.CERTIFICATE -> name.ifBlank { "Bank Certificate" }
                            else -> if (initial != null) name.ifBlank { selectedPreset.name } else selectedPreset.name
                        }
                        val finalColor = when (type) {
                            AccountType.GOLD -> 0xFFD97706
                            AccountType.SILVER -> 0xFF64748B
                            AccountType.CASH -> 0xFF0F766E
                            AccountType.INVESTMENT -> 0xFF4F46E5
                            AccountType.CERTIFICATE -> 0xFF7C3AED
                            else -> selectedPreset.colorHex
                        }
                        onSave(
                            AccountEntity(
                                id = initial?.id ?: 0L,
                                name = finalName,
                                bankKey = when (type) {
                                    AccountType.CASH -> "cash"
                                    AccountType.GOLD -> "gold"
                                    AccountType.SILVER -> "silver"
                                    AccountType.INVESTMENT -> "investment"
                                    AccountType.CERTIFICATE -> selectedPreset.key
                                    else -> selectedPreset.key
                                },
                                type = type,
                                balance = bal,
                                creditLimit = lim,
                                last4 = last4,
                                senderAliases = aliases,
                                colorHex = finalColor,
                                createdAt = initial?.createdAt ?: System.currentTimeMillis(),
                                excludeFromTotal = excludeFromTotal
                            )
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Text(
                        if (initial == null) tr("Create account", "إنشاء الحساب", "Konto erstellen", "Créer le compte")
                        else tr("Save changes", "حفظ التعديلات", "Änderungen speichern", "Enregistrer"),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(80.dp))
                }
            }
        }
    }
}


@Composable
private fun AccountTypeOptionCard(
    title: String,
    subtitle: String,
    tint: Color,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(">", color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun BankLogoBadge(bankKey: String, shortName: String, colorHex: Long, sizeDp: Int) {
    val context = LocalContext.current
    val resId = remember(bankKey) {
        if (bankKey.isBlank() || bankKey == "cash") 0
        else context.resources.getIdentifier("bank_$bankKey", "drawable", context.packageName)
    }
    if (resId != 0) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = shortName,
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape((sizeDp / 4).dp))
                .background(Color.White)
                .padding(3.dp)
        )
    } else {
        Box(
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape((sizeDp / 4).dp))
                .background(Color(colorHex).copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                shortName.take(3).uppercase(),
                color = Color(colorHex),
                fontWeight = FontWeight.Bold,
                fontSize = (sizeDp * 0.3f).sp
            )
        }
    }
}

@Composable
private fun BankPickerRow(
    preset: com.masarifi.app.data.model.BankPreset,
    selected: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        else MaterialTheme.colorScheme.surface,
        tonalElevation = if (selected) 0.dp else 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BankLogoBadge(preset.key, preset.shortName, preset.colorHex, 44)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(preset.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    preset.shortName,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (selected) {
                Text(
                    "Selected",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                Text(
                    ">",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

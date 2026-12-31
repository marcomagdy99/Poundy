package com.masarifi.app.data.model

data class BankPreset(
    val key: String,
    val name: String,
    val shortName: String,
    val defaultType: AccountType,
    val colorHex: Long,
    val senderAliases: String,
    val packageName: String = ""
)

data class ServicePreset(
    val name: String,
    val category: String,
    val colorHex: Long,
    val badge: String
)

object EgyptianPresets {
    val banks = listOf(
        // Major Egyptian Banks
        BankPreset("cib", "CIB", "CIB", AccountType.BANK, 0xFF0056A3, "CIB,CIB-Egypt,Commercial Int"),
        BankPreset("nbe", "NBE (Al Ahly)", "NBE", AccountType.BANK, 0xFF007A3D, "NBE,AlAhly,National Bank"),
        BankPreset("bm", "Banque Misr", "BM", AccountType.BANK, 0xFF8B1D41, "BanqueMisr,BM,Banque Misr"),
        BankPreset("bdc", "Banque du Caire", "BDC", AccountType.BANK, 0xFFEA580C, "BDC,Banque du Caire,CairoBank"),
        BankPreset("qnb", "QNB", "QNB", AccountType.BANK, 0xFF5C1E5E, "QNB,QNB Alahli,QNBEgypt"),
        BankPreset("alex", "AlexBank", "ALEX", AccountType.BANK, 0xFFF37021, "ALEXBANK,Alex Bank"),
        BankPreset("aaib", "AAIB", "AAIB", AccountType.BANK, 0xFF1E3A5F, "AAIB,Arab African"),
        BankPreset("hsbc", "HSBC", "HSBC", AccountType.BANK, 0xFFDB0011, "HSBC,HSBC EG"),
        BankPreset("adib", "ADIB Egypt", "ADIB", AccountType.BANK, 0xFF0F766E, "ADIB,Abu Dhabi Islamic"),
        BankPreset("adcb", "ADCB Egypt", "ADCB", AccountType.BANK, 0xFFB91C1C, "ADCB,ADCB Egypt"),
        BankPreset("fabmisr", "FABMISR", "FAB", AccountType.BANK, 0xFF1D4ED8, "FABMISR,FAB"),
        BankPreset("enbd", "Emirates NBD", "ENBD", AccountType.BANK, 0xFF1E40AF, "ENBD,Emirates NBD"),
        BankPreset("mashreq", "Mashreq / NEO", "MSQ", AccountType.BANK, 0xFFF97316, "Mashreq,MashreqNEO"),
        BankPreset("ca", "Credit Agricole", "CAE", AccountType.BANK, 0xFF047857, "CAE,CreditAgricole"),
        BankPreset("faisal", "Faisal Islamic Bank", "FIB", AccountType.BANK, 0xFF166534, "Faisal,FaisalBank,FIB"),
        BankPreset("albaraka", "Al Baraka Bank", "ABK", AccountType.BANK, 0xFF9F1239, "AlBaraka,Al Baraka"),
        BankPreset("saib", "SAIB Bank", "SAIB", AccountType.BANK, 0xFF0369A1, "SAIB,saib"),
        BankPreset("arabbank", "Arab Bank", "AB", AccountType.BANK, 0xFF0C4A6E, "ArabBank,Arab Bank"),
        BankPreset("hdb", "HDB (Housing & Dev)", "HDB", AccountType.BANK, 0xFF1D4ED8, "HDB,HDB-Egypt"),
        BankPreset("abc", "Bank ABC", "ABC", AccountType.BANK, 0xFF0E7490, "BankABC,ABC Egypt"),
        BankPreset("scb", "Suez Canal Bank", "SCB", AccountType.BANK, 0xFF0284C7, "SCB,SuezCanal"),
        BankPreset("egbank", "EG Bank", "EGB", AccountType.BANK, 0xFF4338CA, "EGBANK,EG Bank"),
        BankPreset("ebank", "EBank", "EB", AccountType.BANK, 0xFF0F172A, "EBank,EBE"),
        BankPreset("attijari", "Attijariwafa Bank", "AWB", AccountType.BANK, 0xFFD97706, "AWB,Attijariwafa"),
        BankPreset("midbank", "MIDBANK", "MID", AccountType.BANK, 0xFF2563EB, "MIDBANK"),
        BankPreset("kfh", "KFH / AUB Egypt", "KFH", AccountType.BANK, 0xFF065F46, "AUB,KFH,Ahli United"),
        BankPreset("nbk", "NBK Egypt", "NBK", AccountType.BANK, 0xFF1E3A8A, "NBK,NBK-Egypt"),
        BankPreset("abk", "ABK Egypt", "ABK", AccountType.BANK, 0xFF1E293B, "ABK,Al Ahli Kuwait"),
        BankPreset("abe", "Agricultural Bank of Egypt", "ABE", AccountType.BANK, 0xFF166534, "ABE,Agricultural Bank,البنك الزراعي"),
        BankPreset("aib", "Arab International Bank", "AIB", AccountType.BANK, 0xFF92400E, "AIB,Arab International"),
        BankPreset("banknxt", "Bank NXT", "NXT", AccountType.BANK, 0xFF0F766E, "Bank NXT,BankNXT,aiBANK"),
        BankPreset("citi", "Citi", "CITI", AccountType.BANK, 0xFF003B70, "Citi,Citibank"),
        BankPreset("ealb", "Egyptian Arab Land Bank", "EALB", AccountType.BANK, 0xFF1D4ED8, "EALB,Arab Land Bank,العقاري المصري"),
        BankPreset("idb", "IDB", "IDB", AccountType.BANK, 0xFFB91C1C, "IDB,Industrial Dev"),
        BankPreset("ub", "The United Bank (المصرف المتحد)", "UB", AccountType.BANK, 0xFF003DA5, "TheUnitedBank,United Bank,UBEG,المصرف المتحد,البنك المتحد"),
        // Instant Payments, Wallets & Fintech
        BankPreset("instapay", "InstaPay", "IP", AccountType.BANK, 0xFF5B21B6, "InstaPay,IPN", "com.egyptianbanks.instapay"),
        BankPreset("vfcash", "Vodafone Cash", "VF", AccountType.MOBILE_WALLET, 0xFFE60000, "VF-Cash,VF Cash,VFCash,VodafoneCash,Vodafone Cash,Vodafone,Ana Vodafone,فودافون كاش,فودافون"),
        BankPreset("orangecash", "Orange Cash", "OC", AccountType.MOBILE_WALLET, 0xFFFF6600, "OrangeCash,Orange Cash,Orange,اورنج كاش,اورانج كاش"),
        BankPreset("etisalatcash", "Etisalat Cash / e&", "EC", AccountType.MOBILE_WALLET, 0xFF6BBF22, "EtisalatCash,e& money,Etisalat,اتصالات كاش"),
        BankPreset("wecash", "WE Cash / WE Pay", "WE", AccountType.MOBILE_WALLET, 0xFF5B2C82, "WE Pay,WECash,WE-Cash,وي باي,وي كاش"),
        BankPreset("telda", "Telda", "TL", AccountType.PREPAID, 0xFF111827, "Telda", "app.telda.android"),
        BankPreset("klivvr", "Klivvr", "KL", AccountType.PREPAID, 0xFF00BFA5, "Klivvr", "com.klivvr.app"),
        BankPreset("nexta", "Nexta", "NX", AccountType.PREPAID, 0xFF6D28D9, "Nexta", "com.nexta.app"),
        BankPreset("yalla", "Yalla Card", "YL", AccountType.PREPAID, 0xFFDB2777, "Yalla,YallaPay"),
        BankPreset("fawry", "myFawry", "FW", AccountType.PREPAID, 0xFFFACC15, "Fawry,myFawry", "com.fawry.myfawry"),
        BankPreset("valu", "ValU", "VU", AccountType.CREDIT_CARD, 0xFFFF6B00, "ValU,valU"),
        BankPreset("khazna", "Khazna", "KH", AccountType.PREPAID, 0xFF1E3A8A, "Khazna,خزنة"),
        BankPreset("premiumcard", "Premium Card", "PM", AccountType.CREDIT_CARD, 0xFFB91C1C, "PremiumCard,Premium Card"),
        BankPreset("tru", "TRU", "TRU", AccountType.CREDIT_CARD, 0xFF3730A3, "TRU"),
        BankPreset("meeza", "Meeza Card", "MZ", AccountType.PREPAID, 0xFF0E7490, "Meeza"),
        // International & Freelance (shown at the bottom)
        BankPreset("payoneer", "Payoneer", "PYN", AccountType.PREPAID, 0xFFFF4800, "Payoneer"),
        BankPreset("paypal", "PayPal", "PP", AccountType.PREPAID, 0xFF003087, "PayPal"),
        BankPreset("wise", "Wise", "WS", AccountType.PREPAID, 0xFF9FE870, "Wise,TransferWise"),
        BankPreset("nsave", "Nsave", "NS", AccountType.PREPAID, 0xFFDC2626, "Nsave"),
        BankPreset("revolut", "Revolut", "RV", AccountType.PREPAID, 0xFF111827, "Revolut"),
        BankPreset("cash", "Cash", "EGP", AccountType.CASH, 0xFF0F766E, "")
    )

    val subscriptions = listOf(
        ServicePreset("Netflix", "Entertainment", 0xFF111111, "N"),
        ServicePreset("Spotify", "Entertainment", 0xFF1DB954, "S"),
        ServicePreset("YouTube Premium", "Entertainment", 0xFFFF0000, "YT"),
        ServicePreset("Disney+", "Entertainment", 0xFF0B3C5D, "D+"),
        ServicePreset("Apple Music", "Entertainment", 0xFF1F2937, "AM"),
        ServicePreset("Apple TV+", "Entertainment", 0xFF111827, "TV"),
        ServicePreset("Amazon Prime", "Shopping", 0xFF1A73E8, "P"),
        ServicePreset("Shahid VIP", "Entertainment", 0xFF0F172A, "SH"),
        ServicePreset("Anghami", "Entertainment", 0xFF7C3AED, "AN"),
        ServicePreset("TOD", "Entertainment", 0xFFF59E0B, "TO"),
        ServicePreset("OSN+", "Entertainment", 0xFF1E1B4B, "OS"),
        ServicePreset("WATCH IT", "Entertainment", 0xFF18181B, "WI"),
        ServicePreset("StarzPlay", "Entertainment", 0xFF172554, "SP"),
        ServicePreset("Jawwy TV", "Entertainment", 0xFFEA580C, "JT"),
        ServicePreset("Viu", "Entertainment", 0xFFEAB308, "V"),
        ServicePreset("Weyyak", "Entertainment", 0xFFEA580C, "WY"),
        ServicePreset("Yango Play", "Entertainment", 0xFF9333EA, "YP"),
        ServicePreset("Deezer", "Entertainment", 0xFFA855F7, "DZ"),
        ServicePreset("ChatGPT Plus", "Bills", 0xFF10A37F, "GP"),
        ServicePreset("Claude Pro", "Bills", 0xFFD97757, "CL"),
        ServicePreset("Cursor", "Bills", 0xFF1F2937, "CU"),
        ServicePreset("GitHub Copilot", "Bills", 0xFF24292F, "GH"),
        ServicePreset("Midjourney", "Bills", 0xFF334155, "MJ"),
        ServicePreset("Perplexity Pro", "Bills", 0xFF0F172A, "PX"),
        ServicePreset("Google Gemini", "Bills", 0xFF2563EB, "GM"),
        ServicePreset("Grammarly", "Bills", 0xFF059669, "GR"),
        ServicePreset("iCloud+", "Bills", 0xFF38BDF8, "iC"),
        ServicePreset("Google One", "Bills", 0xFF4285F4, "G1"),
        ServicePreset("WE Internet", "Bills", 0xFF5B2C82, "WE"),
        ServicePreset("Rent", "Home", 0xFF0E7490, "RN")
    )

    val installmentProviders = listOf(
        ServicePreset("ValU", "Installments", 0xFFFF6B00, "U*"),
        ServicePreset("Halan", "Installments", 0xFF111827, "h"),
        ServicePreset("Souhoola", "Installments", 0xFF7C3AED, "S"),
        ServicePreset("Gam3iya", "Savings", 0xFF8B5CF6, "G"),
        ServicePreset("Money Fellows", "Savings", 0xFF1D4ED8, "MF"),
        ServicePreset("Contact", "Installments", 0xFF1E3A8A, "C"),
        ServicePreset("Aman", "Installments", 0xFF06B6D4, "AM"),
        ServicePreset("Bank / Credit card", "Installments", 0xFF1D4ED8, "BK"),
        ServicePreset("Forsa", "Installments", 0xFF0F766E, "FS"),
        ServicePreset("Sympl", "Installments", 0xFFE11D48, "sy"),
        ServicePreset("Another store", "Installments", 0xFF64748B, "+")
    )

    val categoryGroups = linkedMapOf(
        "Food & Drinks" to listOf("Food", "Groceries", "Restaurants", "Coffee", "Delivery"),
        "Transport" to listOf("Transport", "Fuel", "Car Care"),
        "Bills" to listOf("Bills", "Utilities", "Mobile & Internet", "Subscriptions", "Installments"),
        "Shopping" to listOf("Shopping", "Clothes"),
        "Home" to listOf("Home", "Rent"),
        "Health & Care" to listOf("Health", "Pharmacy", "Gym & Sports", "Personal Care"),
        "Fun & Travel" to listOf("Entertainment", "Travel"),
        "Giving & Family" to listOf("Charity", "Family", "Gifts"),
        "Work & Study" to listOf("Education", "Work"),
        "Other" to listOf("Transfer", "Savings", "Other")
    )

    val expenseCategories = categoryGroups.values.flatten().distinct()

    val incomeCategories = listOf(
        "Salary",
        "Certificate",
        "Bonus",
        "Cashback",
        "Freelance",
        "Transfer",
        "Refund",
        "Other"
    )

    val supportedCurrencies = listOf(
        "EGP", "USD", "EUR", "GBP", "SAR", "AED",
        "KWD", "QAR", "BHD", "OMR", "JOD", "TRY",
        "CAD", "CHF", "AUD", "JPY"
    )

    // Note: the bare Arabic word خصم ("debit") is deliberately NOT in this list: it appears in real
    // debit alerts ("تم خصم مبلغ 150 جنيه ..."), so ignoring it silently dropped every Arabic debit SMS.
    // Genuine marketing phrases (عرض خاص, discount, promo, ...) stay in the list.
    val defaultIgnoreKeywords = "otp,one time password,verification code,security code,pin code,cvv,do not share,offer,discount,promo,cashback offer,win ,congratulations,كود التحقق,رمز التحقق,رمز الأمان,كلمة المرور لمرة واحدة,لا تشارك,عرض خاص"
    val defaultDebitKeywords = "debit,debited,purchase,purchased,paid,payment,withdraw,withdrawn,withdrawal,spent,pos,charge,charged,successful transaction,transfer to,transfer sent,sent to,خصم,شراء,سحب,دفع,تم دفع,تم خصم,تحويل إلى,حولت,مدفوعات"
    val defaultCreditKeywords = "credit,credited,deposit,deposited,received,refund,salary,interest,transfer from,transferred to you,إيداع,إضافة,استلام,تحويل إليك,تم إضافة,تم إيداع,راتب,عائد,استرداد"
    val defaultAtmKeywords = "atm,cash withdrawal,سحب نقدي,ماكينة صراف,صراف آلي"
    val defaultFilterChips = "transaction,purchase,payment,debit,credit,spent,withdraw,deposit,transfer,عملية,شراء,دفع,خصم,إضافة,سحب,إيداع,تحويل,راتبك"

    fun defaultRules(): List<ParserRuleEntity> = banks
        .filter { it.key != "cash" }
        .map {
            ParserRuleEntity(
                bankName = it.name,
                senderPatterns = it.senderAliases,
                debitKeywords = defaultDebitKeywords,
                creditKeywords = defaultCreditKeywords,
                ignoreKeywords = defaultIgnoreKeywords,
                packageName = it.packageName,
                enabled = true
            )
        }
}

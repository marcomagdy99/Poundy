package com.masarifi.app.parser

import com.masarifi.app.data.model.AccountEntity
import com.masarifi.app.data.model.EgyptianPresets
import com.masarifi.app.data.model.IgnoredEntryEntity
import com.masarifi.app.data.model.MerchantRuleEntity
import com.masarifi.app.data.model.ParserRuleEntity
import com.masarifi.app.data.model.TransactionEntity
import com.masarifi.app.data.model.TransactionType
import com.masarifi.app.domain.parseMoneyToPiasters
import java.util.Locale

sealed class ParseOutcome {
    data class Matched(
        val type: TransactionType,
        val amount: Long,
        val bankName: String,
        val merchant: String,
        val category: String,
        val last4: String?,
        val matchedAccountId: Long?,
        val matchedAccountName: String?,
        val fingerprint: String,
        val isAtmWithdrawal: Boolean = false,
        val reportedBalance: Long? = null,
        val isCreditCard: Boolean = false
    ) : ParseOutcome()

    data class Ignored(val reason: String) : ParseOutcome()
}

object TransactionParser {
    private val currencyAmountRegex = Regex(
        """(?i)(?:EGP|LE|L\.E\.?|ج\.?م\.?|جنيه)\s*([\d,]+(?:\.\d{1,2})?)|([\d,]+(?:\.\d{1,2})?)\s*(?:EGP|LE|L\.E\.?|ج\.?م\.?|جنيه)"""
    )
    private val fallbackAmountRegex = Regex(
        """(?i)(?:amount|مبلغ|بقيمة|بمبلغ|for)\s*[:\-]?\s*([\d,]+(?:\.\d{1,2})?)"""
    )
    private val last4Regex = Regex(
        """(?i)(?:\*{2,}|x{2,}|ending(?:\s+with)?|card|كارت|بطاقة|حساب|account)\s*[:#\-]?\s*(\d{3,6})\b"""
    )
    private val merchantAtRegex = Regex(
        """(?i)(?:@\s*|(?:at|from|to|merchant|لدى|من|إلى|الى)\s+)([A-Za-z0-9\u0600-\u06FF &._\-]{2,28})"""
    )
    private val balanceRegex = Regex(
        """(?i)(?:avail(?:able)?\s*bal(?:ance)?|new\s*bal(?:ance)?|balance|bal|رصيدك(?:\s+الحالي|\s+المتاح)?|الرصيد(?:\s+الحالي|\s+المتاح)?)\s*(?:is|[:=\-.]|هو)?\s*(?:EGP|LE|L\.E\.?|ج\.?م\.?|جنيه)?\s*([\d,]+(?:\.\d{1,2})?)"""
    )

    // Structured bank SMS templates (inspired by sms-transaction-parser) checked before generic fallback.
    private data class SmsTemplate(
        val bankHint: String,
        val type: TransactionType,
        val regex: Regex,
        val amountGroup: Int,
        val merchantGroup: Int? = null,
        val last4Group: Int? = null,
        val isAtm: Boolean = false
    )

    private val egyptTemplates = listOf(
        // CIB: "Purchase of 1,250.00 EGP at TALABAT on card **1234"
        SmsTemplate(
            bankHint = "CIB",
            type = TransactionType.EXPENSE,
            regex = Regex("""(?i)(?:purchase|payment)\s+of\s+([\d,]+(?:\.\d{1,2})?)\s*(?:EGP|LE|ج\.?م\.?)?\s+at\s+([A-Za-z0-9 &._\-]{2,28}?)(?:\s+on|\s+using|\s+card|\s*\.|$)(?:.*?\*{2,}(\d{4}))?"""),
            amountGroup = 1,
            merchantGroup = 2,
            last4Group = 3
        ),
        // NBE / QNB / BM: "Your card ending 1234 was used for EGP 450.00 at CARREFOUR"
        SmsTemplate(
            bankHint = "Card",
            type = TransactionType.EXPENSE,
            regex = Regex("""(?i)card\s+(?:ending(?:\s+with)?|no\.?|\*{2,})\s*(\d{4}).*?(?:EGP|LE)\s*([\d,]+(?:\.\d{1,2})?)\s+(?:at|to)\s+([A-Za-z0-9 &._\-]{2,28}?)(?:\s+on|\s*\.|$)"""),
            amountGroup = 2,
            merchantGroup = 3,
            last4Group = 1
        ),
        // QNB: "Your Credit Card ****9876 had a Successful transaction of EGP 250.00 @ELFERGANY MARKET, your available bal.EGP9000"
        SmsTemplate(
            bankHint = "QNB",
            type = TransactionType.EXPENSE,
            regex = Regex("""(?i)(?:credit|debit)\s+card\s*\*{2,}(\d{4})\s+had\s+a\s+successful\s+transaction\s+of\s+(?:EGP|LE)\s*([\d,]+(?:\.\d{1,2})?)\s*@\s*([A-Za-z0-9 &._\-]{2,28}?)(?:\s*,|\s*\.|$)"""),
            amountGroup = 2,
            merchantGroup = 3,
            last4Group = 1
        ),
        // QNB IPN outgoing: "IPN transfer sent with amount of EGP 4100.00 from 0758 on 31/12 at 03:07 PM. Ref# 1ab1f3e8."
        SmsTemplate(
            bankHint = "QNB",
            type = TransactionType.EXPENSE,
            regex = Regex("""(?i)\bipn\s+transfer\s+sent\s+with\s+amount\s+of\s+(?:EGP|LE)\s*([\d,]+(?:\.\d{1,2})?)\s+from\s+(\d{4})\b"""),
            amountGroup = 1,
            last4Group = 2
        ),
        // ATM: "ATM withdrawal of EGP 1000 from **1234"
        SmsTemplate(
            bankHint = "ATM",
            type = TransactionType.EXPENSE,
            regex = Regex("""(?i)(?:atm\s+(?:cash\s+)?withdrawal|سحب\s+نقدي).*?(?:EGP|LE|جنيه|ج\.?م\.?)?\s*([\d,]+(?:\.\d{1,2})?)(?:\s*(?:EGP|LE|جنيه|ج\.?م\.?))?(?:.*?(\d{4}))?"""),
            amountGroup = 1,
            last4Group = 2,
            isAtm = true
        ),
        // Ana Vodafone app notification:
        // "لقد استلمت مبلغ 599 جنيه على فودافون كاش من Haba A Abouelela ، برقم 01110381611"
        SmsTemplate(
            bankHint = "Vodafone Cash",
            type = TransactionType.INCOME,
            regex = Regex("""(?is)(?:لقد\s+استلمت)\s+(?:مبلغ\s+)?([\d,]+(?:\.\d{1,2})?)\s*(?:جنيه|ج\.?م\.?|EGP|LE).*?(?:من)\s+([A-Za-z0-9\u0600-\u06FF ._\-]{2,30}?)(?:\s*[،,]|\s+برقم|\s+على|\s*\.|$)"""),
            amountGroup = 1,
            merchantGroup = 2
        ),
        // VF-Cash / Wallet incoming:
        // "تم استلام مبلغ 599 جنيه من رقم 0111... المسجل بإسم Haba A Abouelela على رقم محفظتك 0109...1475."
        SmsTemplate(
            bankHint = "Vodafone Cash",
            type = TransactionType.INCOME,
            regex = Regex("""(?is)(?:تم\s+(?:استلام|إيداع|ايداع|إضافة|اضافة))\s+(?:مبلغ\s+)?([\d,]+(?:\.\d{1,2})?)\s*(?:جنيه|ج\.?م\.?|EGP|LE)"""),
            amountGroup = 1
        ),
        // VF-Cash / Wallet outgoing:
        // "تم تحويل مبلغ 650 جنيه إلى رقم ... المسجل بإسم ..."
        SmsTemplate(
            bankHint = "Vodafone Cash",
            type = TransactionType.EXPENSE,
            regex = Regex("""(?is)(?:تم\s+(?:تحويل|دفع|خصم))\s+(?:مبلغ\s+)?([\d,]+(?:\.\d{1,2})?)\s*(?:جنيه|ج\.?م\.?|EGP|LE)"""),
            amountGroup = 1
        ),
        // InstaPay incoming: "You have received EGP 2,500.00 from Ahmed via InstaPay"
        SmsTemplate(
            bankHint = "InstaPay",
            type = TransactionType.INCOME,
            regex = Regex("""(?i)(?:received|transferred\s+to\s+you|تم\s+استلام|تحويل\s+إليك)\s*(?:مبلغ\s*)?(?:EGP|LE|ج\.?م\.?)?\s*([\d,]+(?:\.\d{1,2})?)\s*(?:EGP|LE|جنيه|ج\.?م\.?)?\s*(?:from|من)\s+([A-Za-z0-9\u0600-\u06FF ._\-]{2,24}?)(?:\s+via|\s+عبر|\s*\.|$)"""),
            amountGroup = 1,
            merchantGroup = 2
        ),
        // Mobile Wallet AR debit: "تم خصم / دفع / تحويل مبلغ 150.00 جنيه إلى ..."
        SmsTemplate(
            bankHint = "Wallet",
            type = TransactionType.EXPENSE,
            regex = Regex("""(?i)(?:تم\s+(?:خصم|دفع|تحويل))\s+(?:مبلغ\s+)?([\d,]+(?:\.\d{1,2})?)\s*(?:جنيه|ج\.?م\.?|EGP|LE)\s+(?:إلى|الى|لـ|لدى)\s+([A-Za-z0-9\u0600-\u06FF ._\-]{2,24})"""),
            amountGroup = 1,
            merchantGroup = 2
        ),
        // Mobile Wallet AR credit: "تم إيداع / إضافة مبلغ 500 جنيه من ..."
        SmsTemplate(
            bankHint = "Wallet",
            type = TransactionType.INCOME,
            regex = Regex("""(?i)(?:تم\s+(?:إيداع|إضافة|استلام))\s+(?:مبلغ\s+)?([\d,]+(?:\.\d{1,2})?)\s*(?:جنيه|ج\.?م\.?|EGP|LE)(?:\s+(?:من|عبر)\s+([A-Za-z0-9\u0600-\u06FF ._\-]{2,24}))?"""),
            amountGroup = 1,
            merchantGroup = 2
        )
    )

    private val categoryHints = listOf(
        "Food" to listOf("talabat", "elmenus", "mcdonald", "kfc", "starbucks", "restaurant", "cafe", "burger", "pizza", "مطعم", "كافيه", "أكل", "طلبات", "koshary"),
        "Groceries" to listOf("kazyon", "bim", "seoudi", "elfergany", "carrefour", "hyperone", "spinneys", "كارفور", "كازيون", "بيم", "سعودي"),
        "Transport" to listOf("uber", "careem", "indrive", "swvl", "did", "fuel", "mobil", "chillout", "total", "بنزين", "مواصلات", "اوبر", "كريم"),
        "Bills" to listOf("we internet", "we-fbb", "sahl", "vodafone", "orange", "etisalat", "electricity", "water", "gas", "fawry", "rent", "chatgpt", "claude", "icloud", "كهرباء", "غاز", "مياه", "انترنت", "فوري", "فاتورة", "ايجار"),
        "Entertainment" to listOf("netflix", "spotify", "youtube", "shahid", "watch it", "anghami", "disney", "cinema", "vox", "tod", "osn", "سينما"),
        "Shopping" to listOf("amazon", "noon", "jumia", "ikea", "zara", "h&m", "adidas", "nike", "امازون", "نون", "جوميا"),
        "Pharmacy" to listOf("pharmacy", "el ezaby", "seif", "صيدلية", "العزبي"),
        "Health" to listOf("hospital", "clinic", "lab", "مستشفى", "عيادة", "دكتور"),
        "Installments" to listOf("valu", "sympl", "souhoola", "contact", "aman", "forsa", "halan", "money fellows", "قسط", "اقساط"),
        "Salary" to listOf("salary", "payroll", "راتب", "مرتب"),
        "Certificate" to listOf("interest", "certificate", "coupon", "عائد", "فائدة", "شهادة")
    )

    fun parse(
        sender: String,
        body: String,
        packageName: String,
        rules: List<ParserRuleEntity>,
        accounts: List<AccountEntity>,
        timestamp: Long = System.currentTimeMillis(),
        ignoredEntries: List<IgnoredEntryEntity> = emptyList(),
        merchantRules: List<MerchantRuleEntity> = emptyList()
    ): ParseOutcome {
        val text = body.trim()
        if (text.length < 6) return ParseOutcome.Ignored("Message too short")
        val lowerBody = normalizeArabic(text.lowercase(Locale.ROOT))
        val lowerSender = normalizeArabic(sender.trim().lowercase(Locale.ROOT))
        val lowerPkg = packageName.trim().lowercase(Locale.ROOT)
        val detectedDigits = last4Regex.find(text)?.groupValues?.get(1)

        // Check user's ignored cards/account digits and ignored text phrases.
        for (entry in ignoredEntries) {
            val needle = entry.value.trim().lowercase(Locale.ROOT)
            if (needle.isEmpty()) continue
            if (entry.isTextPhrase && (lowerBody.contains(needle) || lowerSender.contains(needle))) {
                return ParseOutcome.Ignored("Ignored text rule: \"${entry.value}\"")
            }
            if (!entry.isTextPhrase && (detectedDigits == needle || lowerBody.contains(needle))) {
                return ParseOutcome.Ignored("Ignored card/account: ${entry.value}")
            }
        }

        // Match rule by package name, sender alias, or alias mentioned inside the message body.
        val matchedRule = rules.firstOrNull { rule ->
            val aliases = splitCsv(rule.senderPatterns)
            (lowerPkg.isNotBlank() && rule.packageName.isNotBlank() &&
                rule.packageName.equals(lowerPkg, ignoreCase = true)) ||
                aliases.any { alias ->
                    val na = normalizeArabic(alias)
                    lowerSender.contains(na) || (na.contains(lowerSender) && lowerSender.length >= 3)
                }
        } ?: rules.firstOrNull { rule ->
            splitCsv(rule.senderPatterns).any { alias ->
                val na = normalizeArabic(alias)
                na.length >= 4 && lowerBody.contains(na)
            }
        }

        // Try structured Egyptian bank templates first for sharper amount/merchant/card extraction.
        val tplHit = egyptTemplates.firstNotNullOfOrNull { tpl ->
            val m = tpl.regex.find(text) ?: return@firstNotNullOfOrNull null
            val amt = m.groupValues.getOrNull(tpl.amountGroup)?.let { parseMoneyToPiasters(it) }
                ?.takeIf { it > 0L } ?: return@firstNotNullOfOrNull null
            Triple(tpl, m, amt)
        }

        // The promo/OTP filter only guards the generic keyword fallback below. A bank template hit is a
        // real transaction alert, and Arabic debit alerts share words with marketing texts (خصم), so a
        // template hit must never be dropped as a promo.
        if (tplHit == null && isPromotionalOffer(text)) {
            return ParseOutcome.Ignored("Promotional offer, not an executed transaction")
        }

        if (tplHit == null) {
            val ignoreWords = splitCsv(matchedRule?.ignoreKeywords ?: EgyptianPresets.defaultIgnoreKeywords)
            val blockedWord = ignoreWords.firstOrNull { lowerBody.contains(it) }
            if (blockedWord != null) {
                return ParseOutcome.Ignored("Blocked by safety/promo filter: \"$blockedWord\"")
            }
        }

        val type: TransactionType
        val amount: Long
        val last4: String?
        val bankName = matchedRule?.bankName ?: sender.ifBlank { tplHit?.first?.bankHint ?: "Unknown Bank" }
        val merchant: String
        val isAtm: Boolean

        if (tplHit != null) {
            val (tpl, match, tplAmount) = tplHit
            val registeredName = Regex("""(?i)المسجل\s+ب[إا]سم\s+([A-Za-z0-9\u0600-\u06FF ]{2,30}?)(?:\s+على|\s+علي|\s+من|\s*\.|$)""")
                .find(text)?.groupValues?.getOrNull(1)?.trim()
            val walletLast4 = Regex("""(?i)(?:محفظتك|رقمك)\s*\d*(\d{4})\b""")
                .find(text)?.groupValues?.getOrNull(1)
            type = tpl.type
            amount = tplAmount
            last4 = (walletLast4
                ?: tpl.last4Group?.let { match.groupValues.getOrNull(it)?.takeIf(String::isNotBlank) }
                ?: detectedDigits)?.takeLast(4)
            merchant = registeredName?.takeIf(String::isNotBlank)
                ?: tpl.merchantGroup
                    ?.let { match.groupValues.getOrNull(it)?.trim()?.trimEnd('.', ',', '-', ':')?.take(28) }
                    ?.takeIf(String::isNotBlank)
                ?: if (tpl.isAtm) "ATM Withdrawal" else extractMerchant(text, bankName)
            isAtm = tpl.isAtm || (type == TransactionType.EXPENSE &&
                splitCsv(EgyptianPresets.defaultAtmKeywords).any { lowerBody.contains(it) })
        } else {
            // Union with current defaults so keyword improvements reach rules stored
            // by older app versions, which never refresh on upgrade.
            val debitWords = (splitCsv(matchedRule?.debitKeywords.orEmpty()) +
                splitCsv(EgyptianPresets.defaultDebitKeywords)).distinct()
            val creditWords = (splitCsv(matchedRule?.creditKeywords.orEmpty()) +
                splitCsv(EgyptianPresets.defaultCreditKeywords)).distinct()

            // Strip card-type phrases before scoring direction so "Credit Card" never counts as INCOME.
            val directionBody = lowerBody
                .replace(Regex("""\bcredit\s+cards?\b"""), "")
                .replace(Regex("""\bcredit\s+limit\b"""), "")

            val debitScore = debitWords.count { directionBody.contains(it) }
            val creditScore = creditWords.count { directionBody.contains(it) }

            type = when {
                debitScore == 0 && creditScore == 0 ->
                    return ParseOutcome.Ignored("No debit/credit keywords matched")
                debitScore > creditScore -> TransactionType.EXPENSE
                creditScore > debitScore -> TransactionType.INCOME
                else -> {
                    val firstDebit = debitWords.mapNotNull { w -> directionBody.indexOf(w).takeIf { it >= 0 } }.minOrNull() ?: Int.MAX_VALUE
                    val firstCredit = creditWords.mapNotNull { w -> directionBody.indexOf(w).takeIf { it >= 0 } }.minOrNull() ?: Int.MAX_VALUE
                    if (firstDebit <= firstCredit) TransactionType.EXPENSE else TransactionType.INCOME
                }
            }

            amount = extractAmount(text)
                ?: return ParseOutcome.Ignored("Could not find an EGP amount")
            if (amount <= 0L) return ParseOutcome.Ignored("Amount must be positive")

            last4 = detectedDigits?.takeLast(4)
            merchant = extractMerchant(text, bankName)
            isAtm = type == TransactionType.EXPENSE &&
                splitCsv(EgyptianPresets.defaultAtmKeywords).any { lowerBody.contains(it) }
        }

        val matchedAccount = matchAccount(accounts, last4, sender, bankName, packageName, lowerBody)

        // User-defined Merchant Rules take priority over built-in hints.
        val customCategory = merchantRules.firstOrNull { rule ->
            val pattern = rule.merchantPattern.trim().lowercase(Locale.ROOT)
            pattern.isNotEmpty() && (lowerBody.contains(pattern) || merchant.lowercase(Locale.ROOT).contains(pattern))
        }?.category

        val category = customCategory ?: when {
            isAtm -> "ATM Withdrawal"
            merchant == "IPN Transfer" -> "Transfer"
            else -> autoCategorize(lowerBody)
        }

        // The fingerprint carries no time bucket: two alerts for one purchase must collapse even when
        // they straddle a 5-minute boundary. Dedupe happens over a real time window in the repository.
        val keyPart = last4 ?: bankName.lowercase(Locale.ROOT).filter { it.isLetterOrDigit() }.take(8)
        val merchantPart = merchant.lowercase(Locale.ROOT).filter { it.isLetterOrDigit() }.take(12)
        val fingerprint = "${type.name}:${"%.2f".format(Locale.US, amount / 100.0)}:$keyPart:$merchantPart"

        val reportedBalance = extractReportedBalance(text)
        val isCreditCard = Regex("""(?i)\bcredit\s+card\b|بطاق[ةه]\s+ائتمان|كريديت""").containsMatchIn(lowerBody)

        return ParseOutcome.Matched(
            type = type,
            amount = amount,
            bankName = bankName,
            merchant = merchant,
            category = category,
            last4 = last4,
            matchedAccountId = matchedAccount?.id,
            matchedAccountName = matchedAccount?.name,
            fingerprint = fingerprint,
            isAtmWithdrawal = isAtm,
            reportedBalance = reportedBalance,
            isCreditCard = isCreditCard
        )
    }

    /**
     * True when a message is a telecom/marketing offer to subscribe in the future
     * (data bundle price, validity period, USSD code, gift/freebie, "if you subscribe...")
     * rather than a transaction that already happened. An executed-transaction marker
     * (تم خصم/استلام/تجديد, رصيدك الحالي, رقم العملية, debited/received...) always wins,
     * so real wallet alerts that carry a promo link in the tail are never blocked.
     */
    fun isPromotionalOffer(body: String): Boolean {
        val t = normalizeForClassification(body)
        if (executedMarkers.any { it.containsMatchIn(t) }) return false
        val signals = offerSignals.count { it.containsMatchIn(t) }
        return signals >= 2
    }

    /**
     * True when an unparsed SMS genuinely looks like an executed bank/wallet alert, so it is
     * worth nudging the user to create a rule for its sender. A bare amount in EGP is not
     * enough: bundle prices in offers ("300 ميجا بـ3.0 جنيه") carry one too.
     */
    fun looksLikeTransactionAlert(body: String): Boolean {
        if (isPromotionalOffer(body)) return false
        val t = normalizeForClassification(body)
        val hasMoney = Regex("""\d+(?:[.,]\d{1,2})?\s*(?:egp|le|جنيه|ج\.?م\.?)|(?:egp|le|جنيه|ج\.?م\.?)\s*\d""")
            .containsMatchIn(t)
        return hasMoney && executedMarkers.any { it.containsMatchIn(t) }
    }

    // Wording that a money movement already happened. Bare خصم/دفع nouns are excluded on
    // purpose: offers say "خصم 50 جنيه على باقتك", real alerts say "تم خصم" or "خصم ... من حسابك".
    private val executedMarkers = listOf(
        Regex("""تم\s+(?:خصم|دفع|تحويل|استلام|ايداع|اضافه|سحب|شراء|تنفيذ|تجديد|الاشتراك|تفعيل|شحن)"""),
        Regex("""لقد\s+(?:استلمت|تم)"""),
        Regex("""(?:خصم|دفع|تحويل|سحب)\s+(?:مبلغ\s+)?[\d.,]+\s*(?:جنيه|ج\.?م\.?)\s+من\s+(?:حسابك|محفظتك|بطاقتك|رصيدك)"""),
        Regex("""رصيدك\s+(?:الحالي|المتاح|بعد|الجديد)|الرصيد\s+(?:الحالي|المتاح|الجديد)"""),
        Regex("""رقم\s+العمليه|تاريخ\s+العمليه|عمليه\s+(?:شراء|سحب|تحويل|دفع|ناجحه)"""),
        Regex("""\b(?:debited|credited|deducted|withdrawn|received|deposited|charged|paid)\b"""),
        Regex("""\b(?:purchase|payment|withdrawal|transfer)\s+of\b"""),
        Regex("""\b(?:available\s+)?balance\s*(?:is|:|=)"""),
        Regex("""card\s+(?:ending|no\.?|\*{2,})|بطاقتك|حسابك\s+رقم""")
    )

    // Future/conditional subscription-offer signals. Two or more, with no executed
    // marker above, classify the message as an offer.
    private val offerSignals = listOf(
        Regex("""للاشتراك|اشترك\s+(?:الان|دلوقتي|في)|لو\s+اشتركت|عند\s+الاشتراك"""),
        Regex("""صالحه\s+لمده|صلاحيه|لمده\s+\d+\s*(?:يوم|ايام|شهر|ساعه)"""),
        Regex("""هديه|ببلاش|مجانا|هيجيلك|هتاخد|ستحصل|ليك\s+\d"""),
        Regex("""\d+\s*(?:ميجا|جيجا|ميجابايت|جيجابايت|دقيقه|دقائق|وحده|وحدات)"""),
        Regex("""[#*]\d{2,}[#*]"""),
        Regex("""عرض\s+(?:خاص|جديد|حصري)|خصم\s+\d+\s*%|تخفيض"""),
        Regex("""(?:كلم|اتصل\s+ب|اطلب|حمل\s+التطبيق|من\s+خلال\s+التطبيق|ابليكيشن)"""),
        Regex("""https?://|www\."""),
        Regex("""\b(?:subscribe|subscription\s+offer|special\s+offer|free\s+gift|valid\s+for|get\s+\d+\s*(?:mb|gb))\b"""),
        Regex("""باقه\s+(?:انترنت|مكالمات|جديده)|باقات""")
    )

    private fun normalizeForClassification(input: String): String {
        val latinDigits = StringBuilder(input.length)
        for (ch in input) {
            latinDigits.append(
                when (ch) {
                    in '٠'..'٩' -> '0' + (ch - '٠')
                    in '۰'..'۹' -> '0' + (ch - '۰')
                    'ـ' -> continue
                    in 'ً'..'ٟ' -> continue
                    else -> ch
                }
            )
        }
        return normalizeArabic(latinDigits.toString().lowercase(Locale.ROOT))
            .replace(Regex("""\s+"""), " ")
    }

    fun extractReportedBalance(text: String): Long? {
        val m = balanceRegex.find(normalizeArabic(text)) ?: return null
        return m.groupValues.getOrNull(1)?.let { parseMoneyToPiasters(it) }?.takeIf { it >= 0L }
    }

    fun findInternalTransferMatch(
        incoming: ParseOutcome.Matched,
        incomingAccountId: Long,
        recentTransactions: List<TransactionEntity>
    ): TransactionEntity? {
        val opposite = if (incoming.type == TransactionType.EXPENSE) TransactionType.INCOME else TransactionType.EXPENSE
        return recentTransactions.firstOrNull { tx ->
            tx.linkedTransferId == null &&
                tx.type == opposite &&
                tx.accountId != incomingAccountId &&
                tx.amount == incoming.amount
        }
    }

    /** True when a merchant label is a generic transfer placeholder (e.g. "IPN Transfer", "InstaPay"). */
    fun isGenericTransferMerchant(merchant: String): Boolean {
        val m = merchant.trim().lowercase(Locale.ROOT)
        return m.isEmpty() || m == "ipn transfer" || m == "instapay" || m == "ipn" || m == "transfer"
    }

    /**
     * Matches a bank SMS and an InstaPay app notification for the same transfer
     * (different sources, same type and amount, at least one mentioning IPN/InstaPay).
     */
    fun findCrossSourceDuplicate(
        incoming: ParseOutcome.Matched,
        incomingSource: com.masarifi.app.data.model.TransactionSource,
        incomingRawText: String,
        recentTransactions: List<TransactionEntity>
    ): TransactionEntity? {
        val incomingIsIpn = isInstapayOrIpn(incoming.bankName, incoming.merchant, incomingRawText)
        return recentTransactions.firstOrNull { tx ->
            tx.source != incomingSource &&
                tx.type == incoming.type &&
                tx.amount == incoming.amount &&
                (incomingIsIpn || isInstapayOrIpn("", tx.merchant, tx.rawMessage))
        }
    }

    private fun isInstapayOrIpn(bankName: String, merchant: String, rawText: String): Boolean {
        val combined = "$bankName $merchant $rawText".lowercase(Locale.ROOT)
        return combined.contains("instapay") || Regex("""\bipn\b""").containsMatchIn(combined)
    }

    private fun extractAmount(text: String): Long? {
        val match = currencyAmountRegex.find(text) ?: fallbackAmountRegex.find(text) ?: return null
        val raw = match.groupValues.drop(1).firstOrNull { it.isNotBlank() } ?: return null
        return parseMoneyToPiasters(raw)
    }

    private fun extractMerchant(text: String, fallbackBank: String): String {
        if (Regex("(?i)\\bipn\\b").containsMatchIn(text)) return "IPN Transfer"
        val raw = merchantAtRegex.find(text)?.groupValues?.get(1)?.trim() ?: return fallbackBank
        val cleaned = raw.trimEnd('.', ',', '-', ':').take(28)
        // A capture with no letters is a card/reference fragment, not a merchant.
        return if (cleaned.any { it.isLetter() }) cleaned else fallbackBank
    }

    private fun matchAccount(
        accounts: List<AccountEntity>,
        last4: String?,
        sender: String,
        bankName: String,
        packageName: String,
        lowerBody: String = ""
    ): AccountEntity? {
        if (!last4.isNullOrBlank()) {
            accounts.firstOrNull { it.last4.trim() == last4 }?.let { return it }
        }
        val lowerSender = normalizeArabic(sender.lowercase(Locale.ROOT))
        val lowerBank = normalizeArabic(bankName.lowercase(Locale.ROOT))
        return accounts.firstOrNull { acc ->
            // Never let a card with a DIFFERENT last4 steal this transaction.
            if (!last4.isNullOrBlank() && acc.last4.isNotBlank() && acc.last4.trim() != last4) return@firstOrNull false
            val aliases = splitCsv(acc.senderAliases).map(::normalizeArabic)
            val aliasMatch = aliases.any {
                lowerSender.contains(it) || lowerBank.contains(it) || (it.length >= 4 && lowerBody.contains(it))
            }
            val accNameNorm = normalizeArabic(acc.name.lowercase(Locale.ROOT))
            val nameMatch = accNameNorm.contains(lowerBank) ||
                (acc.bankKey.isNotBlank() && lowerBank.contains(acc.bankKey.lowercase(Locale.ROOT)))
            val pkgMatch = packageName.isNotBlank() &&
                EgyptianPresets.banks.firstOrNull { it.key == acc.bankKey }?.packageName
                    ?.equals(packageName, ignoreCase = true) == true
            aliasMatch || nameMatch || pkgMatch
        }
    }

    private fun normalizeArabic(input: String): String = input
        .replace('أ', 'ا')
        .replace('إ', 'ا')
        .replace('آ', 'ا')
        .replace('ى', 'ي')
        .replace('ة', 'ه')

    private fun autoCategorize(lowerBody: String): String {
        for ((category, words) in categoryHints) {
            if (words.any { lowerBody.contains(normalizeArabic(it)) }) return category
        }
        return "Other"
    }

    private fun splitCsv(raw: String): List<String> =
        raw.split(",").map { normalizeArabic(it.trim().lowercase(Locale.ROOT)) }.filter { it.isNotEmpty() }
}

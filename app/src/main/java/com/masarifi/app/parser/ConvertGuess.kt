package com.masarifi.app.parser

import com.masarifi.app.data.model.AccountEntity

data class ConvertGuess(
    val amountText: String,
    val merchant: String?,
    val accountId: Long?,
    val category: String?
)

/** Best-effort prefill for converting a missed message into a transaction. */
fun guessConvertFields(rawText: String, sender: String, accounts: List<AccountEntity>): ConvertGuess {
    val amountPatterns = listOf(
        Regex("""(?:EGP|جنيه)\s*([\d,]+(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE),
        Regex("""([\d,]+(?:\.\d{1,2})?)\s*(?:EGP|جنيه)""", RegexOption.IGNORE_CASE),
        Regex("""بمبلغ\s*([\d,]+(?:\.\d{1,2})?)"""),
        Regex("""([\d,]+\.\d{1,2})\s*ج(?:\.|\s|$)""")
    )
    val amount = amountPatterns.firstNotNullOfOrNull { it.find(rawText)?.groupValues?.getOrNull(1) }
        ?.replace(",", "") ?: ""

    val merchant = Regex("""@\s*([^,\n]+)""").find(rawText)?.groupValues?.getOrNull(1)?.trim()
        ?.takeIf { it.isNotBlank() }

    val last4 = Regex("""\*{2,}\s*(\d{4})""").find(rawText)?.groupValues?.getOrNull(1)
    val accountId = last4?.let { l4 -> accounts.firstOrNull { it.last4 == l4 }?.id }

    val lower = (merchant ?: rawText).lowercase()
    val category = when {
        listOf("market", "grocer", "kazyon", "fergany", "supermarket").any { lower.contains(it) } -> "Groceries"
        listOf("pharmacy", "ezaby", "seif").any { lower.contains(it) } -> "Health"
        listOf("orange", "vodafone", "etisalat", "we ").any { lower.contains(it) } -> "Bills"
        else -> null
    }

    return ConvertGuess(amount, merchant, accountId, category)
}

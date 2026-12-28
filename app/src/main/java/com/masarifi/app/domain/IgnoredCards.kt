package com.masarifi.app.domain

/** Pure helpers for the "Ignored cards" list: last-4 digits stored as CSV in DataStore. */

fun parseIgnoredCardsCsv(csv: String): List<String> =
    csv.split(",").map { it.trim() }.filter { it.length == 4 && it.all(Char::isDigit) }.distinct()

fun addIgnoredCard(csv: String, last4: String): String {
    val clean = last4.filter(Char::isDigit)
    if (clean.length != 4) return parseIgnoredCardsCsv(csv).joinToString(",")
    return (parseIgnoredCardsCsv(csv) + clean).distinct().joinToString(",")
}

fun removeIgnoredCard(csv: String, last4: String): String =
    parseIgnoredCardsCsv(csv).filter { it != last4 }.joinToString(",")

private fun normalizeDigits(text: String): String = buildString(text.length) {
    for (c in text) {
        append(
            when (c) {
                in '٠'..'٩' -> '0' + (c - '٠')
                in '۰'..'۹' -> '0' + (c - '۰')
                else -> c
            }
        )
    }
}

// Masked card references only: ****1234, xxxx1234, ending 1234, card/account/كارت/بطاقة/حساب ... 1234.
// A bare 4-digit amount elsewhere in the message must never match.
private val maskedLast4Regex = Regex(
    """(?i)(?:\*{2,}|x{2,}|ending(?:\s+with)?|card|account|كارت|بطاقة|حساب)\s*[:#\-]?\s*(\d{4})\b"""
)

fun maskedLast4InMessage(body: String): Set<String> =
    maskedLast4Regex.findAll(normalizeDigits(body)).map { it.groupValues[1] }.toSet()

fun isIgnoredCardMessage(body: String, ignoredCsv: String): Boolean {
    val ignored = parseIgnoredCardsCsv(ignoredCsv).toSet()
    if (ignored.isEmpty()) return false
    return maskedLast4InMessage(body).any { it in ignored }
}

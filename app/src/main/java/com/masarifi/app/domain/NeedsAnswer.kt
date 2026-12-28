package com.masarifi.app.domain

/** Pure helpers for the dashboard "Needs an answer" cards. */

fun parseDismissedNeedsAnswer(csv: String): Set<String> =
    csv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()

fun addDismissedNeedsAnswer(csv: String, id: String): String =
    (parseDismissedNeedsAnswer(csv) + id).joinToString(",")

/**
 * Masked last-4s seen in raw bank messages that belong to no known account
 * and are not on the ignored-cards list. Most frequent first, capped.
 */
fun unknownLast4s(
    rawTexts: List<String>,
    accountLast4s: Collection<String>,
    ignoredCardsCsv: String,
    cap: Int = 3
): List<String> {
    val known = accountLast4s.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    val ignored = parseIgnoredCardsCsv(ignoredCardsCsv).toSet()
    val counts = linkedMapOf<String, Int>()
    for (text in rawTexts) {
        for (last4 in maskedLast4InMessage(text)) {
            if (last4 !in known && last4 !in ignored) {
                counts[last4] = (counts[last4] ?: 0) + 1
            }
        }
    }
    return counts.entries.sortedByDescending { it.value }.take(cap).map { it.key }
}

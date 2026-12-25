package com.masarifi.app.domain

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Money is stored and computed in minor units (piasters for EGP, cents for a
 * foreign-currency commitment) as [Long]. Pounds only exist at the edges:
 * user input, SMS/notification parsing, display, and legacy backup files.
 *
 * Rounding rule everywhere a fractional pound becomes piasters: half a
 * piaster rounds away from zero (BigDecimal HALF_UP), so 1.005 -> 101 and
 * -1.005 -> -101.
 */
fun Double.toPiasters(): Long =
    BigDecimal.valueOf(this).movePointRight(2).setScale(0, RoundingMode.HALF_UP).toLong()

/** Parses a user-typed pound amount ("1,250.50", "-75", "300") into piasters. */
fun parseMoneyToPiasters(text: String): Long? {
    val cleaned = text.trim().replace(",", "").replace(" ", "")
    if (cleaned.isEmpty()) return null
    return try {
        BigDecimal(cleaned).movePointRight(2).setScale(0, RoundingMode.HALF_UP).toLong()
    } catch (e: NumberFormatException) {
        null
    } catch (e: ArithmeticException) {
        null
    }
}

/** Piasters back to a pounds value, only for ratios, charts and percentages. */
fun Long.toPoundsDouble(): Double = this / 100.0

/** Plain decimal text for an editable amount field: 125050 -> "1250.50", 30000 -> "300". */
fun Long.toMoneyInputText(): String {
    val sign = if (this < 0) "-" else ""
    val abs = kotlin.math.abs(this)
    val pounds = abs / 100
    val piasters = (abs % 100).toInt()
    return if (piasters == 0) "$sign$pounds"
    else "$sign$pounds.${piasters.toString().padStart(2, '0')}"
}

/** Rounds a computed pounds value (fee, interest, FX conversion) to piasters once. */
fun roundToPiasters(pounds: Double): Long = pounds.toPiasters()

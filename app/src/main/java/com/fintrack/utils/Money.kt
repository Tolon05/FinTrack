package com.fintrack.utils

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/** All supported currencies have two decimal places. */
object Money {
    private val LIMIT = BigDecimal("1000000000000")

    fun parse(text: String): Long? {
        val clean = text.filterNot { it.isWhitespace() || it == ' ' }.replace(',', '.')
        if (!clean.matches(Regex("""\d+(\.\d{0,2})?"""))) return null
        val value = BigDecimal(clean)
        if (value > LIMIT) return null
        return value.movePointRight(2).setScale(0, RoundingMode.UNNECESSARY).toLong()
    }

    fun format(minor: Long, currency: String): String {
        val symbols = DecimalFormatSymbols(Locale.US).apply { groupingSeparator = ' ' }
        return DecimalFormat("#,##0.##", symbols).format(BigDecimal.valueOf(minor, 2)) + " " + currency
    }

    fun toInput(minor: Long): String = BigDecimal.valueOf(minor, 2).stripTrailingZeros().toPlainString()
}

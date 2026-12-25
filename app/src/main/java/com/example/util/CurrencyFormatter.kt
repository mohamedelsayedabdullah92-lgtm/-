package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

object CurrencyFormatter {
    private val symbols = DecimalFormatSymbols(Locale.US).apply {
        groupingSeparator = ','
        decimalSeparator = '.'
    }

    private val wholeFormat = DecimalFormat("#,##0", symbols)
    private val decimalFormat = DecimalFormat("#,##0.00", symbols)

    fun formatAmount(amount: Double, currencySymbol: String, showDecimalsWhenNeeded: Boolean = true): String {
        val safeAmount = if (abs(amount) < 0.005) 0.0 else amount
        val numberStr = if (showDecimalsWhenNeeded && abs(safeAmount - safeAmount.toLong()) < 0.005) {
            wholeFormat.format(safeAmount)
        } else {
            decimalFormat.format(safeAmount)
        }
        return "$numberStr $currencySymbol"
    }

    fun formatCompactNumber(amount: Double): String {
        val absVal = abs(amount)
        return when {
            absVal >= 1_000_000 -> String.format(Locale.US, "%.1fM", amount / 1_000_000.0)
            absVal >= 1_000 -> String.format(Locale.US, "%.1fK", amount / 1_000.0)
            else -> wholeFormat.format(amount)
        }
    }

    fun parseAmount(input: String): Double? {
        val normalized = input
            .trim()
            .replace("،", ".")
            .replace(",", "")
            .replace('٠', '0')
            .replace('١', '1')
            .replace('٢', '2')
            .replace('٣', '3')
            .replace('٤', '4')
            .replace('٥', '5')
            .replace('٦', '6')
            .replace('٧', '7')
            .replace('٨', '8')
            .replace('٩', '9')
            .replace('٫', '.')
        return normalized.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }
    }
}

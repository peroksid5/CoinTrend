package com.cointrend.presentation.commoncomposables

/**
 * Parses a number typed by the user. Accepts both "1234.5" and "1234,5".
 * If both separators are present, commas are considered thousands separators (e.g. "1,234.5").
 */
fun parseDecimalInput(text: String): Double? {
    val trimmed = text.trim()
    val normalized = if (trimmed.contains('.') && trimmed.contains(',')) {
        trimmed.replace(",", "")
    } else {
        trimmed.replace(',', '.')
    }
    return normalized.toDoubleOrNull()?.takeIf { it.isFinite() }
}

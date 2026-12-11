package com.cointrend.presentation.commoncomposables

import com.cointrend.presentation.formatting.AppFormatting

/**
 * Parses a number typed by the user. Accepts "1234.5", "1234,5", "1,234.5" and "1.234,5"
 * (see [AppFormatting.parseNumber]).
 */
fun parseDecimalInput(text: String): Double? = AppFormatting.parseNumber(text)

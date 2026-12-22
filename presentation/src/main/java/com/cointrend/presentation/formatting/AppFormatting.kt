package com.cointrend.presentation.formatting

import android.icu.util.ULocale
import android.os.Build
import com.cointrend.domain.models.NumberFormatStyle
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.math.abs

/**
 * Locale-aware formatting of numbers, money amounts and dates for the whole app.
 *
 * Android 16+ can store the region separately from the language: the language "English" with the
 * region "Slovenia" reaches the app as e.g. `en-US-u-rg-sizzzz`. Java's formatters ignore that
 * `rg` extension and would format like the United States, so the region is applied here
 * (`en-SI`: 1.234,56). The number format can also be chosen in the settings.
 */
object AppFormatting {

    /** Number format chosen in the settings. Updated by MainViewModel and SettingsViewModel. */
    @Volatile
    var numberFormatStyle: NumberFormatStyle = NumberFormatStyle.System

    /** Clock format of the system (24-hour or 12-hour), updated by MainActivity. Null: from the locale. */
    @Volatile
    var is24HourClock: Boolean? = null

    /** The system locale with the region setting applied. Used for dates and, by default, numbers. */
    fun regionalLocale(): Locale {
        val locale = Locale.getDefault()
        val region = try {
            locale.getUnicodeLocaleType("rg")
                ?.takeIf { it.length >= 2 }
                ?.substring(0, 2)
                ?.uppercase(Locale.ROOT)
                ?.takeIf { code -> code.all { it in 'A'..'Z' } }
        } catch (e: Exception) {
            null
        }

        if (region == null || region == locale.country) return locale

        return try {
            Locale.Builder()
                .setLanguage(locale.language)
                .setScript(locale.script)
                .setRegion(region)
                .build()
        } catch (e: Exception) {
            locale
        }
    }

    /** Locale used for the separators of numbers. */
    fun numberLocale(): Locale = when (numberFormatStyle) {
        NumberFormatStyle.System -> regionalLocale()
        // Only the separators and the position of the currency symbol are taken from these
        NumberFormatStyle.CommaDecimal -> Locale.GERMANY
        NumberFormatStyle.DotDecimal -> Locale.US
        NumberFormatStyle.SpaceGrouping -> Locale.FRANCE
    }

    /**
     * Formats a money amount or a price with the given currency symbol. The position of the symbol,
     * the spaces and the minus sign follow the locale: "$1,234.56", "1.234,56 $", "$ 1.234,56"...
     * Without a symbol only the number is formatted.
     */
    fun formatCurrency(
        amount: Number,
        symbol: String?,
        minimumFractionDigits: Int,
        maximumFractionDigits: Int
    ): String {
        val locale = numberLocale()
        val trimmedSymbol = symbol?.trim().orEmpty()
        val value = amount.toDouble()

        val format: NumberFormat = if (trimmedSymbol.isEmpty()) {
            NumberFormat.getNumberInstance(locale)
        } else {
            NumberFormat.getCurrencyInstance(locale).also { currencyFormat ->
                // The locale's currency pattern, with the app's own symbol (e.g. ₿, CN¥)
                currencyFormat.currency = java.util.Currency.getInstance("USD")
                (currencyFormat as? DecimalFormat)?.let { decimalFormat ->
                    regionCurrencyPattern(locale)?.let { pattern -> decimalFormat.applyPattern(pattern) }
                    decimalFormat.decimalFormatSymbols = decimalFormat.decimalFormatSymbols.apply {
                        currencySymbol = trimmedSymbol
                    }
                }
            }
        }
        // After the currency, which resets the number of decimals
        format.minimumFractionDigits = minimumFractionDigits
        format.maximumFractionDigits = maximumFractionDigits

        // No minus sign for amounts that round to zero
        val roundsToZero = format.format(abs(value)).none { it in '1'..'9' }
        val formatted = format.format(if (roundsToZero) 0.0 else value)

        return if (trimmedSymbol.isEmpty()) formatted else separateLetterSymbol(formatted, trimmedSymbol)
    }

    /**
     * With the System number format, the currency symbol is placed as in the main language of the
     * region: Android's data for English (Slovenia) puts it first ("$1.234,56"), while in Slovenia
     * it goes after the number ("1.234,56 $"). Null when the locale's own pattern is used.
     */
    private fun regionCurrencyPattern(locale: Locale): String? {
        if (numberFormatStyle != NumberFormatStyle.System) return null
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N || locale.country.isEmpty()) return null

        return try {
            // e.g. "und-SI" -> "sl-Latn-SI"
            val regionLocale = ULocale.addLikelySubtags(ULocale("und_" + locale.country)).toLocale()
            if (regionLocale.language == locale.language) return null

            (NumberFormat.getCurrencyInstance(regionLocale) as? DecimalFormat)?.toPattern()
        } catch (e: RuntimeException) {
            // Not available in unit tests
            null
        }
    }

    /**
     * Symbols ending or starting with a letter ("CHF") are kept apart from the digits: Android adds
     * the space itself, other Java versions don't.
     */
    private fun separateLetterSymbol(text: String, symbol: String): String {
        val start = text.indexOf(symbol)
        if (start < 0) return text

        var result = text
        val end = start + symbol.length
        if (symbol.last().isLetter() && end < result.length && (result[end].isDigit() || result[end] == '-')) {
            result = result.substring(0, end) + "\u00A0" + result.substring(end)
        }
        if (symbol.first().isLetter() && start > 0 && result[start - 1].isDigit()) {
            result = result.substring(0, start) + "\u00A0" + result.substring(start)
        }
        return result
    }

    /** Formats a percentage given in percent (2.41 = 2.41%), with the sign, e.g. "+2.41%". */
    fun formatPercentage(percent: Number): String {
        val value = percent.toDouble() / 100
        val formatted = NumberFormat.getPercentInstance(numberLocale()).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }.format(value)

        // Some locales use the Unicode minus sign (−)
        return if (formatted.startsWith("+") || formatted.startsWith("-") || formatted.startsWith("\u2212")) {
            formatted
        } else {
            (if (value >= 0) "+" else "-") + formatted
        }
    }

    /** Formats a share in percent without sign, e.g. "42.5%". */
    fun formatPercentageUnsigned(percent: Number): String {
        return NumberFormat.getPercentInstance(numberLocale()).apply {
            minimumFractionDigits = 1
            maximumFractionDigits = 1
        }.format(percent.toDouble() / 100)
    }

    /** Formats a coin amount with up to 8 decimals, for display, e.g. "1,234.5" or "0,25". */
    fun formatAmount(amount: Double): String {
        return NumberFormat.getNumberInstance(numberLocale()).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 8
        }.format(amount)
    }

    /** Formats a number for a text field: without grouping, with the locale's decimal separator. */
    fun formatForInput(amount: Double): String {
        return NumberFormat.getNumberInstance(numberLocale()).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 8
            isGroupingUsed = false
        }.format(amount)
    }

    /**
     * Parses a number typed by the user, accepting both "." and "," as decimal separator.
     * - With both, the last one is the decimal separator: "1.234,5" and "1,234.5" are 1234.5.
     * - A single separator followed by exactly three digits is a thousands separator when the
     *   locale uses it for grouping: "1.234" is 1234 in Slovenian, 1.234 in English.
     * - Any other single separator is the decimal separator: "0,25" and "0.25" are 0.25.
     */
    fun parseNumber(text: String): Double? {
        val cleaned = text.trim()
            .replace(" ", "")
            .replace("\u00A0", "")
            .replace("\u202F", "")
            .replace("'", "")
            .replace("’", "")
        if (cleaned.isEmpty()) return null

        val lastDot = cleaned.lastIndexOf('.')
        val lastComma = cleaned.lastIndexOf(',')

        val normalized = when {
            lastDot >= 0 && lastComma >= 0 -> {
                val decimal = if (lastDot > lastComma) '.' else ','
                val grouping = if (decimal == '.') ',' else '.'
                cleaned.replace(grouping.toString(), "").replace(decimal, '.')
            }

            lastDot >= 0 || lastComma >= 0 -> {
                val separator = if (lastDot >= 0) '.' else ','
                val occurrences = cleaned.count { it == separator }
                val digitsAfter = cleaned.length - cleaned.lastIndexOf(separator) - 1
                val groupingSeparator = DecimalFormatSymbols.getInstance(numberLocale()).groupingSeparator
                val isGrouping = occurrences > 1 ||
                    (digitsAfter == 3 && separator == groupingSeparator)
                if (isGrouping) {
                    cleaned.replace(separator.toString(), "")
                } else {
                    cleaned.replace(separator, '.')
                }
            }

            else -> cleaned
        }

        return normalized.toDoubleOrNull()?.takeIf { it.isFinite() }
    }

    /** Date and time, e.g. "12/11/26 2:05 PM" or "11. 12. 26 14:05", with the system clock format. */
    fun dateTimeFormatter(): DateTimeFormatter {
        val locale = regionalLocale()
        return patternFormatter(locale, skeleton = "yMd" + timeSkeleton())
            ?: DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT).withLocale(locale)
    }

    /** Date only, e.g. "Dec 11, 2026" or "11 Dec 2026". */
    fun dateFormatter(): DateTimeFormatter {
        return DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(regionalLocale())
    }

    /** Time only, e.g. "14:05" or "2:05 PM", with the system clock format. */
    fun timeFormatter(): DateTimeFormatter {
        val locale = regionalLocale()
        return patternFormatter(locale, skeleton = timeSkeleton())
            ?: DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale)
    }

    /** "Hm" for 24-hour, "hm" for 12-hour, "jm" (the locale's usual clock) when unknown. */
    private fun timeSkeleton(): String = when (is24HourClock) {
        true -> "Hm"
        false -> "hm"
        null -> "jm"
    }

    /**
     * The locale's best pattern for the skeleton (e.g. "yMdHm" → "d. MM. yy HH:mm"), from Android.
     * Null if it is not available (unit tests) or not supported by java.time.
     */
    private fun patternFormatter(locale: Locale, skeleton: String): DateTimeFormatter? {
        return try {
            val pattern = android.text.format.DateFormat.getBestDateTimePattern(locale, skeleton)
            DateTimeFormatter.ofPattern(pattern, locale)
        } catch (e: RuntimeException) {
            null
        }
    }
}

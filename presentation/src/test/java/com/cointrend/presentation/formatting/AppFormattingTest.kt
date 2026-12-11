package com.cointrend.presentation.formatting

import com.cointrend.domain.models.NumberFormatStyle
import org.junit.After
import org.junit.Before
import org.junit.Test
import strikt.api.expectThat
import strikt.assertions.isEqualTo
import strikt.assertions.isNull
import java.util.Locale

class AppFormattingTest {

    private lateinit var originalLocale: Locale

    @Before
    fun setUp() {
        originalLocale = Locale.getDefault()
        AppFormatting.numberFormatStyle = NumberFormatStyle.System
    }

    @After
    fun tearDown() {
        Locale.setDefault(originalLocale)
        AppFormatting.numberFormatStyle = NumberFormatStyle.System
    }

    @Test
    fun `regionalLocale applies the region extension of Android 16+`() {
        Locale.setDefault(Locale.forLanguageTag("en-US-u-rg-sizzzz"))

        val locale = AppFormatting.regionalLocale()

        expectThat(locale.language).isEqualTo("en")
        expectThat(locale.country).isEqualTo("SI")
    }

    @Test
    fun `regionalLocale keeps a locale without region extension`() {
        Locale.setDefault(Locale.forLanguageTag("sl-SI"))

        expectThat(AppFormatting.regionalLocale()).isEqualTo(Locale.forLanguageTag("sl-SI"))
    }

    @Test
    fun `formatCurrency in US English puts the symbol first`() {
        Locale.setDefault(Locale.US)

        expectThat(AppFormatting.formatCurrency(1234.5, "$", 2, 2)).isEqualTo("$1,234.50")
        expectThat(AppFormatting.formatCurrency(-12.3, "$", 2, 2)).isEqualTo("-$12.30")
        expectThat(AppFormatting.formatCurrency(1234.5, "CHF", 2, 2)).isEqualTo("CHF\u00A01,234.50")
        expectThat(AppFormatting.formatCurrency(1234.5, null, 0, 0)).isEqualTo("1,234")
    }

    @Test
    fun `formatCurrency with region Slovenia puts the symbol after the number`() {
        Locale.setDefault(Locale.forLanguageTag("en-US-u-rg-sizzzz"))

        expectThat(AppFormatting.formatCurrency(1234.5, "$", 2, 2)).isEqualTo("1.234,50\u00A0$")
        expectThat(AppFormatting.formatCurrency(-0.001, "$", 2, 2)).isEqualTo("0,00\u00A0$")
    }

    @Test
    fun `formatCurrency with the DotDecimal style ignores the system locale`() {
        Locale.setDefault(Locale.forLanguageTag("sl-SI"))
        AppFormatting.numberFormatStyle = NumberFormatStyle.DotDecimal

        expectThat(AppFormatting.formatCurrency(1234.5, "$", 2, 2)).isEqualTo("$1,234.50")
    }

    @Test
    fun `formatPercentage always shows the sign`() {
        Locale.setDefault(Locale.US)

        expectThat(AppFormatting.formatPercentage(2.41)).isEqualTo("+2.41%")
        expectThat(AppFormatting.formatPercentage(-1.2)).isEqualTo("-1.20%")
    }

    @Test
    fun `parseNumber accepts both decimal separators`() {
        Locale.setDefault(Locale.US)

        expectThat(AppFormatting.parseNumber("0,25")).isEqualTo(0.25)
        expectThat(AppFormatting.parseNumber("0.25")).isEqualTo(0.25)
        expectThat(AppFormatting.parseNumber("1.234,5")).isEqualTo(1234.5)
        expectThat(AppFormatting.parseNumber("1,234.5")).isEqualTo(1234.5)
        expectThat(AppFormatting.parseNumber("1 234,5")).isEqualTo(1234.5)
        expectThat(AppFormatting.parseNumber("abc")).isNull()
        expectThat(AppFormatting.parseNumber("")).isNull()
    }

    @Test
    fun `parseNumber reads a single separator before three digits as the locale does`() {
        Locale.setDefault(Locale.US)
        expectThat(AppFormatting.parseNumber("1.234")).isEqualTo(1.234)
        expectThat(AppFormatting.parseNumber("1,234")).isEqualTo(1234.0)

        Locale.setDefault(Locale.forLanguageTag("sl-SI"))
        expectThat(AppFormatting.parseNumber("1.234")).isEqualTo(1234.0)
        expectThat(AppFormatting.parseNumber("1,234")).isEqualTo(1.234)
    }

    @Test
    fun `formatForInput can be parsed again`() {
        Locale.setDefault(Locale.forLanguageTag("sl-SI"))

        val text = AppFormatting.formatForInput(1234.25)

        expectThat(text).isEqualTo("1234,25")
        expectThat(AppFormatting.parseNumber(text)).isEqualTo(1234.25)
    }
}

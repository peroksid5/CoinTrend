package com.cointrend.data.features.backup

import com.cointrend.domain.features.backup.InvalidBackupFileException
import com.cointrend.domain.features.portfolio.models.Holding
import com.cointrend.domain.models.Coin
import com.cointrend.domain.models.Currency
import org.junit.Test
import strikt.api.expectThat
import strikt.api.expectThrows
import strikt.assertions.containsExactly
import strikt.assertions.hasSize
import strikt.assertions.isEqualTo
import strikt.assertions.isNull

class HoldingsCsvTest {

    private val bitcoin = Holding(
        coin = Coin(id = "bitcoin", name = "Bitcoin", symbol = "btc", image = "https://example.com/btc.png", rank = 1),
        amount = 0.25,
        averageBuyPrice = 42000.5,
        buyPriceCurrency = Currency.EUR,
        note = "Ledger, \"cold\" wallet"
    )

    private val watched = Holding(
        coin = Coin(id = "cardano", name = "Cardano, \"ADA\"", symbol = "ada", image = "", rank = null),
        amount = 0.0,
        averageBuyPrice = null,
        buyPriceCurrency = null
    )

    @Test
    fun `written holdings are read back unchanged`() {
        val csv = HoldingsCsv.write(listOf(bitcoin, watched))

        expectThat(HoldingsCsv.read(csv)).containsExactly(bitcoin, watched)
    }

    @Test
    fun `numbers are written without exponent`() {
        val tiny = bitcoin.copy(amount = 0.00001234)

        val csv = HoldingsCsv.write(listOf(tiny))

        expectThat(csv.lines()[1].split(",")[3]).isEqualTo("0.00001234")
    }

    @Test
    fun `semicolons and decimal commas are accepted`() {
        val csv = "Coin ID;Amount;Buy price;Currency\nbitcoin;0,5;1.234,5;usd\nethereum;;;\n"

        val holdings = HoldingsCsv.read(csv)

        expectThat(holdings).hasSize(2)
        expectThat(holdings[0].amount).isEqualTo(0.5)
        expectThat(holdings[0].averageBuyPrice).isEqualTo(1234.5)
        expectThat(holdings[0].buyPriceCurrency).isEqualTo(Currency.USD)
        expectThat(holdings[0].coin.name).isEqualTo("BITCOIN")
        expectThat(holdings[1].amount).isEqualTo(0.0)
        expectThat(holdings[1].averageBuyPrice).isNull()
    }

    @Test
    fun `a file without coin_id column is refused`() {
        expectThrows<InvalidBackupFileException> {
            HoldingsCsv.read("name,amount\nBitcoin,1\n")
        }
    }

    @Test
    fun `a negative amount is refused`() {
        expectThrows<InvalidBackupFileException> {
            HoldingsCsv.read("coin_id,amount\nbitcoin,-1\n")
        }
    }
}

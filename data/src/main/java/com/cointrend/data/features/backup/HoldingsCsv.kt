package com.cointrend.data.features.backup

import com.cointrend.domain.features.backup.InvalidBackupFileException
import com.cointrend.domain.features.portfolio.models.Holding
import com.cointrend.domain.models.Coin
import com.cointrend.domain.models.Currency
import java.math.BigDecimal

/**
 * Holdings as CSV, e.g. for spreadsheets or other portfolio apps. Watched coins have amount 0.
 *
 * Written with commas and dots ("0.25"), as most programs expect. When reading, the separator can
 * be a comma, a semicolon or a tab, and numbers can use a dot or a comma as decimal separator.
 * Only the coin_id column (CoinGecko id, e.g. "bitcoin") is required.
 */
object HoldingsCsv {

    private val HEADER = listOf(
        "coin_id", "symbol", "name", "amount", "average_buy_price", "buy_price_currency", "image", "rank", "note"
    )

    private const val MAX_ROWS = 5000
    private const val MAX_NOTE_LENGTH = 200

    fun write(holdings: List<Holding>): String {
        val lines = mutableListOf(HEADER.joinToString(","))

        holdings.forEach { holding ->
            lines += listOf(
                holding.coin.id,
                holding.coin.symbol,
                holding.coin.name,
                holding.amount.toPlainNumber(),
                holding.averageBuyPrice?.toPlainNumber().orEmpty(),
                holding.buyPriceCurrency?.name.orEmpty(),
                holding.coin.image,
                holding.coin.rank?.toString().orEmpty(),
                holding.note.orEmpty()
            ).joinToString(",") { it.escaped() }
        }

        return lines.joinToString("\r\n", postfix = "\r\n")
    }

    /** Throws [InvalidBackupFileException] if the file is not valid. */
    fun read(text: String): List<Holding> {
        val content = text.removePrefix("\uFEFF")
        val firstLine = content.lineSequence().firstOrNull { it.isNotBlank() }
            ?: throw InvalidBackupFileException("The file is empty.")

        val delimiter = listOf(',', ';', '\t').maxBy { candidate -> firstLine.count { it == candidate } }
        val rows = parseRows(content, delimiter).filter { row -> row.any { it.isNotBlank() } }

        val header = rows.first().map { it.normalizedColumnName() }
        val idColumn = header.indexOfFirst { it in listOf("coin_id", "id", "coingecko_id") }
        if (idColumn < 0) {
            throw InvalidBackupFileException("The file has no coin_id column with the CoinGecko id of each coin.")
        }

        fun column(vararg names: String) = header.indexOfFirst { it in names }
        val symbolColumn = column("symbol", "ticker")
        val nameColumn = column("name", "coin", "coin_name")
        val amountColumn = column("amount", "quantity", "holdings")
        val buyPriceColumn = column("average_buy_price", "avg_buy_price", "buy_price", "cost_basis")
        val currencyColumn = column("buy_price_currency", "currency")
        val imageColumn = column("image", "image_url")
        val rankColumn = column("rank", "market_cap_rank")
        val noteColumn = column("note", "notes", "comment")

        val dataRows = rows.drop(1)
        if (dataRows.size > MAX_ROWS) {
            throw InvalidBackupFileException("The file has more than $MAX_ROWS coins.")
        }

        val holdings = dataRows.mapIndexed { index, row ->
            val line = index + 2
            fun value(column: Int) = row.getOrNull(column)?.trim().orEmpty()

            val id = value(idColumn).lowercase()
            if (id.isEmpty()) throw InvalidBackupFileException("Missing coin_id in line $line.")

            val amountText = value(amountColumn)
            val amount = if (amountText.isEmpty()) 0.0 else amountText.toNumberOrNull()
            if (amount == null || amount < 0.0) {
                throw InvalidBackupFileException("Invalid amount \"$amountText\" in line $line.")
            }

            val buyPriceText = value(buyPriceColumn)
            val buyPrice = if (buyPriceText.isEmpty()) null else buyPriceText.toNumberOrNull()
            if (buyPriceText.isNotEmpty() && (buyPrice == null || buyPrice < 0.0)) {
                throw InvalidBackupFileException("Invalid buy price \"$buyPriceText\" in line $line.")
            }

            val symbol = value(symbolColumn).ifEmpty { id }.lowercase()

            Holding(
                coin = Coin(
                    id = id,
                    name = value(nameColumn).ifEmpty { symbol.uppercase() },
                    symbol = symbol,
                    image = value(imageColumn),
                    rank = value(rankColumn).toIntOrNull()
                ),
                amount = amount,
                averageBuyPrice = buyPrice,
                buyPriceCurrency = buyPrice?.let {
                    val currencyName = value(currencyColumn).uppercase()
                    Currency.entries.firstOrNull { it.name == currencyName }
                },
                note = value(noteColumn).take(MAX_NOTE_LENGTH).ifEmpty { null }
            )
        }

        // A coin listed twice: the last line counts
        return holdings.associateBy { it.coin.id }.values.toList()
    }

    /** Splits the text into rows and fields, with quoted fields as in RFC 4180. */
    private fun parseRows(text: String, delimiter: Char): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var index = 0

        while (index < text.length) {
            val char = text[index]
            when {
                inQuotes && char == '"' && text.getOrNull(index + 1) == '"' -> {
                    field.append('"')
                    index++
                }
                char == '"' && (inQuotes || field.isEmpty()) -> inQuotes = !inQuotes
                !inQuotes && char == delimiter -> {
                    row += field.toString()
                    field.clear()
                }
                !inQuotes && (char == '\n' || char == '\r') -> {
                    if (char == '\r' && text.getOrNull(index + 1) == '\n') index++
                    row += field.toString()
                    field.clear()
                    rows += row
                    row = mutableListOf()
                }
                else -> field.append(char)
            }
            index++
        }

        if (field.isNotEmpty() || row.isNotEmpty()) {
            row += field.toString()
            rows += row
        }

        return rows
    }

    private fun String.normalizedColumnName(): String {
        return trim().lowercase().replace(' ', '_').replace('-', '_')
    }

    /** "1234.5", "1234,5", "1,234.5", "1.234,5" and "1 234,5" are all 1234.5. */
    private fun String.toNumberOrNull(): Double? {
        val cleaned = replace(" ", "").replace("\u00A0", "").replace("\u202F", "").replace("'", "")
        val lastDot = cleaned.lastIndexOf('.')
        val lastComma = cleaned.lastIndexOf(',')

        val normalized = when {
            lastDot >= 0 && lastComma >= 0 -> {
                if (lastDot > lastComma) cleaned.replace(",", "") else cleaned.replace(".", "").replace(',', '.')
            }
            lastComma >= 0 -> {
                // Several commas are thousands separators ("1,234,567")
                if (cleaned.count { it == ',' } > 1) cleaned.replace(",", "") else cleaned.replace(',', '.')
            }
            else -> {
                // Several dots are thousands separators ("1.234.567")
                if (cleaned.count { it == '.' } > 1) cleaned.replace(".", "") else cleaned
            }
        }

        return normalized.toDoubleOrNull()?.takeIf { it.isFinite() }
    }

    private fun Double.toPlainNumber(): String {
        return BigDecimal.valueOf(this).stripTrailingZeros().toPlainString()
    }

    private fun String.escaped(): String {
        return if (any { it == ',' || it == '"' || it == '\n' || it == '\r' || it == ';' }) {
            "\"" + replace("\"", "\"\"") + "\""
        } else {
            this
        }
    }

}

package com.cointrend.data.security

/**
 * The private part of a holding, stored encrypted. The coin identity is kept in clear
 * because it is needed to join the holdings with the market data and to refresh prices.
 */
data class HoldingPayload(
    val amount: Double,
    val averageBuyPrice: Double?,
    val buyPriceCurrency: String?
) {

    fun encode(): String {
        return listOf(
            VERSION,
            amount.toString(),
            averageBuyPrice?.toString().orEmpty(),
            buyPriceCurrency.orEmpty()
        ).joinToString(SEPARATOR)
    }

    companion object {
        private const val VERSION = "1"
        private const val SEPARATOR = "|"

        /** Returns null if the text is not a valid payload. */
        fun decode(text: String): HoldingPayload? {
            val parts = text.split(SEPARATOR)
            if (parts.size != 4 || parts[0] != VERSION) return null

            val amount = parts[1].toDoubleOrNull() ?: return null
            val averageBuyPrice = if (parts[2].isEmpty()) null else (parts[2].toDoubleOrNull() ?: return null)

            return HoldingPayload(
                amount = amount,
                averageBuyPrice = averageBuyPrice,
                buyPriceCurrency = parts[3].ifEmpty { null }
            )
        }
    }

}

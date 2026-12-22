package com.cointrend.data.security

/**
 * The private part of a holding, stored encrypted. The coin identity is kept in clear
 * because it is needed to join the holdings with the market data and to refresh prices.
 */
data class HoldingPayload(
    val amount: Double,
    val averageBuyPrice: Double?,
    val buyPriceCurrency: String?,
    val note: String? = null
) {

    fun encode(): String {
        return listOf(
            VERSION,
            amount.toString(),
            averageBuyPrice?.toString().orEmpty(),
            buyPriceCurrency.orEmpty(),
            note?.let { escape(it) }.orEmpty()
        ).joinToString(SEPARATOR)
    }

    companion object {
        /** 1: amount, buy price and currency; 2: also the note. */
        private const val VERSION = "2"
        private const val VERSION_WITHOUT_NOTE = "1"
        private const val SEPARATOR = "|"

        /** Returns null if the text is not a valid payload. */
        fun decode(text: String): HoldingPayload? {
            val parts = text.split(SEPARATOR)
            val isValid = (parts.size == 4 && parts[0] == VERSION_WITHOUT_NOTE) ||
                (parts.size == 5 && parts[0] == VERSION)
            if (!isValid) return null

            val amount = parts[1].toDoubleOrNull() ?: return null
            val averageBuyPrice = if (parts[2].isEmpty()) null else (parts[2].toDoubleOrNull() ?: return null)

            return HoldingPayload(
                amount = amount,
                averageBuyPrice = averageBuyPrice,
                buyPriceCurrency = parts[3].ifEmpty { null },
                note = parts.getOrNull(4)?.ifEmpty { null }?.let { unescape(it) }
            )
        }

        // The separator can't appear in the note
        private fun escape(note: String): String = note.replace("%", "%25").replace("|", "%7C")

        private fun unescape(note: String): String = note.replace("%7C", "|").replace("%25", "%")
    }

}

package com.cointrend.domain.exceptions

import java.io.IOException

/**
 * Exception used when the server rejects the personal API key set by the user,
 * e.g. HTTP 401 for a wrong or revoked CoinGecko key.
 */
class InvalidApiKeyException(val serviceName: String, val httpCode: Int) : IOException()

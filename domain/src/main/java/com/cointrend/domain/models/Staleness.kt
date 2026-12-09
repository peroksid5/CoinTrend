package com.cointrend.domain.models

import java.time.Duration
import java.time.LocalDateTime

/**
 * Returns the ids of the coins whose market data should be fetched again: the ones without
 * market data and the ones whose data is older than [maxAgeMinutes].
 * If [maxAgeMinutes] is null all the coins are returned.
 */
fun List<CoinWithMarketData>.idsOfCoinsToRefresh(
    maxAgeMinutes: Long?,
    now: LocalDateTime = LocalDateTime.now()
): List<String> {
    if (maxAgeMinutes == null) return map { it.id }

    return filter { coin ->
        val lastUpdate = coin.marketData?.lastUpdate ?: return@filter true
        Duration.between(lastUpdate, now).toMinutes() >= maxAgeMinutes
    }.map { it.id }
}

/**
 * Coins older than half of the automatic refresh period are refreshed together with the stale ones,
 * so that a single request covers the coins that would become stale soon after.
 */
fun automaticRefreshMaxAgeMinutes(refreshPeriodMinutes: Int): Long {
    return (refreshPeriodMinutes / 2).toLong()
}

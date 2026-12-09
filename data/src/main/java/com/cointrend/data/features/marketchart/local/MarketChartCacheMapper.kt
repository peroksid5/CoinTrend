package com.cointrend.data.features.marketchart.local

import com.cointrend.domain.features.marketchart.models.MarketChartDataPoint
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import javax.inject.Inject

/**
 * Encodes chart points in a compact string ("epochMillis:price;epochMillis:price;...")
 * so that a whole chart is stored in a single row.
 */
class MarketChartCacheMapper @Inject constructor() {

    fun encode(dataPoints: List<MarketChartDataPoint>): String {
        return dataPoints.joinToString(separator = POINTS_SEPARATOR) {
            val millis = it.date.toInstant(ZoneOffset.UTC).toEpochMilli()
            "$millis$VALUES_SEPARATOR${it.price}"
        }
    }

    /** Returns null if the stored string is not valid, so that the chart is fetched again. */
    fun decode(encoded: String): List<MarketChartDataPoint>? {
        if (encoded.isEmpty()) return emptyList()

        return encoded.split(POINTS_SEPARATOR).map { point ->
            val values = point.split(VALUES_SEPARATOR)
            if (values.size != 2) return null

            val millis = values[0].toLongOrNull() ?: return null
            val price = values[1].toDoubleOrNull() ?: return null

            MarketChartDataPoint(
                date = LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneOffset.UTC),
                price = price
            )
        }
    }

    companion object {
        private const val POINTS_SEPARATOR = ";"
        private const val VALUES_SEPARATOR = ":"
    }

}

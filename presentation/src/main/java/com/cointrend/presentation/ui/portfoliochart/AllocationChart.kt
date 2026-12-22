package com.cointrend.presentation.ui.portfoliochart

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cointrend.presentation.models.AllocationUiItem
import com.cointrend.presentation.theme.CoinTrendTheme
import kotlinx.collections.immutable.ImmutableList

/**
 * Colors of the slices, in order. They differ in lightness too, so that they can be told apart in
 * grey (e-ink) and with color blindness; the last one is for "Other".
 */
private val SliceColors = listOf(
    Color(0xFFF2A33A), // orange
    Color(0xFF5B7CFA), // blue
    Color(0xFF2EB67D), // green
    Color(0xFFE5484D), // red
    Color(0xFFB07CFF), // purple
    Color(0xFF00B8D9), // cyan
    Color(0xFFF5D04C), // yellow
    Color(0xFF9E9E9E)  // grey
)

private fun sliceColor(index: Int, isOther: Boolean): Color {
    return if (isOther) SliceColors.last() else SliceColors[index % (SliceColors.size - 1)]
}

/** Donut chart of the portfolio allocation with a legend of coins, shares and values. */
@Composable
fun AllocationChart(
    items: ImmutableList<AllocationUiItem>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Donut(
                items = items,
                modifier = Modifier
                    .size(180.dp)
                    .semantics {
                        contentDescription = "Allocation: " + items.joinToString { "${it.name} ${it.percentage}" }
                    }
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items.forEachIndexed { index, item ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .background(
                                color = sliceColor(index, isOther = item.symbol.isEmpty()),
                                shape = CircleShape
                            )
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Text(
                        modifier = Modifier.weight(1f),
                        text = if (item.symbol.isEmpty()) item.name else "${item.name} (${item.symbol})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CoinTrendTheme.colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = item.value,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CoinTrendTheme.colors.secondaryText,
                        maxLines = 1
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Text(
                        modifier = Modifier.width(56.dp),
                        text = item.percentage,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = CoinTrendTheme.colors.primaryText,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun Donut(
    items: ImmutableList<AllocationUiItem>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.padding(8.dp)) {
        val strokeWidth = size.minDimension * 0.18f
        val diameter = size.minDimension - strokeWidth
        val topLeft = Offset((size.width - diameter) / 2, (size.height - diameter) / 2)
        // A small gap between slices, only when there is more than one
        val gap = if (items.size > 1) 1.5f else 0f

        var startAngle = -90f
        items.forEachIndexed { index, item ->
            val sweep = item.fraction * 360f
            if (sweep - gap > 0f) {
                drawArc(
                    color = sliceColor(index, isOther = item.symbol.isEmpty()),
                    startAngle = startAngle + gap / 2,
                    sweepAngle = sweep - gap,
                    useCenter = false,
                    topLeft = topLeft,
                    size = Size(diameter, diameter),
                    style = Stroke(width = strokeWidth)
                )
            }
            startAngle += sweep
        }
    }
}

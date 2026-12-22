package com.cointrend.presentation.commoncomposables

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.cointrend.presentation.theme.trendBoxStyle
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Colored box with a price change percentage, the same used in the coins lists.
 */
@Composable
fun PriceChangeBox(
    modifier: Modifier = Modifier,
    text: String,
    color: Color,
    width: Dp = 72.dp
) {
    val style = trendBoxStyle(color)

    Card(
        modifier = modifier
            .requiredWidth(width)
            .clearAndSetSemantics { contentDescription = trendDescription(text) },
        shape = MaterialTheme.shapes.small,
        colors = CardDefaults.cardColors(
            containerColor = style.container,
            contentColor = style.content
        ),
        border = style.border
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .padding(horizontal = 8.dp, vertical = 1.dp)
                .align(Alignment.End),
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.End,
            maxLines = 1
        )
    }
}

/** Spoken description of a price change for screen readers, e.g. "up 2.41%". */
fun trendDescription(change: String): String {
    val trimmed = change.trim()
    return when {
        trimmed.startsWith("+") -> "up " + trimmed.removePrefix("+")
        trimmed.startsWith("-") -> "down " + trimmed.removePrefix("-")
        trimmed.startsWith("\u2212") -> "down " + trimmed.removePrefix("\u2212")
        else -> trimmed
    }
}

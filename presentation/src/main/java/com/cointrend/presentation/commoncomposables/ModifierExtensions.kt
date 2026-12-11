package com.cointrend.presentation.commoncomposables

import com.cointrend.presentation.theme.CoinTrendTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import com.google.accompanist.placeholder.PlaceholderHighlight
import com.google.accompanist.placeholder.material.placeholder
import com.google.accompanist.placeholder.shimmer

fun Modifier.shimmer(
    visible: Boolean
): Modifier = composed {
    if (visible) {
        this.placeholder(
            visible = true,
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = MaterialTheme.shapes.small,
            // No moving highlight on e-ink screens, where it would leave ghost images
            highlight = if (CoinTrendTheme.colors.isEink) {
                null
            } else {
                PlaceholderHighlight.shimmer(
                    highlightColor = CoinTrendTheme.colors.primaryText
                )
            }
        )
    } else this
}
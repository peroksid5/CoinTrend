package com.cointrend.presentation.commoncomposables

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.cointrend.presentation.theme.CoinTrendTheme
import kotlinx.coroutines.launch
import kotlin.math.abs

/** Distance a swipe must travel to switch tab. */
private val SwipeThreshold = 72.dp

/** The new tab slides in from this fraction of the width. */
private const val SlideInFraction = 0.2f

/** Dragging towards a side without a tab moves the content this much slower. */
private const val EdgeResistance = 4f

/**
 * Switches between the main tabs with a horizontal swipe. The content follows the finger and the
 * new tab slides in when the swipe is long enough. Vertical scrolling and horizontal gestures of
 * the content itself (lists, menus, drag and drop) take precedence, as they consume the events
 * before this modifier sees them.
 *
 * In the e-ink theme the content does not move: the tab just changes at the end of the swipe.
 */
@Composable
fun Modifier.swipeBetweenTabs(
    enabled: Boolean,
    hasPreviousTab: Boolean,
    hasNextTab: Boolean,
    onSwipeToPreviousTab: () -> Unit,
    onSwipeToNextTab: () -> Unit
): Modifier {
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val thresholdPx = with(LocalDensity.current) { SwipeThreshold.toPx() }
    val animate by rememberUpdatedState(!CoinTrendTheme.colors.isEink)

    val canGoPrevious by rememberUpdatedState(hasPreviousTab)
    val canGoNext by rememberUpdatedState(hasNextTab)
    val goPrevious by rememberUpdatedState(onSwipeToPreviousTab)
    val goNext by rememberUpdatedState(onSwipeToNextTab)

    // pointerInput comes before graphicsLayer, so that moving the content does not change the
    // positions the gesture is measured with
    return this
        .pointerInput(enabled) {
            if (!enabled) return@pointerInput

            var dragged = 0f

            detectHorizontalDragGestures(
                onDragStart = { dragged = 0f },
                onDragEnd = {
                    val total = dragged
                    val width = size.width.toFloat()
                    scope.launch {
                        when {
                            total <= -thresholdPx && canGoNext -> {
                                goNext()
                                if (animate) {
                                    offset.snapTo(width * SlideInFraction)
                                    offset.animateTo(0f)
                                }
                            }

                            total >= thresholdPx && canGoPrevious -> {
                                goPrevious()
                                if (animate) {
                                    offset.snapTo(-width * SlideInFraction)
                                    offset.animateTo(0f)
                                }
                            }

                            else -> if (animate) offset.animateTo(0f) else offset.snapTo(0f)
                        }
                    }
                },
                onDragCancel = {
                    scope.launch { if (animate) offset.animateTo(0f) else offset.snapTo(0f) }
                },
                onHorizontalDrag = { change, dragAmount ->
                    change.consume()
                    val next = dragged + dragAmount
                    val towardsMissingTab = (next < 0f && !canGoNext) || (next > 0f && !canGoPrevious)
                    dragged = if (towardsMissingTab) dragged + dragAmount / EdgeResistance else next
                    val target = dragged
                    if (animate) scope.launch { offset.snapTo(target) }
                }
            )
        }
        .graphicsLayer {
            translationX = offset.value
            alpha = 1f - (abs(offset.value) / size.width.coerceAtLeast(1f)).coerceAtMost(0.5f)
        }
}

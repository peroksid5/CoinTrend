package com.cointrend.presentation.ui.portfolio

import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.cointrend.presentation.commoncomposables.TitleWithLastUpdate
import com.cointrend.presentation.commoncomposables.AutoShrinkText
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Visibility
import com.cointrend.presentation.theme.einkCardBorder
import com.cointrend.presentation.theme.CoinTrendTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.ui.draw.shadow
import com.cointrend.presentation.models.PortfolioSortUi
import androidx.compose.foundation.lazy.rememberLazyListState
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import com.cointrend.presentation.commoncomposables.PriceChangeBox
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.cointrend.presentation.commoncomposables.CoinIcon
import com.cointrend.presentation.commoncomposables.shimmer
import com.cointrend.presentation.models.BottomNavigationItem
import com.cointrend.presentation.models.CoinsListUiState
import com.cointrend.presentation.models.HoldingUiItem
import com.cointrend.presentation.models.PortfolioSummaryUiData
import com.cointrend.presentation.models.Screen
import com.cointrend.presentation.theme.MainHorizontalPadding
import com.cointrend.presentation.commoncomposables.LastUpdateDateText
import com.google.accompanist.swiperefresh.SwipeRefresh
import com.google.accompanist.swiperefresh.rememberSwipeRefreshState
import dev.olshevski.navigation.reimagined.NavController
import dev.olshevski.navigation.reimagined.hilt.hiltViewModel
import dev.olshevski.navigation.reimagined.navigate


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PortfolioScreen(
    navController: NavController<Screen>,
    viewModel: PortfolioViewModel = hiltViewModel()
) {

    val swipeRefreshState = remember {
        derivedStateOf {
            viewModel.state.state == CoinsListUiState.Refreshing(isAutomaticRefresh = false)
        }
    }

    val automaticRefreshState = remember {
        derivedStateOf {
            viewModel.state.state == CoinsListUiState.Refreshing(isAutomaticRefresh = true)
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }

    var showSortMenu by remember { mutableStateOf(false) }
    val isCustomOrder = viewModel.state.sort == PortfolioSortUi.Custom

    val lazyListState = rememberLazyListState()
    val haptics = LocalHapticFeedback.current

    // Only the coins are wrapped in ReorderableItem: the other items (summary, hints) can't be moved
    val reorderableState = rememberReorderableLazyListState(lazyListState) { from, to ->
        val fromId = from.key as? String
        val toId = to.key as? String
        if (fromId != null && toId != null) {
            viewModel.onHoldingMoved(fromCoinId = fromId, toCoinId = toId)
            // A light tick each time the coin passes another
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val isDragging = remember {
        derivedStateOf { reorderableState.isAnyItemDragging }
    }

    DisposableEffect(key1 = null) {
        viewModel.init()

        onDispose {
            viewModel.onDispose()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { navController.navigate(Screen.AddHolding) },
                shape = CircleShape,
                containerColor = CoinTrendTheme.colors.primaryText,
                contentColor = CoinTrendTheme.colors.background
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add a coin to the portfolio"
                )
            }
        },
        topBar = {
            TopAppBar(
                title = {
                    // The last update goes under the title, leaving room for the buttons
                    TitleWithLastUpdate(
                        title = stringResource(id = BottomNavigationItem.Portfolio.title),
                        lastUpdateDate = viewModel.state.lastUpdateDate,
                        isRefreshing = automaticRefreshState.value
                    )
                },
                actions = {

                    IconButton(onClick = { viewModel.onHideValuesToggled() }) {
                        Icon(
                            imageVector = if (viewModel.state.isValuesHidden) {
                                Icons.Default.VisibilityOff
                            } else {
                                Icons.Default.Visibility
                            },
                            contentDescription = if (viewModel.state.isValuesHidden) "Show values" else "Hide values",
                            tint = CoinTrendTheme.colors.primaryText
                        )
                    }

                    Box {
                        IconButton(onClick = { showSortMenu = true }) {
                            Icon(
                                imageVector = Icons.Default.SwapVert,
                                contentDescription = "Sort the portfolio",
                                tint = CoinTrendTheme.colors.primaryText
                            )
                        }

                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false }
                        ) {
                            PortfolioSortUi.entries.forEach { sortUi ->
                                DropdownMenuItem(
                                    text = { Text(text = sortUi.uiString) },
                                    trailingIcon = {
                                        if (sortUi == viewModel.state.sort) {
                                            Icon(imageVector = Icons.Default.Check, contentDescription = "Selected")
                                        }
                                    },
                                    onClick = {
                                        showSortMenu = false
                                        viewModel.onSortSelected(sortUi)
                                    }
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->

        SwipeRefresh(
            state = rememberSwipeRefreshState(isRefreshing = swipeRefreshState.value),
            onRefresh = { viewModel.onSwipeRefresh() },
            modifier = Modifier.fillMaxSize(),
            swipeEnabled = !isDragging.value,
            indicatorPadding = innerPadding,
        ) {

            LazyColumn(
                modifier = Modifier.fillMaxHeight(),
                state = lazyListState,
                contentPadding = PaddingValues(
                    top = innerPadding.calculateTopPadding(),
                    start = innerPadding.calculateStartPadding(LayoutDirection.Ltr),
                    end = innerPadding.calculateEndPadding(LayoutDirection.Ltr),
                    bottom = 96.dp // Space for the add button
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                val summary = viewModel.state.summary
                val holdings = viewModel.state.holdings

                if (viewModel.state.isKeyLost) {
                    item(key = "key_lost") {
                        KeyLostCard(
                            modifier = Modifier.padding(horizontal = MainHorizontalPadding),
                            onResetClick = { viewModel.onResetPortfolioClick() }
                        )
                    }
                }

                if (summary != null && viewModel.state.hasOwnedHoldings) {
                    item(key = "summary") {
                        PortfolioSummaryCard(
                            modifier = Modifier.padding(horizontal = MainHorizontalPadding),
                            summary = summary,
                            onClick = { navController.navigate(Screen.PortfolioChart) }
                        )
                    }
                }

                if (isCustomOrder && holdings.size > 1) {
                    item(key = "custom_order_hint") {
                        Text(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = MainHorizontalPadding),
                            text = "Long press and drag a coin to move it.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CoinTrendTheme.colors.secondaryText,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                if (summary != null && holdings.isEmpty()) {
                    item(key = "empty") {
                        EmptyPortfolioMessage()
                    }
                }

                items(holdings, key = { it.coin.id }) { item ->
                    ReorderableItem(reorderableState, key = item.coin.id) { isItemDragging ->
                        val elevation = animateDpAsState(if (isItemDragging) 16.dp else 0.dp, label = "elevation")

                        // Haptic feedback when the coin is picked up
                        LaunchedEffect(isItemDragging) {
                            if (isItemDragging) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        }

                        HoldingItem(
                            modifier = Modifier
                                .padding(horizontal = MainHorizontalPadding)
                                .shadow(elevation = elevation.value, shape = MaterialTheme.shapes.large)
                                // In custom order the coins can be moved with a long press
                                .longPressDraggableHandle(enabled = isCustomOrder),
                            item = item,
                            onClick = {
                                if (!isDragging.value) {
                                    navController.navigate(
                                        Screen.CoinDetail(coinDetailMainData = item.coin)
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }

        when (val state = viewModel.state.state) {
            is CoinsListUiState.Error -> {
                LaunchedEffect(key1 = snackbarHostState) {
                    val result = snackbarHostState.showSnackbar(
                        message = state.message,
                        actionLabel = "Retry",
                        withDismissAction = true,
                        duration = SnackbarDuration.Indefinite
                    )

                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.onRetryClick()
                    }
                }
            }
            else -> {
                // If Idle do nothing whereas Refreshing is handled by SwipeRefresh
            }
        }
    }
}

@Composable
private fun PortfolioSummaryCard(
    modifier: Modifier = Modifier,
    summary: PortfolioSummaryUiData,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        colors = CardDefaults.cardColors(
            contentColor = CoinTrendTheme.colors.primaryText
        ),
        border = einkCardBorder(),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // The card opens the value chart and the allocation
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    modifier = Modifier.weight(1f),
                    text = "Total value",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CoinTrendTheme.colors.secondaryText
                )
                Text(
                    text = "Chart",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CoinTrendTheme.colors.secondaryText
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = CoinTrendTheme.colors.secondaryText
                )
            }

            AutoShrinkText(
                text = summary.totalValue,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            if (summary.periodChangePercentage != null) {
                SummaryChip(
                    text = listOfNotNull(
                        summary.periodChange,
                        "(${summary.periodChangePercentage})",
                        summary.periodLabel
                    ).joinToString(" "),
                    color = summary.periodTrendColor
                )
            }

            if (summary.profitAndLoss != null) {
                SummaryChip(
                    text = "P&L " + listOfNotNull(
                        summary.profitAndLoss,
                        summary.profitAndLossPercentage?.let { "($it)" }
                    ).joinToString(" "),
                    color = summary.trendColor
                )
            }

            if (summary.note != null) {
                Text(
                    text = summary.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = CoinTrendTheme.colors.secondaryText
                )
            }
        }
    }
}

/** A change (period or P&L) in the color of its trend, on a light tint of the same color. */
@Composable
private fun SummaryChip(text: String, color: Color) {
    val isEink = CoinTrendTheme.colors.isEink

    Text(
        modifier = Modifier
            .background(
                color = if (isEink) Color.Transparent else color.copy(alpha = 0.14f),
                shape = MaterialTheme.shapes.small
            )
            .then(
                if (isEink) {
                    Modifier.border(1.dp, CoinTrendTheme.colors.primaryText, MaterialTheme.shapes.small)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 8.dp, vertical = 4.dp),
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = if (isEink) CoinTrendTheme.colors.primaryText else color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

/**
 * Same layout as the coins in the Market list: name and amount on the left,
 * value and price change box on the right, plus the P&L when a buy price is available.
 */
@Composable
private fun HoldingItem(
    modifier: Modifier = Modifier,
    item: HoldingUiItem,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        colors = CardDefaults.cardColors(
            contentColor = CoinTrendTheme.colors.primaryText
        ),
        shape = MaterialTheme.shapes.large
    ) {
        Row(
            modifier = Modifier
                .padding(8.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CoinIcon(imageUrl = item.coin.imageUrl)

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = item.coin.name,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                AutoShrinkText(
                    text = if (item.isWatched) item.coin.symbol.uppercase() else "${item.amount} @ ${item.price}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CoinTrendTheme.colors.secondaryText,
                    fontWeight = FontWeight.Medium
                )

                val pnlText = listOfNotNull(
                    item.profitAndLoss,
                    item.profitAndLossPercentage?.let { "($it)" }
                ).joinToString(" ")

                if (pnlText.isNotEmpty()) {
                    Text(
                        modifier = Modifier.shimmer(visible = item.isMarketDataMissing),
                        text = "P&L $pnlText",
                        style = MaterialTheme.typography.bodySmall,
                        color = item.trendColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                item.note?.let { note ->
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        fontStyle = FontStyle.Italic,
                        color = CoinTrendTheme.colors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(
                modifier = Modifier.width(IntrinsicSize.Max),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    modifier = Modifier.shimmer(visible = item.isMarketDataMissing),
                    // Watched coins show the price, like the Market list
                    text = if (item.isWatched) item.price else item.value,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )

                Spacer(modifier = Modifier.padding(1.dp))

                PriceChangeBox(
                    modifier = Modifier.shimmer(visible = item.isMarketDataMissing),
                    text = item.periodChangePercentage,
                    color = item.periodTrendColor
                )
            }
        }
    }
}

@Composable
private fun EmptyPortfolioMessage() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "No holdings yet",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            color = CoinTrendTheme.colors.primaryText,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Tap the + button to add a coin, or the star or wallet icon on any coin page. Coins with amount 0 are watched.",
            style = MaterialTheme.typography.bodyMedium,
            color = CoinTrendTheme.colors.secondaryText,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun KeyLostCard(
    modifier: Modifier = Modifier,
    onResetClick: () -> Unit
) {
    var showConfirmation by remember { mutableStateOf(false) }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            contentColor = CoinTrendTheme.colors.primaryText
        ),
        border = einkCardBorder(),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Portfolio can't be decrypted",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "The key protecting your portfolio is no longer available, for example because the screen lock was removed. " +
                        "Reset the portfolio to start again, then import a backup from Settings if you have one.",
                style = MaterialTheme.typography.bodyMedium,
                color = CoinTrendTheme.colors.secondaryText
            )
            TextButton(onClick = { showConfirmation = true }) {
                Text(text = "Reset portfolio", color = CoinTrendTheme.colors.primaryText)
            }
        }
    }

    if (showConfirmation) {
        AlertDialog(
            onDismissRequest = { showConfirmation = false },
            title = { Text(text = "Reset portfolio?") },
            text = { Text(text = "All the coins in your portfolio will be deleted and the app lock turned off. Settings are kept.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmation = false
                        onResetClick()
                    }
                ) {
                    Text(text = "Reset", color = CoinTrendTheme.colors.primaryText)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmation = false }) {
                    Text(text = "Cancel", color = CoinTrendTheme.colors.secondaryText)
                }
            }
        )
    }
}

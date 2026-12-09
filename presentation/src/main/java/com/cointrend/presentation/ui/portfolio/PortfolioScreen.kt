package com.cointrend.presentation.ui.portfolio

import com.cointrend.presentation.theme.CoinTrendTheme
import androidx.compose.foundation.layout.Arrangement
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
import com.cointrend.presentation.ui.favouritecoins.LastUpdateDateText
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

    DisposableEffect(key1 = null) {
        viewModel.init()

        onDispose {
            viewModel.onDispose()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(id = BottomNavigationItem.Portfolio.title)) },
                actions = {
                    LastUpdateDateText(
                        modifier = Modifier.padding(end = 16.dp),
                        lastUpdateDate = viewModel.state.lastUpdateDate,
                        isRefreshing = automaticRefreshState.value
                    )
                }
            )
        }
    ) { innerPadding ->

        SwipeRefresh(
            state = rememberSwipeRefreshState(isRefreshing = swipeRefreshState.value),
            onRefresh = { viewModel.onSwipeRefresh() },
            modifier = Modifier.fillMaxSize(),
            indicatorPadding = innerPadding,
        ) {

            LazyColumn(
                modifier = Modifier.fillMaxHeight(),
                contentPadding = PaddingValues(
                    top = innerPadding.calculateTopPadding(),
                    start = innerPadding.calculateStartPadding(LayoutDirection.Ltr),
                    end = innerPadding.calculateEndPadding(LayoutDirection.Ltr),
                    bottom = 32.dp
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                val summary = viewModel.state.summary
                val holdings = viewModel.state.holdings

                if (summary != null && holdings.isNotEmpty()) {
                    item(key = "summary") {
                        PortfolioSummaryCard(
                            modifier = Modifier.padding(horizontal = MainHorizontalPadding),
                            summary = summary
                        )
                    }
                }

                if (summary != null && holdings.isEmpty()) {
                    item(key = "empty") {
                        EmptyPortfolioMessage()
                    }
                }

                items(holdings, key = { it.coin.id }) { item ->
                    HoldingItem(
                        modifier = Modifier.padding(horizontal = MainHorizontalPadding),
                        item = item,
                        onClick = {
                            navController.navigate(
                                Screen.CoinDetail(coinDetailMainData = item.coin)
                            )
                        }
                    )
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
    summary: PortfolioSummaryUiData
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            contentColor = CoinTrendTheme.colors.primaryText
        ),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Total value",
                style = MaterialTheme.typography.bodyMedium,
                color = CoinTrendTheme.colors.secondaryText
            )

            Text(
                text = summary.totalValue,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            if (summary.profitAndLoss != null) {
                Text(
                    text = listOfNotNull(
                        summary.profitAndLoss,
                        summary.profitAndLossPercentage?.let { "($it)" }
                    ).joinToString(" "),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = summary.trendColor
                )
            }

            if (summary.note != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = summary.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = CoinTrendTheme.colors.secondaryText
                )
            }
        }
    }
}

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
                Text(
                    text = item.amount,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CoinTrendTheme.colors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    modifier = Modifier.shimmer(visible = item.isMarketDataMissing),
                    text = item.value,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )

                val pnlText = listOfNotNull(
                    item.profitAndLoss,
                    item.profitAndLossPercentage?.let { "($it)" }
                ).joinToString(" ")

                Text(
                    modifier = Modifier.shimmer(visible = item.isMarketDataMissing),
                    text = pnlText.ifEmpty { "@ ${item.price}" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (pnlText.isEmpty()) CoinTrendTheme.colors.secondaryText else item.trendColor,
                    maxLines = 1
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
            text = "Open a coin and tap the wallet icon to add how much you own.",
            style = MaterialTheme.typography.bodyMedium,
            color = CoinTrendTheme.colors.secondaryText,
            textAlign = TextAlign.Center
        )
    }
}

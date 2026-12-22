package com.cointrend.presentation.ui.portfoliochart

import com.cointrend.presentation.commoncomposables.trendDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import com.cointrend.presentation.commoncomposables.SectionTitle
import com.cointrend.presentation.theme.cardSurface
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cointrend.presentation.R
import com.cointrend.presentation.commoncomposables.LoadingItem
import com.cointrend.presentation.commoncomposables.PriceChangeBox
import com.cointrend.presentation.customcomposables.LineChart
import com.cointrend.presentation.customcomposables.SegmentText
import com.cointrend.presentation.customcomposables.SegmentedControl
import com.cointrend.presentation.models.CoinMarketChartState
import com.cointrend.presentation.models.Screen
import com.cointrend.presentation.theme.CoinTrendTheme
import com.cointrend.presentation.ui.coindetail.SectionInfoItem
import dev.olshevski.navigation.reimagined.NavController
import dev.olshevski.navigation.reimagined.hilt.hiltViewModel
import dev.olshevski.navigation.reimagined.pop

/**
 * Value over time of the coins currently owned, with a selectable period like the coin chart.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PortfolioChartScreen(
    navController: NavController<Screen>,
    viewModel: PortfolioChartViewModel = hiltViewModel()
) {

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Portfolio value") },
                navigationIcon = {
                    IconButton(onClick = { navController.pop() }) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_arrow_back_ios),
                            contentDescription = "Return to previous screen",
                            modifier = Modifier.padding(start = 12.dp)
                        )
                    }
                }
            )
        }
    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp),
                verticalArrangement = Arrangement.Center
            ) {
                when (val chartState = viewModel.state.chartState) {
                    is CoinMarketChartState.Success -> {
                        val data = chartState.data

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Value ${data.startPriceDate}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CoinTrendTheme.colors.secondaryText,
                                    maxLines = 1
                                )
                                Text(
                                    text = data.startPrice,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CoinTrendTheme.colors.primaryText,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1
                                )
                            }

                            PriceChangeBox(
                                text = data.priceChangePercentage,
                                color = data.trendColor,
                                width = 88.dp
                            )
                        }

                        Spacer(modifier = Modifier.size(16.dp))

                        LineChart(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .semantics {
                                    contentDescription = "Portfolio value chart: from ${data.startPrice}, " +
                                        "${trendDescription(data.priceChangePercentage)}; " +
                                        "highest ${data.highestPrice}, lowest ${data.lowestPrice}"
                                },
                            data = data.chartData,
                            graphColor = data.trendColor,
                            showDashedLine = true,
                            showYLabels = true
                        )
                    }

                    is CoinMarketChartState.Loading -> {
                        LoadingItem(
                            modifier = Modifier.fillMaxSize(),
                            text = "Loading the prices of your coins..."
                        )
                    }

                    is CoinMarketChartState.Error -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = chartState.message,
                                color = CoinTrendTheme.colors.primaryText,
                                textAlign = TextAlign.Center
                            )
                            TextButton(onClick = { viewModel.onRetryClick() }) {
                                Text(text = "Retry", color = CoinTrendTheme.colors.primaryText)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.size(16.dp))

            SegmentedControl(
                viewModel.state.timeRangeOptions,
                viewModel.state.selectedTimeRange,
                onSegmentSelected = { viewModel.onTimeRangeSelected(it) },
                modifier = Modifier
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 8.dp)
            ) {
                SegmentText(it.uiString)
            }

            val successState = viewModel.state.chartState as? CoinMarketChartState.Success
            if (successState != null) {
                Spacer(modifier = Modifier.size(16.dp))

                Column(
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .cardSurface(
                            colors = CoinTrendTheme.colors,
                            shape = MaterialTheme.shapes.large
                        )
                ) {
                    SectionInfoItem(
                        name = "Highest value (${successState.data.highestPriceDate})",
                        value = successState.data.highestPrice,
                        showDivider = true
                    )
                    SectionInfoItem(
                        name = "Lowest value (${successState.data.lowestPriceDate})",
                        value = successState.data.lowestPrice,
                        showDivider = false
                    )
                }
            }

            Text(
                modifier = Modifier.padding(16.dp),
                text = "The chart shows what the coins you own today were worth over the period, " +
                        "at past prices. Buys and sells made during the period are not taken into account. " +
                        "Watched coins are not included.",
                style = MaterialTheme.typography.bodySmall,
                color = CoinTrendTheme.colors.secondaryText
            )

            if (viewModel.state.allocation.isNotEmpty()) {
                Spacer(modifier = Modifier.size(8.dp))

                SectionTitle(
                    title = "Allocation",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )

                AllocationChart(
                    items = viewModel.state.allocation,
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .cardSurface(
                            colors = CoinTrendTheme.colors,
                            shape = MaterialTheme.shapes.large
                        )
                        .padding(16.dp)
                )
            }

            Spacer(modifier = Modifier.size(32.dp))
        }
    }
}

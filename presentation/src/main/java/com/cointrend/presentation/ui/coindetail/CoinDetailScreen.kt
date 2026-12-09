package com.cointrend.presentation.ui.coindetail

import com.cointrend.presentation.theme.CoinTrendTheme
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Grade
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Grade
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextButton
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.os.bundleOf
import com.cointrend.presentation.R
import com.cointrend.presentation.commoncomposables.CoinIcon
import com.cointrend.presentation.commoncomposables.LoadingItem
import com.cointrend.presentation.commoncomposables.SectionTitle
import com.cointrend.presentation.customcomposables.LineChart
import com.cointrend.presentation.customcomposables.SegmentText
import com.cointrend.presentation.customcomposables.SegmentedControl
import com.cointrend.presentation.customcomposables.sharedelements.SharedElement
import com.cointrend.presentation.models.COIN_DETAIL_PARAMETER
import com.cointrend.presentation.models.COIN_DETAIL_SCREEN_KEY
import com.cointrend.presentation.models.CoinMarketChartState
import com.cointrend.presentation.models.CoinMarketDataState
import com.cointrend.presentation.models.CoinUiItem
import com.cointrend.presentation.models.HoldingDetailUiData
import com.cointrend.presentation.models.Screen
import dev.olshevski.navigation.reimagined.NavController
import dev.olshevski.navigation.reimagined.hilt.hiltViewModel
import dev.olshevski.navigation.reimagined.pop

private val defaultHorizontalPadding = 16.dp


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoinDetailScreen(
    coinDetailMainUiData: CoinUiItem,
    navController: NavController<Screen>,
    viewModel: CoinDetailViewModel = hiltViewModel(
        defaultArguments = bundleOf(COIN_DETAIL_PARAMETER to coinDetailMainUiData)
    )
) {

    val snackbarHostState = remember { SnackbarHostState() }

    var showHoldingDialog by rememberSaveable { mutableStateOf(false) }

    if (showHoldingDialog) {
        HoldingDialog(
            coinSymbol = coinDetailMainUiData.symbol.uppercase(),
            currencyLabel = viewModel.state.currencyLabel,
            holding = viewModel.state.holding,
            onSave = { amount, averageBuyPrice ->
                if (viewModel.onSaveHolding(amountText = amount, averageBuyPriceText = averageBuyPrice)) {
                    showHoldingDialog = false
                    true
                } else false
            },
            onRemove = {
                viewModel.onRemoveHolding()
                showHoldingDialog = false
            },
            onDismiss = { showHoldingDialog = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = { navController.pop() }) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_arrow_back_ios),
                            contentDescription = "Return to previous screen",
                            modifier = Modifier.padding(start = 12.dp)
                        )
                    }
                },
                actions = {
                    /*
                    IconButton(onClick = {}) {
                        Icon(
                            imageVector = Icons.Filled.Notifications,
                            contentDescription = "Localized description",
                            tint = Favourite
                        )
                    }

                     */

                    IconButton(
                        onClick = { showHoldingDialog = true }
                    ) {
                        Icon(
                            imageVector = if (viewModel.state.holding != null) Icons.Filled.AccountBalanceWallet else Icons.Outlined.AccountBalanceWallet,
                            contentDescription = if (viewModel.state.holding != null) "Edit your holding of this coin" else "Add this coin to your portfolio",
                            tint = CoinTrendTheme.colors.primaryText
                        )
                    }

                    IconButton(
                        onClick = {
                            viewModel.onFavouriteButtonClick()
                        }
                    ) {
                        Icon(
                            imageVector = if (viewModel.state.isFavourite) Icons.Filled.Grade else Icons.Outlined.Grade,
                            contentDescription = if (viewModel.state.isFavourite) "Remove this coin from favourites" else "Add this coin to favourites",
                            tint = CoinTrendTheme.colors.primaryText
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = innerPadding.calculateTopPadding(),
                    start = innerPadding.calculateStartPadding(LayoutDirection.Ltr),
                    end = innerPadding.calculateEndPadding(LayoutDirection.Ltr)
                ),
            contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.Top,
            horizontalAlignment = Alignment.Start,
        ) {

            item {
                Header(coinDetailMainUiData)
                Spacer(modifier = Modifier.size(16.dp))
            }

            item {
                Price(state = viewModel.state.coinMarketDataState)
            }

            // Price percentage + Chart + Segmented Controls
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .requiredHeight(190.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.End
                ) {

                    when (val state = viewModel.state.coinMarketChartState) {
                        is CoinMarketChartState.Success -> {

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = defaultHorizontalPadding),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {

                                Column {

                                    Text(
                                        text = "Price ${state.data.startPriceDate}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        textAlign = TextAlign.Start,
                                        color = CoinTrendTheme.colors.secondaryText,
                                        maxLines = 1
                                    )

                                    Text(
                                        text = state.data.startPrice,
                                        style = MaterialTheme.typography.bodyMedium,
                                        textAlign = TextAlign.Start,
                                        color = CoinTrendTheme.colors.primaryText,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1
                                    )

                                }

                                Card(
                                    modifier = Modifier
                                        .sizeIn(minWidth = 72.dp),
                                    shape = MaterialTheme.shapes.small,
                                    colors = CardDefaults.cardColors(
                                        containerColor = state.data.trendColor,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Text(
                                        text = state.data.priceChangePercentage,
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier
                                            .padding(horizontal = 8.dp, vertical = 1.dp)
                                            .align(Alignment.End),
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.End,
                                        maxLines = 1
                                    )
                                }

                            }

                            Spacer(modifier = Modifier.size(16.dp))

                            AnimatedVisibility(
                                visible = viewModel.state.isMarketChartVisible,
                                exit = ExitTransition.None
                            ) {

                                LineChart(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillMaxHeight(),
                                    data = state.data.chartData,
                                    graphColor = state.data.trendColor,
                                    showDashedLine = true,
                                    showYLabels = true
                                )
                            }

                            LaunchedEffect(null) {
                                viewModel.showMarketChart()
                            }

                        }
                        is CoinMarketChartState.Loading -> {
                            LoadingItem(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(),
                                text = "Loading chart data..."
                            )
                        }
                        is CoinMarketChartState.Error -> {
                            Text(
                                text = "Error loading chart data.",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .wrapContentHeight(align = Alignment.CenterVertically)
                                    .padding(16.dp),
                                color = CoinTrendTheme.colors.primaryText,
                                textAlign = TextAlign.Center
                            )

                            LaunchedEffect(key1 = snackbarHostState) {

                                val result = snackbarHostState.showSnackbar(
                                    message = state.message,
                                    actionLabel = "Retry",
                                    withDismissAction = true,
                                    duration = SnackbarDuration.Indefinite
                                )

                                if (result == SnackbarResult.ActionPerformed) {
                                    viewModel.onMarketChartErrorRetry()
                                }

                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.size(16.dp))

                SegmentedControl(
                    viewModel.state.marketChartTimeRangeOptions,
                    viewModel.state.marketChartTimeRangeSelected,
                    onSegmentSelected = {
                        viewModel.onTimeRangeSelected(it)
                    },
                    modifier = Modifier
                        .heightIn(min = 56.dp)
                        .padding(horizontal = 8.dp)
                ) {
                    SegmentText(it.uiString)
                }
            }

            item {
                Spacer(modifier = Modifier.size(16.dp))
                SectionTitle(
                    title = "Market Data",
                    modifier = Modifier.padding(defaultHorizontalPadding)
                )
            }

            item {

                Column(
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .background(
                            color = CoinTrendTheme.colors.cardBackground,
                            shape = MaterialTheme.shapes.large
                        ),
                ) {

                    when (val state = viewModel.state.coinMarketDataState) {
                        is CoinMarketDataState.Success -> {
                            val list = state.data.marketDataList

                            list.forEachIndexed { index, pair ->
                                SectionInfoItem(
                                    name = pair.first,
                                    value = pair.second,
                                    showDivider = index != list.lastIndex
                                )
                            }
                        }
                        is CoinMarketDataState.Error -> {
                            Text(
                                text = "Error loading market data.",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .wrapContentHeight(align = Alignment.CenterVertically)
                                    .padding(16.dp),
                                color = CoinTrendTheme.colors.primaryText,
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.bodyMedium
                            )

                            LaunchedEffect(key1 = snackbarHostState) {

                                val result = snackbarHostState.showSnackbar(
                                    message = state.message,
                                    actionLabel = "Retry",
                                    withDismissAction = true,
                                    duration = SnackbarDuration.Indefinite
                                )

                                if (result == SnackbarResult.ActionPerformed) {
                                    viewModel.onMarketDataErrorRetry()
                                }

                            }
                        }
                        else -> {
                            LoadingItem(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .wrapContentHeight(align = Alignment.CenterVertically)
                                    .padding(16.dp),
                                text = "Loading market data..."
                            )
                        }
                    }

                }
            }

        }

    }

}

@Composable
fun SectionInfoItem(
    name: String,
    value: String,
    showDivider: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(defaultHorizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = name,
            color = CoinTrendTheme.colors.secondaryText,
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(modifier = Modifier.size(8.dp))

        Text(
            text = value,
            fontWeight = FontWeight.SemiBold,
            color = CoinTrendTheme.colors.primaryText,
            style = MaterialTheme.typography.bodyMedium
        )
    }

    if (showDivider) {
        HorizontalDivider(
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .alpha(.2f),
            color = CoinTrendTheme.colors.secondaryText
        )
    }
}

@Composable
fun PriceText(
    modifier: Modifier,
    price: String?
) {
    Text(
        modifier = modifier.alpha(
            alpha = if (price == null) 0f else 1f
        ),
        textAlign = TextAlign.End,
        text = price ?: "000000000",
        style = MaterialTheme.typography.headlineLarge,
        fontWeight = FontWeight.Medium,
        color = CoinTrendTheme.colors.primaryText,
        maxLines = 1
    )
}

@Composable
fun Header(coinDetailMainUiData: CoinUiItem) {
    Row(
        modifier = Modifier
            .padding(horizontal = defaultHorizontalPadding)
            .fillMaxWidth()
            .wrapContentHeight()
            .background(MaterialTheme.colorScheme.background),
        verticalAlignment = Alignment.CenterVertically
    ) {

        SharedElement(key = coinDetailMainUiData.imageUrl, screenKey = COIN_DETAIL_SCREEN_KEY) {
            CoinIcon(
                imageUrl = coinDetailMainUiData.imageUrl,
                size = 50.dp,
                shape = MaterialTheme.shapes.large
            )
        }

        Spacer(modifier = Modifier.size(16.dp))

        Column {
            Text(
                text = coinDetailMainUiData.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = CoinTrendTheme.colors.primaryText
            )
            Text(
                text = coinDetailMainUiData.symbol,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = CoinTrendTheme.colors.secondaryText
            )
        }

    }
}

@Composable
fun Price(state: CoinMarketDataState) {
    when (state) {
        is CoinMarketDataState.Success -> PriceText(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = defaultHorizontalPadding),
            price = state.data.price
        )
        else -> Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            PriceText(
                modifier = Modifier
                    .wrapContentWidth(align = Alignment.End)
                    .padding(horizontal = defaultHorizontalPadding),
                price = null
            )
        }
    }
}


@Composable
private fun HoldingDialog(
    coinSymbol: String,
    currencyLabel: String,
    holding: HoldingDetailUiData?,
    onSave: (amount: String, averageBuyPrice: String) -> Boolean,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    var amount by rememberSaveable { mutableStateOf(holding?.amount.orEmpty()) }
    var averageBuyPrice by rememberSaveable { mutableStateOf(holding?.averageBuyPrice.orEmpty()) }
    var showError by rememberSaveable { mutableStateOf(false) }

    val supportingMessage = when {
        showError -> "Please enter valid positive numbers."
        holding?.buyPriceInOtherCurrency == true -> "Your previous buy price was in another currency."
        else -> null
    }

    // The Material primary color matches the background in this app's themes,
    // so the focused state uses the text color to stay visible.
    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = CoinTrendTheme.colors.primaryText,
        focusedLabelColor = CoinTrendTheme.colors.primaryText,
        cursorColor = CoinTrendTheme.colors.primaryText
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = if (holding != null) "Edit holding" else "Add to portfolio") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = amount,
                    onValueChange = {
                        amount = it
                        showError = false
                    },
                    label = { Text("Amount ($coinSymbol)") },
                    singleLine = true,
                    isError = showError,
                    colors = textFieldColors,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Next
                    )
                )

                OutlinedTextField(
                    value = averageBuyPrice,
                    onValueChange = {
                        averageBuyPrice = it
                        showError = false
                    },
                    label = { Text("Average buy price ($currencyLabel, optional)") },
                    singleLine = true,
                    isError = showError,
                    colors = textFieldColors,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    supportingText = if (supportingMessage != null) {
                        { Text(supportingMessage) }
                    } else null
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (!onSave(amount, averageBuyPrice)) {
                        showError = true
                    }
                }
            ) {
                Text(text = "Save", color = CoinTrendTheme.colors.primaryText)
            }
        },
        dismissButton = {
            Row {
                if (holding != null) {
                    TextButton(onClick = onRemove) {
                        Text(text = "Remove", color = CoinTrendTheme.colors.secondaryText)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(text = "Cancel", color = CoinTrendTheme.colors.secondaryText)
                }
            }
        }
    )
}

package com.cointrend.presentation.ui.settings

import android.os.Build
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import com.cointrend.presentation.models.SettingsNumberFormatUi
import com.cointrend.presentation.models.SettingsPriceChangePeriodUi
import com.cointrend.presentation.models.SettingsRelockTimeoutUi
import com.cointrend.presentation.models.SettingsThemeModeUi
import com.cointrend.presentation.security.AppLockGuard
import com.cointrend.presentation.security.AppLockPrompt
import com.cointrend.presentation.security.findFragmentActivity
import timber.log.Timber
import java.time.LocalDate
import com.cointrend.presentation.theme.CoinTrendTheme
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.cointrend.presentation.commoncomposables.SectionTitle
import com.cointrend.presentation.models.BottomNavigationItem
import com.cointrend.presentation.models.Screen
import dev.olshevski.navigation.reimagined.NavController
import dev.olshevski.navigation.reimagined.hilt.hiltViewModel
import dev.olshevski.navigation.reimagined.navigate

private val defaultHorizontalPadding = 16.dp


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavController<Screen>,
    viewModel: SettingsViewModel = hiltViewModel()
) {

    DisposableEffect(key1 = null) {
        viewModel.init()

        onDispose {
            viewModel.onDispose()
        }
    }

    val context = LocalContext.current

    var showExportPasswordDialog by remember { mutableStateOf(false) }
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }

    val exportFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        viewModel.onExportFileCreated(uri, context.contentResolver)
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) pendingImportUri = uri
    }

    var showApiKeyDialog by remember { mutableStateOf(false) }

    val csvExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        viewModel.onCsvExportFileCreated(uri, context.contentResolver)
    }

    val csvImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        viewModel.onCsvImportFileChosen(uri, context.contentResolver)
    }

    // Changing the app lock requires the user to authenticate
    val onAppLockChange: (Boolean) -> Unit = { enable ->
        val activity = context.findFragmentActivity()

        when {
            activity == null -> Unit
            !AppLockPrompt.isDeviceSecure(context) -> viewModel.showMessage(
                "Set up a screen lock (PIN, pattern or password) in the Android settings to use the app lock."
            )
            else -> AppLockPrompt.show(
                activity = activity,
                title = if (enable) "Turn on app lock" else "Turn off app lock",
                onSuccess = { viewModel.onAppLockAuthenticated(enable) },
                onError = { message -> Timber.d("App lock prompt: $message") }
            )
        }
    }

    Scaffold(
        modifier = Modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = BottomNavigationItem.Settings.title)) },
                actions = {
                    IconButton(
                        onClick = {
                            navController.navigate(Screen.About)
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = "Go to About Screen",
                            tint = CoinTrendTheme.colors.primaryText
                        )
                    }
                }
            )
        }
    ) { padding ->


        LazyColumn(
            Modifier
                .fillMaxSize(),
                //.padding(padding),
            contentPadding = padding
        ) {
            item {
                SectionTitle(
                    title = "Market Data",
                    modifier = Modifier.padding(horizontal = defaultHorizontalPadding, vertical = 8.dp)
                )
            }

            item {
                SettingsCard {
                    SettingsDropdownItem(
                        title = "Currency",
                        description = "For prices and portfolio values",
                        options = viewModel.state.currencyOptions,
                        selected = viewModel.state.selectedCurrency,
                        label = { it.uiString },
                        onSelected = { viewModel.onCurrencySelected(currencyUi = it) }
                    )

                    SettingsDivider()

                    SettingsSegmentedItem(
                        title = "Price change period",
                        description = "Shown for each coin and for the whole portfolio",
                        options = viewModel.state.priceChangePeriodOptions,
                        selected = viewModel.state.selectedPriceChangePeriod,
                        label = { it.shortUiString() },
                        onSelected = { viewModel.onPriceChangePeriodSelected(priceChangePeriodUi = it) }
                    )

                    SettingsDivider()

                    SettingsSwitchItem(
                        title = "Auto refresh",
                        description = "Update prices regularly while the Market or Portfolio tab is open.",
                        checked = viewModel.state.isAutoRefreshEnabled,
                        onCheckedChange = { viewModel.onAutoRefreshChanged(it) }
                    )

                    if (viewModel.state.isAutoRefreshEnabled) {
                        SettingsDivider()
                        SettingsSliderItem(
                            title = "Refresh every",
                            options = viewModel.state.autoRefreshIntervalOptions,
                            selected = viewModel.state.selectedAutoRefreshInterval,
                            label = { it.uiString },
                            onSelected = { viewModel.onAutoRefreshIntervalSelected(intervalUi = it) }
                        )
                    }

                    SettingsDivider()

                    SettingsValueItem(
                        title = "CoinGecko API key",
                        description = "Optional free key for fewer \"service at capacity\" errors",
                        value = maskApiKey(viewModel.state.coinGeckoApiKey),
                        onClick = { showApiKeyDialog = true }
                    )
                }
            }

            item {
                SectionTitle(
                    title = "General",
                    modifier = Modifier.padding(horizontal = defaultHorizontalPadding, vertical = 8.dp)
                )
            }

            item {
                SettingsCard {
                    SettingsSegmentedItem(
                        title = "Default screen",
                        description = "The tab shown when the app opens",
                        options = viewModel.state.startScreenOptions,
                        selected = viewModel.state.selectedStartScreen,
                        label = { it.uiString },
                        onSelected = { viewModel.onStartScreenSelected(startScreenUi = it) }
                    )

                    SettingsDivider()

                    SettingsDropdownItem(
                        title = "Number format",
                        description = "Decimal and thousands separators. System follows your language and region. Applies to prices as they refresh.",
                        options = viewModel.state.numberFormatOptions,
                        selected = viewModel.state.selectedNumberFormat,
                        label = {
                            if (it == SettingsNumberFormatUi.System) {
                                "System (${viewModel.systemNumberFormatExample()})"
                            } else {
                                it.uiString
                            }
                        },
                        onSelected = { viewModel.onNumberFormatSelected(numberFormatUi = it) }
                    )
                }
            }

            item {
                SectionTitle(
                    title = "Appearance",
                    modifier = Modifier.padding(horizontal = defaultHorizontalPadding, vertical = 8.dp)
                )
            }

            item {
                SettingsCard {
                    SettingsSegmentedItem(
                        title = "Theme",
                        description = null,
                        options = viewModel.state.themeModeOptions,
                        selected = viewModel.state.selectedThemeMode,
                        label = { it.shortUiString() },
                        onSelected = { viewModel.onThemeModeSelected(themeModeUi = it) }
                    )

                    // Material You colors are available on Android 12+
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        SettingsDivider()
                        SettingsSwitchItem(
                            title = "Wallpaper colors",
                            description = "Tint the app with the colors of your wallpaper, like the themed icon.",
                            checked = viewModel.state.isWallpaperColorsEnabled,
                            onCheckedChange = { viewModel.onWallpaperColorsChanged(it) }
                        )
                    }

                    val isWallpaperColorsActive = viewModel.state.isWallpaperColorsEnabled &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

                    // Only meaningful when the dark theme can be active
                    if (!isWallpaperColorsActive && viewModel.state.selectedThemeMode != SettingsThemeModeUi.Light) {
                        SettingsDivider()
                        SettingsSwitchItem(
                            title = "Pure black (OLED)",
                            description = "Black backgrounds in the dark theme. Saves battery on OLED screens.",
                            checked = viewModel.state.isPureBlackEnabled,
                            onCheckedChange = { viewModel.onPureBlackChanged(it) }
                        )
                    }

                    // Only meaningful when the light theme can be active
                    if (!isWallpaperColorsActive && viewModel.state.selectedThemeMode != SettingsThemeModeUi.Dark) {
                        SettingsDivider()
                        SettingsSwitchItem(
                            title = "Pure white (e-ink)",
                            description = "White backgrounds and black text in the light theme, for the best contrast on e-ink screens.",
                            checked = viewModel.state.isPureWhiteEnabled,
                            onCheckedChange = { viewModel.onPureWhiteChanged(it) }
                        )
                    }
                }
            }

            item {
                SectionTitle(
                    title = "Security",
                    modifier = Modifier.padding(horizontal = defaultHorizontalPadding, vertical = 8.dp)
                )
            }

            item {
                SettingsCard {
                    SettingsSwitchItem(
                        title = "Hide portfolio values",
                        description = "Show •••• instead of amounts and values; percentages stay visible. Also with the eye button on the Portfolio tab.",
                        checked = viewModel.state.isHideValuesEnabled,
                        onCheckedChange = { viewModel.onHideValuesChanged(it) }
                    )

                    SettingsDivider()

                    SettingsSwitchItem(
                        title = "App lock",
                        description = "Ask for fingerprint, face or screen lock when opening CoinTrend. Your portfolio amounts are always stored encrypted.",
                        checked = viewModel.state.isAppLockEnabled,
                        onCheckedChange = { enable -> onAppLockChange(enable) }
                    )

                    if (viewModel.state.isAppLockEnabled) {
                        SettingsDivider()
                        SettingsSliderItem(
                            title = "Lock again after leaving",
                            options = viewModel.state.relockTimeoutOptions,
                            selected = viewModel.state.selectedRelockTimeout,
                            label = { it.shortUiString() },
                            onSelected = { viewModel.onRelockTimeoutSelected(timeoutUi = it) }
                        )
                    }
                }
            }

            item {
                SectionTitle(
                    title = "Backup",
                    modifier = Modifier.padding(horizontal = defaultHorizontalPadding, vertical = 8.dp)
                )
            }

            item {
                SettingsCard {
                    SettingsActionItem(
                        title = "Export backup",
                        description = "Save settings and portfolio, including watched coins, to a password-protected file.",
                        showDivider = true,
                        onClick = { showExportPasswordDialog = true }
                    )
                    SettingsActionItem(
                        title = "Import backup",
                        description = "Replace settings and portfolio with a backup file.",
                        showDivider = true,
                        onClick = {
                            AppLockGuard.onSystemScreenOpening()
                            importFileLauncher.launch(arrayOf("*/*"))
                        }
                    )
                    SettingsActionItem(
                        title = "Export portfolio as CSV",
                        description = "Coins, amounts and buy prices, including watched coins, for spreadsheets or other apps. Not encrypted.",
                        showDivider = true,
                        onClick = {
                            AppLockGuard.onSystemScreenOpening()
                            csvExportLauncher.launch("CoinTrend-portfolio-${LocalDate.now()}.csv")
                        }
                    )
                    SettingsActionItem(
                        title = "Import portfolio from CSV",
                        description = "Add the coins of a CSV file (column coin_id with the CoinGecko id, optional amount and buy price). Coins already in the portfolio are updated.",
                        showDivider = false,
                        onClick = {
                            AppLockGuard.onSystemScreenOpening()
                            csvImportLauncher.launch(arrayOf("text/*", "application/csv", "application/vnd.ms-excel", "application/octet-stream"))
                        }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.size(32.dp))
            }
        }
    }

    if (showExportPasswordDialog) {
        BackupPasswordDialog(
            isExport = true,
            onConfirm = { password ->
                showExportPasswordDialog = false
                viewModel.onExportPasswordChosen(password)
                AppLockGuard.onSystemScreenOpening()
                exportFileLauncher.launch("CoinTrend-backup-${LocalDate.now()}.ctbackup")
            },
            onDismiss = { showExportPasswordDialog = false }
        )
    }

    pendingImportUri?.let { uri ->
        BackupPasswordDialog(
            isExport = false,
            onConfirm = { password ->
                pendingImportUri = null
                viewModel.onImportConfirmed(uri, password, context.contentResolver)
            },
            onDismiss = { pendingImportUri = null }
        )
    }

    if (showApiKeyDialog) {
        ApiKeyDialog(
            currentKey = viewModel.state.coinGeckoApiKey,
            onSave = {
                showApiKeyDialog = false
                viewModel.onCoinGeckoApiKeySaved(it)
            },
            onDismiss = { showApiKeyDialog = false }
        )
    }

    if (viewModel.state.isWorking) {
        SettingsWorkingDialog()
    }

    viewModel.state.message?.let { message ->
        SettingsMessageDialog(
            message = message,
            onDismiss = { viewModel.onMessageDismissed() }
        )
    }
}

/** Short labels for the segmented controls and the slider. */
private fun SettingsPriceChangePeriodUi.shortUiString(): String = when (this) {
    SettingsPriceChangePeriodUi.Day -> "24H"
    SettingsPriceChangePeriodUi.Week -> "1W"
    SettingsPriceChangePeriodUi.Month -> "1M"
    SettingsPriceChangePeriodUi.SixMonths -> "6M"
    SettingsPriceChangePeriodUi.Year -> "1Y"
}

private fun SettingsThemeModeUi.shortUiString(): String = when (this) {
    SettingsThemeModeUi.System -> "System"
    SettingsThemeModeUi.Light -> "Light"
    SettingsThemeModeUi.Dark -> "Dark"
}

private fun SettingsRelockTimeoutUi.shortUiString(): String = when (this) {
    SettingsRelockTimeoutUi.Immediately -> "Immediately"
    SettingsRelockTimeoutUi.Seconds30 -> "30 seconds"
    SettingsRelockTimeoutUi.Minute1 -> "1 minute"
    SettingsRelockTimeoutUi.Minutes5 -> "5 minutes"
    SettingsRelockTimeoutUi.Minutes15 -> "15 minutes"
}

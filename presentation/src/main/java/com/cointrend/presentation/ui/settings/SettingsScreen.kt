package com.cointrend.presentation.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import com.cointrend.presentation.models.SettingsThemeModeUi
import com.cointrend.presentation.security.AppLockGuard
import com.cointrend.presentation.security.AppLockPrompt
import com.cointrend.presentation.security.findFragmentActivity
import timber.log.Timber
import java.time.LocalDate
import com.cointrend.presentation.theme.CoinTrendTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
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
                    title = "Price Change Percentage Period",
                    modifier = Modifier.padding(horizontal = defaultHorizontalPadding, vertical = 8.dp)
                )
            }

            item {

                Column(
                    modifier = Modifier
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                        .background(
                            color = CoinTrendTheme.colors.cardBackground,
                            shape = MaterialTheme.shapes.large
                        )
                        .selectableGroup(),
                ) {

                    val priceChangePeriodOptions = viewModel.state.priceChangePeriodOptions

                    priceChangePeriodOptions.forEachIndexed { index, item ->
                        SectionSettingItem(
                            modifier = Modifier.selectable(
                                selected = item == viewModel.state.selectedPriceChangePeriod,
                                onClick = { viewModel.onPriceChangePeriodSelected(priceChangePeriodUi = item) },
                                role = Role.RadioButton
                            ),
                            name = item.uiString,
                            selected = item == viewModel.state.selectedPriceChangePeriod,
                            showDivider = index != priceChangePeriodOptions.lastIndex
                        )
                    }
                }
            }

            item {
                SectionTitle(
                    title = "Default Screen",
                    modifier = Modifier.padding(horizontal = defaultHorizontalPadding, vertical = 8.dp)
                )
            }

            item {

                Column(
                    modifier = Modifier
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                        .background(
                            color = CoinTrendTheme.colors.cardBackground,
                            shape = MaterialTheme.shapes.large
                        )
                        .selectableGroup(),
                ) {

                    val startScreenOptions = viewModel.state.startScreenOptions

                    startScreenOptions.forEachIndexed { index, item ->
                        SectionSettingItem(
                            modifier = Modifier.selectable(
                                selected = item == viewModel.state.selectedStartScreen,
                                onClick = { viewModel.onStartScreenSelected(startScreenUi = item) },
                                role = Role.RadioButton
                            ),
                            name = item.uiString,
                            selected = item == viewModel.state.selectedStartScreen,
                            showDivider = index != startScreenOptions.lastIndex
                        )
                    }
                }
            }

            item {
                SectionTitle(
                    title = "Currency",
                    modifier = Modifier.padding(horizontal = defaultHorizontalPadding, vertical = 8.dp)
                )
            }

            item {

                Column(
                    modifier = Modifier
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                        .background(
                            color = CoinTrendTheme.colors.cardBackground,
                            shape = MaterialTheme.shapes.large
                        )
                        .selectableGroup(),
                ) {

                    val currencyOptions = viewModel.state.currencyOptions

                    currencyOptions.forEachIndexed { index, item ->
                        SectionSettingItem(
                            modifier = Modifier.selectable(
                                selected = item == viewModel.state.selectedCurrency,
                                onClick = { viewModel.onCurrencySelected(currencyUi = item) },
                                role = Role.RadioButton
                            ),
                            name = item.uiString,
                            selected = item == viewModel.state.selectedCurrency,
                            showDivider = index != currencyOptions.lastIndex
                        )
                    }
                }
            }

            item {
                SectionTitle(
                    title = "Appearance",
                    modifier = Modifier.padding(horizontal = defaultHorizontalPadding, vertical = 8.dp)
                )
            }

            item {

                Column(
                    modifier = Modifier
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                        .background(
                            color = CoinTrendTheme.colors.cardBackground,
                            shape = MaterialTheme.shapes.large
                        )
                        .selectableGroup(),
                ) {

                    val themeModeOptions = viewModel.state.themeModeOptions

                    themeModeOptions.forEachIndexed { index, item ->
                        SectionSettingItem(
                            modifier = Modifier.selectable(
                                selected = item == viewModel.state.selectedThemeMode,
                                onClick = { viewModel.onThemeModeSelected(themeModeUi = item) },
                                role = Role.RadioButton
                            ),
                            name = item.uiString,
                            selected = item == viewModel.state.selectedThemeMode,
                            showDivider = index != themeModeOptions.lastIndex
                        )
                    }
                }
            }

            // Only meaningful when the dark theme can be active
            if (viewModel.state.selectedThemeMode != SettingsThemeModeUi.Light) {
                item {
                    SettingsCard {
                        SettingsSwitchItem(
                            title = "Pure black (OLED)",
                            description = "Use black backgrounds in the dark theme. Saves battery on OLED screens.",
                            checked = viewModel.state.isPureBlackEnabled,
                            onCheckedChange = { viewModel.onPureBlackChanged(it) }
                        )
                    }
                }
            }

            // Only meaningful when the light theme can be active
            if (viewModel.state.selectedThemeMode != SettingsThemeModeUi.Dark) {
                item {
                    SettingsCard {
                        SettingsSwitchItem(
                            title = "Pure white (e-ink)",
                            description = "Use white backgrounds and black text in the light theme, for the best contrast on e-ink screens.",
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
                        title = "App lock",
                        description = "Ask for fingerprint, face or screen lock when opening CoinTrend. Your portfolio amounts are always stored encrypted.",
                        checked = viewModel.state.isAppLockEnabled,
                        onCheckedChange = { enable -> onAppLockChange(enable) }
                    )
                }
            }

            if (viewModel.state.isAppLockEnabled) {
                item {
                    SectionTitle(
                        title = "Lock Again When Leaving the App",
                        modifier = Modifier.padding(horizontal = defaultHorizontalPadding, vertical = 8.dp)
                    )
                }

                item {
                    SettingsCard {
                        Column(modifier = Modifier.selectableGroup()) {
                            val timeoutOptions = viewModel.state.relockTimeoutOptions

                            timeoutOptions.forEachIndexed { index, item ->
                                SectionSettingItem(
                                    modifier = Modifier.selectable(
                                        selected = item == viewModel.state.selectedRelockTimeout,
                                        onClick = { viewModel.onRelockTimeoutSelected(timeoutUi = item) },
                                        role = Role.RadioButton
                                    ),
                                    name = item.uiString,
                                    selected = item == viewModel.state.selectedRelockTimeout,
                                    showDivider = index != timeoutOptions.lastIndex
                                )
                            }
                        }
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
                        showDivider = false,
                        onClick = {
                            AppLockGuard.onSystemScreenOpening()
                            importFileLauncher.launch(arrayOf("*/*"))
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

@Composable
fun SectionSettingItem(
    modifier: Modifier = Modifier,
    name: String,
    selected: Boolean,
    showDivider: Boolean
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(defaultHorizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = name,
            fontWeight = FontWeight.SemiBold,
            color = CoinTrendTheme.colors.primaryText,
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(modifier = Modifier.size(8.dp))

        RadioButton(
            selected = selected,
            colors = RadioButtonDefaults.colors(
                unselectedColor = CoinTrendTheme.colors.secondaryText,
                selectedColor = CoinTrendTheme.colors.primaryText
            ),
            onClick = null // null recommended for accessibility with screenreaders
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


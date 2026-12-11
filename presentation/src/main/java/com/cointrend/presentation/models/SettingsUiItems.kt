package com.cointrend.presentation.models

import kotlinx.collections.immutable.ImmutableList


data class SettingsState(
    val priceChangePeriodOptions: ImmutableList<SettingsPriceChangePeriodUi>,
    val selectedPriceChangePeriod: SettingsPriceChangePeriodUi?,
    val startScreenOptions: ImmutableList<SettingsStartScreenUi>,
    val selectedStartScreen: SettingsStartScreenUi?,
    val numberFormatOptions: ImmutableList<SettingsNumberFormatUi>,
    val selectedNumberFormat: SettingsNumberFormatUi?,
    val currencyOptions: ImmutableList<SettingsCurrencyUi>,
    val selectedCurrency: SettingsCurrencyUi?,
    val themeModeOptions: ImmutableList<SettingsThemeModeUi>,
    val selectedThemeMode: SettingsThemeModeUi?,
    val isPureBlackEnabled: Boolean,
    val isPureWhiteEnabled: Boolean,
    val isAppLockEnabled: Boolean,
    val relockTimeoutOptions: ImmutableList<SettingsRelockTimeoutUi>,
    val selectedRelockTimeout: SettingsRelockTimeoutUi?,
    /** True while a backup is exported or imported. */
    val isWorking: Boolean,
    /** Result or error message shown in a dialog. */
    val message: String?
)

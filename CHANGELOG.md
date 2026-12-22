# Changelog

All notable changes of this fork are listed here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

This fork is based on [CoinTrend](https://github.com/CoinTrend/CoinTrend) 1.3.5
(upstream `develop` branch, commit `0b6ca63`). For the history of the original app see its
[releases](https://github.com/CoinTrend/CoinTrend/releases).

## [Unreleased]

### Added

- **Wallpaper colors** (Settings → Appearance, Android 12+): the app takes its colors from the
  wallpaper (Material You), like the themed icon. Pure black and pure white don't apply then.
- **Your holding** on the coin page: amount, value, profit/loss and note of an owned coin; tap it
  to edit.
- **Allocation chart** on the portfolio value screen (tap the total on Portfolio): a donut chart
  and a list with each coin's share and value, the smallest coins grouped as "Other". With hidden
  values only the shares are shown.
- **Notes per holding**: an optional note in the holding dialog (e.g. hardware wallet, exchange),
  shown under the coin on the Portfolio tab. Stored encrypted with the amount, and included in the
  backup and the CSV files (column note).
- **Personal CoinGecko API key** (optional, Settings → Market data): a free Demo key from the
  CoinGecko Developer Dashboard, sent as the `x-cg-demo-api-key` header, gives the app its own rate
  limit instead of the one shared by everyone on the same IP (mobile data, VPN). A rejected key
  shows a clear message. Included in the password-protected backup.
- **Auto refresh** (Settings → Market data): refreshes the prices of the Market or Portfolio tab
  once they are older than 1, 2, 5, 10 or 15 minutes, while the tab is open and the app is in the
  foreground. Switching tabs doesn't restart the countdown, and a manual refresh counts too.
  Off by default. Errors of an automatic refresh are not shown; it tries again after the interval.
- **CSV export and import** of the portfolio, including watched coins (Settings → Backup): columns
  coin_id, symbol, name, amount, average_buy_price, buy_price_currency, image and rank. Import
  accepts commas, semicolons or tabs and decimal dots or commas; only coin_id (the CoinGecko id) is
  required. Coins already in the portfolio are updated, new ones are added at the end.
- **Hide values** (privacy mode): the eye button on the Portfolio tab, or Settings → Security,
  replaces amounts, values and profit/loss with •••• on the Portfolio tab and the portfolio chart.
  Percentages and coin prices stay visible.
- **Portfolio** tab, replacing Favourites: add how much you own of a coin, with an optional
  average buy price, from the wallet icon on a coin page or the round + button on the Portfolio
  screen. Coins with amount 0 are watched, like the former favourites; the star on a coin page
  adds it to the portfolio as watched or removes it.
  - Sort menu: by value (owned coins first, then watched coins), price change, name, or a
    custom order changed by long pressing and dragging the coins.
  - Tap the total value to see the portfolio value over time, with the same periods as the coin
    chart. It shows today's amounts at past prices, as buys and sells are not recorded.
  - Total value of the portfolio and of each holding.
  - Price change over the period selected in the settings, for each coin and for the whole
    portfolio, shown with the same colored box as the Market list.
  - Profit and loss for holdings with a buy price in the current currency.
  - Current coin price on each holding.
- **App lock** (Settings → Security, off by default): asks for fingerprint, face or screen lock
  when the app is opened, after exiting, and when coming back after a time chosen in the settings
  (immediately, 30 seconds, 1 minute, 5 minutes or 15 minutes). While enabled the app content is
  hidden in the recent apps screen.
- **Backup** (Settings → Backup): export and import settings and portfolio, including watched
  coins, as a password-protected `.ctbackup` file (PBKDF2 key derivation, AES-256-GCM encryption).
- **Currencies**: British Pound, Swiss Franc, Japanese Yen, Chinese Yuan and Bitcoin, selectable
  in the settings together with US Dollar and Euro. Amounts in BTC show up to 8 decimals.
- **Theme** setting: light, dark or system default. A light theme was added, and a pure black
  option for the dark theme (OLED screens). The launch screen is black in dark mode.
- **Themed icon**: the app icon is an adaptive icon with a monochrome layer, so it follows the
  wallpaper colours when themed icons are turned on (Android 13+).
- **Pure white (e-ink)** option for the light theme: white backgrounds and black text, cards and
  price change boxes outlined in black instead of filled, and no shimmer, slide or segmented
  control animations, which leave ghost images on e-ink screens.
- **Default screen** setting: open the app on Market or Portfolio.
- Confirmation dialog when exiting the app with the back button from Market or Portfolio.
- Password managers can fill the backup password on import, and offer to generate and save it
  on export.
- Release builds use the `com.cointrend.fork` application id and the "CoinTrend Fork" name,
  debug builds `com.cointrend.fork.debug` and "CoinTrend Debug", so both can be installed next
  to each other and to the original app. Release builds are signed with a key from
  `keystore.properties`, if present.

### Changed

- Design tweaks:
  - Tabular figures everywhere, so digits line up in lists and don't jump during refreshes.
  - Portfolio summary card: the total value as headline, the period change and the profit/loss
    as colored chips, and a "Chart ›" hint for the value chart and allocation.
  - The Portfolio "Last update" moved under the title, leaving room for the buttons.
  - Long values (large system fonts, BTC amounts) get smaller instead of being cut off.
  - Consistent section titles and spacing on the coin page and the portfolio chart.
  - Predictive back animations enabled on Android 14 and 15 (default on Android 16+).
  - Haptic feedback when moving coins in the custom order.
  - Screen readers describe price changes as "up 2.41%" / "down 1.20%" and summarize the charts.
- Three tabs: Market, Portfolio and Settings. Search is opened with the round search button on
  Market, and Favourites are merged into the Portfolio. Swipe left or right to switch tabs.
- Back from Settings returns to the default tab instead of closing the app.
- **Number format** setting (Settings → General): System, 1.234,56, 1,234.56 or 1 234,56.
- Settings reorganised into cards (Market data, General, Appearance, Security, Backup): currency
  from a drop-down menu, price change period, default screen and theme with segmented controls,
  and the time before locking again with a slider.
- About ends with the app version, the fork patch level and the git commit of the build.
- About shows that the app is an unofficial fork, and Contact links to this fork's GitHub
  issues instead of the original developers' email and issues.
- Price charts are cached on the device and reused for 10 minutes (24h chart) up to 24 hours
  (all-time chart); the cached chart is also shown when CoinGecko can't be reached.
- Favourites and Portfolio refresh only the coins whose prices are outdated, skipping the
  ones recently updated by other screens. Pulling down still refreshes all of them.

### Fixed

- Coins that dropped out of the top list stayed in the Market list with old prices, which also
  kept its "Last update" time old. The list is now replaced at each refresh.
- Numbers and dates follow the system language **and region**: on Android 16+ the region can be
  set separately (e.g. English with region Slovenia), which apps receive as an extension that
  Java's formatters ignore, so the app showed US separators (1,234.56) instead of 1.234,56.
  Coin amounts, buy prices and dates (previously always US style) are formatted the same way,
  times follow the system 24-hour setting, and typed numbers are read as the locale writes them
  ("1.234,5" and "1,234.5" are both 1234.5).
- The currency symbol is placed as in the locale, with its spacing: "$1,234.56", "1.234,56 $",
  "$ 1.234,56". With the System number format it is placed as in the main language of the region:
  Android's data for English (Slovenia) puts it first, in Slovenia it goes after the number.
- Portfolio values, totals, profit and loss and the portfolio chart showed up to 6 decimals; they
  now use 2 decimals (none for JPY, up to 8 for BTC). Coin prices keep more decimals for cheap
  coins.
- Light theme: the CoinGecko logo on Market was invisible, and the status bar icons (clock,
  battery) were white after launch until the theme was changed.
- Dialogs and menus open when the app locked again stayed visible above the lock screen. The
  app content is now removed while locked.
- Tapping a tab from a screen opened inside it (search, a coin page) now goes back to the tab.
- Back from Settings goes to the default screen as currently set, not as it was at launch.
- The prompt to review the app on Google Play is disabled, and "Rate on Google Play" in About
  opens the original app, as this fork is not published.
- Opening a coin page cleared that coin's price change everywhere in the app when the price
  change period was set to 1 month, 6 months or 1 year.

### Dependencies

- Jetpack Compose UI and Foundation updated from 1.7.8 to 1.8.3 for autofill support.
- The drag and drop library ComposeReorderable (no longer maintained, it crashes with Compose
  1.8) is replaced by [Reorderable](https://github.com/Calvin-LL/Reorderable) 2.4.3.

### Security

- Portfolio amounts and buy prices are stored encrypted with AES-256-GCM. The key is protected
  by the Android Keystore and, when the app lock is enabled, can only be used after
  authentication; it is kept in memory only while the app is unlocked. The coins in the
  portfolio are stored unencrypted as they are needed to refresh prices.
- App data is excluded from Android cloud backups and device-to-device transfers, because the
  encrypted portfolio can't be decrypted on another device. Use the backup export instead.

### Notes for builds of earlier versions of this fork

- Database version 5 replaces the holdings table with an encrypted one: holdings saved with
  earlier builds of this fork are deleted. Favourites, settings and cached prices are kept.
- Database version 6 removes the favourites, replaced by watched coins in the portfolio:
  favourites saved with earlier builds are deleted. Backups that contain favourites are
  imported with the favourites as watched coins.

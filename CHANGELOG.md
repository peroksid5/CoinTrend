# Changelog

All notable changes of this fork are listed here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

This fork is based on [CoinTrend](https://github.com/CoinTrend/CoinTrend) 1.3.5
(upstream `develop` branch, commit `0b6ca63`). For the history of the original app see its
[releases](https://github.com/CoinTrend/CoinTrend/releases).

## [Unreleased]

### Added

- **Portfolio** tab: add how much you own of a coin, with an optional average buy price, from
  the wallet icon on a coin page or the round + button on the Portfolio screen.
  - Total value of the portfolio and of each holding.
  - Price change over the period selected in the settings, for each coin and for the whole
    portfolio, shown with the same colored box as the Market list.
  - Profit and loss for holdings with a buy price in the current currency.
  - Current coin price on each holding.
- **App lock** (Settings → Security, off by default): asks for fingerprint, face or screen lock
  when the app is opened, after one minute in background and after exiting. While enabled the
  app content is hidden in the recent apps screen.
- **Backup** (Settings → Backup): export and import settings, favourite coins and portfolio as
  a password-protected `.ctbackup` file (PBKDF2 key derivation, AES-256-GCM encryption).
- **Currencies**: British Pound, Swiss Franc, Japanese Yen and Chinese Yuan, selectable in the
  settings together with US Dollar and Euro.
- **Theme** setting: light, dark or system default. A light theme was added.
- **Default screen** setting: open the app on Market, Favourites or Portfolio.
- Confirmation dialog when exiting the app with the back button.
- Debug builds use the `com.cointrend.fork` application id and the "CoinTrend Fork" name, so
  they can be installed next to the original app.

### Changed

- Price charts are cached on the device and reused for 10 minutes (24h chart) up to 24 hours
  (all-time chart); the cached chart is also shown when CoinGecko can't be reached.
- Favourites and Portfolio refresh only the coins whose prices are outdated, skipping the
  ones recently updated by other screens. Pulling down still refreshes all of them.

### Fixed

- Opening a coin page cleared that coin's price change everywhere in the app when the price
  change period was set to 1 month, 6 months or 1 year.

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

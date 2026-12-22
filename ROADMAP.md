# Roadmap

Ideas and planned changes for this fork, roughly in order of priority. Numbers like (#23) refer
to issues of the [original project](https://github.com/CoinTrend/CoinTrend/issues).
Finished work is listed in [CHANGELOG.md](./CHANGELOG.md).

## Features

- **Price alerts** (#16, #30): notify when a coin goes above or below a price, or changes more
  than a percentage in a day. Background checks every 15–30 minutes because of the API limits.
- **Home screen widget** (#13): total portfolio value and change, with an option to hide amounts.
- **Tablet layout**: navigation rail and list + details side by side in landscape, one pane in
  portrait. Mockup: the "CoinTrend Fork tablet layout" design canvas.
- **Transactions**: buys, sells and transfers with dates instead of one amount per coin; average
  buy price and realised profit calculated, and the portfolio chart showing the real past
  holdings.
- **Allocation chart**: share of each coin in the portfolio.
- **Multiple portfolios** (e.g. long term and trading, or one per wallet).
- **Notes per holding** (where it is kept, which wallet).
- **Fallback price source** (#24, #28): a second data source for when CoinGecko is unavailable.

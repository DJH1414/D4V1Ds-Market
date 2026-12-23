# D4V1D's Market — Fabric 1.21.11

A DonutSMP spawner portfolio and trading terminal for Minecraft Java Edition.

## Build it on GitHub

Every push to `main` starts the **Build Fabric Mod** workflow.

1. Open the repository's **Actions** tab.
2. Open the latest **Build Fabric Mod** run.
3. Download the `david-market-fabric-1.21.11` artifact.
4. Put the mod JAR in your `.minecraft/mods` folder.

You can also run the workflow manually with **Run workflow**.

## Install

- Minecraft Java Edition 1.21.11.
- Fabric Loader 0.18.4 or newer.
- Fabric API 0.141.1+1.21.11.
- Java 21.
- Put the downloaded mod JAR in your `.minecraft/mods` folder.
- Press **Right Shift** in-game to open the market.

## Current features

- Dark charcoal trading-terminal UI with lime-green accents.
- Portfolio dashboard with net worth, liquid balance, inventory valuation, top holding, total spawner count, and realized profit.
- Buy / Sell page with all nine DonutSMP spawner categories.
- Manual amount and unit-price entry, weighted average buy/sell tracking, and inventory validation when selling.
- Transaction history with trade undo.
- Automatic local balance tracking for the two DonutSMP payment chat formats:
  - `<username> paid you $<amount>` — adds to balance.
  - `you paid <username> $<amount>` — subtracts from balance.
- Payment history is stored separately from trades, so undoing a trade does not undo a payment.
- Local persistence in `config/davidmarket-data.json`.
- Discord invite link and settings page.

## Payment detection notes

Payment detection listens to Minecraft's incoming server/game messages and chat messages. It matches the two exact formats above, records the player, direction, amount, and time, and suppresses duplicate copies briefly in case the same line is delivered through both message channels.

This is client-side message parsing, not a verified server balance connection. It can only record payment messages that your client actually receives and that match the expected text format. Check the result against your DonutSMP balance before relying on it.

## Data and undo

The mod stores trade and payment ledgers in `config/davidmarket-data.json`. Undo removes a trade and rebuilds the portfolio from the remaining trade ledger, then reapplies the separate payment ledger. Back up this file if you want to preserve your local history.

## Planned later

Shared market statistics, public leaderboards, themes/customization, shared spawner-price updates, and giveaways remain later-phase features. They are not implemented by this build.

# D4V1D's Market — Fabric 1.21.11

A first playable foundation for the D4V1D's Market in-game trading terminal.

## Build it on GitHub

1. Create a new GitHub repository.
2. Upload the **contents** of this ZIP (not the ZIP itself).
3. Open the repository's **Actions** tab.
4. Select **Build Fabric Mod** and click **Run workflow**, or push a commit.
5. Open the completed workflow run and download the `david-market-fabric-1.21.11` artifact.
6. Inside the downloaded artifact is `david-market-0.1.0.jar`.

## Install

- Use Minecraft Java Edition 1.21.11.
- Install Fabric Loader 0.18.4 or newer and Fabric API 0.141.1+1.21.11.
- Put the mod JAR in your `.minecraft/mods` folder.
- In-game, press **Right Shift** to open the dashboard.

## Included in this first prototype

- Dark charcoal UI with lime-green accents.
- Portfolio page with networth, balance, inventory value, top spawner holding and portfolio percentages.
- Buy / Sell page with all nine DonutSMP spawner categories.
- Manual amount and unit-price entry.
- Transaction history with an X action to undo a recorded trade.
- Local data persistence in `config/davidmarket-data.json`.
- Discord invite button; clicking opens the invite URL in your default browser.
- Sidebar page switching with a short slide transition.
- Settings page and a GitHub Actions build workflow.

## Important prototype limitations

- This version does **not** automatically detect server payments. Minecraft servers do not expose a universal payment feed to client mods; that needs a supported integration or a carefully designed manual import.
- The leaderboard is not connected to a shared service.
- The dashboard currently uses text-based spawner selectors rather than the final custom mob-head artwork.
- The UI is a first in-game implementation and will need a test pass for spacing, scaling, and any 1.21.11 API adjustments.
- Trade prices are estimates based on the local transactions you enter. This does not verify inventory or server-side balances.

## Data and undo

The mod stores your locally entered transactions in `config/davidmarket-data.json`. The X action removes a trade and recalculates the tracked portfolio from the remaining ledger. Keep a backup of this file if you care about the data.

## Development

Minecraft 1.21.11, Fabric Loader 0.18.4, Fabric API 0.141.1+1.21.11, Java 21, Fabric Loom 1.14-SNAPSHOT.

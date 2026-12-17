# NKsell

Sell GUI plugin for Paper 26.3 (Java 25). Every item has a balanced sell price, and each category has its own multiplier system.

## Commands

| Command | What it does | Permission |
|---|---|---|
| `/sell` | Opens the sell GUI. Place items and click **SELL**. **SELL ALL** sells your whole inventory. | `nksell.sell` (default: everyone) |
| `/meta` | Farmable crops sorted from highest to lowest price. | `nksell.meta` |
| `/price` | Every item and its price (paged GUI). `/price <item>` or `/price hand` for a single item. | `nksell.price` |
| `/multiplier` | Shows your multiplier and progress per category. | `nksell.sell` |
| `/nkbalance` | Shows your balance (Vault or built-in). | `nksell.sell` |
| `/setprice <item\|hand> <price>` | Changes an item's price. Accepts `1500`, `1.5k`, `2m`. `0` = not sellable. | `nksell.admin` (op) |
| `/nksell reload` | Reloads the config and prices.yml | `nksell.admin` |
| `/nksell reset <item\|hand>` | Restores the default price | `nksell.admin` |

## Multiplier system

Each category (Crops, Minerals, Mob Drops, Others) tracks its own progress. With the default config, for Crops,
every **100,000** sold (base value) gives **+0.1x**: 1.1x, 1.2x ... up to **10x**.
Change `step`, `increment` and `max` in `config.yml`.

## Prices

- Every item in the game has a default price (stored in `plugins/NKsell/prices.yml` after the first start).
- Farmable crops are priced high (Bamboo = 800 each, Sugar Cane 500, Cactus 450, etc.).
- Compressed blocks (e.g. Iron Block) are exactly 9x the ingot, so crafting cannot be exploited.
- Damaged tools/armor sell for less, based on durability.
- Shulker boxes, chests and bundles that contain items cannot be sold, so their contents are never lost.
- New items (after a server update) automatically get a default price.

To tune the whole economy, use `global-sell-multiplier` in `config.yml`.

## Economy

If **Vault** and an economy plugin are installed, that economy is used. Otherwise NKsell's built-in balance is used.

## Build

```
mvn package
```

The jar is created at `target/NKsell-1.0.0.jar`. On GitHub, Actions builds it automatically and the jar is under **Artifacts**.

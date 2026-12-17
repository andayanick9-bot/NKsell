# NKsell

Sell GUI plugin para sa Paper 26.3 (Java 25). May balanced prices sa lahat ng item at multiplier system per category.

## Commands

| Command | Ano ang ginagawa | Permission |
|---|---|---|
| `/sell` | Bubukas ang sell GUI. Ilagay ang items, i-click ang **SELL**. May **SELL ALL** din para sa buong inventory. | `nksell.sell` (default: lahat) |
| `/meta` | Listahan ng farmable crops, pinakamataas hanggang pinakamababa ang presyo. | `nksell.meta` |
| `/price` | Lahat ng item at presyo (GUI, paged). `/price <item>` o `/price hand` para sa isang item. | `nksell.price` |
| `/multiplier` | Tingnan ang multiplier at progress mo per category. | `nksell.sell` |
| `/nkbalance` | Balance mo (Vault o built-in). | `nksell.sell` |
| `/setprice <item\|hand> <price>` | Palitan ang presyo ng item. Tumatanggap ng `1500`, `1.5k`, `2m`. `0` = hindi na mabebenta. | `nksell.admin` (op) |
| `/nksell reload` | I-reload ang config at prices.yml | `nksell.admin` |
| `/nksell reset <item\|hand>` | Ibalik sa default na presyo | `nksell.admin` |

## Multiplier system

Bawat category (Crops, Minerals, Mob Drops, Others) ay may sariling progress. Sa default config, para sa Crops:
kada **100,000** na naibenta (base value), **+0.1x** na multiplier: 1.1x, 1.2x ... hanggang **10x**.
Palitan ang `step`, `increment`, at `max` sa `config.yml`.

## Presyo

- Lahat ng item sa laro ay may default na presyo (nasa `plugins/NKsell/prices.yml` pagkatapos ng unang start).
- Mataas ang farmable crops (Bamboo = 800 bawat isa, Sugar Cane 500, Cactus 450, atbp.).
- Ang compressed blocks (hal. Iron Block) ay eksaktong 9x ng ingot, kaya walang exploit sa pag-craft.
- Ang sirang tools/armor ay mas mababa ang presyo base sa durability.
- Ang shulker box / chest / bundle na may laman ay hindi mabebenta (para hindi mawala ang laman).
- Ang bagong items (pag nag-update ang server) ay awtomatikong nilalagyan ng default na presyo.

Pang-tune ng buong economy: `global-sell-multiplier` sa `config.yml`.

## Economy

Kung may **Vault** + economy plugin, iyon ang gagamitin. Kung wala, built-in balance ng NKsell.

## Build

```
mvn package
```

Ang jar ay nasa `target/NKsell-1.0.0.jar`. Sa GitHub, awtomatikong nagbi-build ang Actions at nasa **Artifacts** ang jar.

# MCTradingPartners

NeoForge **1.21.1** shop editor: **JEI** search, **Complexity Analyzer** pricing, and **Lightman's Currency** (LC) payments. Edits authoritative **`.tshop`** (JSON5) files on the game instance under:

```text
<gamedir>/mcstorage/mctradingpartners/system/{shopId}.tshop
```

Open loads from the server; **Save** writes back via C2S (no local draft / Upload).

Toolchain pin matches [MCMessageEvents](../MCMessageEvents): ModDevGradle 2.0.148, NeoForge 21.1.251, Java 21.

---

## Requirements

| Item | Version | Source |
|------|---------|--------|
| Minecraft | 1.21.1 | — |
| NeoForge | 21.1.251+ | ModDevGradle |
| Java (dev) | 21 | — |
| JEI | 19.51.0.417+ (`[19.51.0,20.0.0)`) | BlameJared |
| Complexity Analyzer | 0.9.x (`[0.9.0,1.0.0)`) | Modrinth Maven |
| Lightman's Currency | `1.21-2.3.x` (`[1.21-2.3.0,1.21-3.0.0)`) | Modrinth Maven |
| Python (Spec Kit) | 3.11+ | — |

## Building

```bat
gradlew.bat build
gradlew.bat runClient
```

If HTTPS fails with a PKIX certificate error on Windows:

```powershell
$env:JAVA_TOOL_OPTIONS="-Djavax.net.ssl.trustStoreType=Windows-ROOT"
.\gradlew.bat build
```

### Container tests / GUI smoke

Headless unit tests and **in-container GUI automation** (Xvfb + software GL + xdotool), adapted from MCFloatingBackpack `scripts/ai-gui`:

```bash
tools/ai-gui/setup.sh
tools/ai-gui/smoke.sh
# Windows: .\tools\ai-gui\invoke.ps1 setup.sh
```

See [`tools/ai-gui/README.md`](tools/ai-gui/README.md). Unit-only: `tools/ai-gui/run-unit.sh` or `docker compose -f docker-compose.test.yml up --build`.

## In-game commands

| Command | Who | Effect |
|---------|-----|--------|
| `/mctp editor <shopId>` | Manage + survival | Edit that shop. A missing id opens an in-memory draft; **Save** creates the file |
| `/mctp open <shopId>` | Survival | Trade at an existing shop. Missing id fails |
| `/mctp delete <shopId>` | Manage + survival | Confirm screen, then delete the file even if it still has offers |
| `/mctp delete <shopId> confirm` | Manage (console) | Delete immediately, no screen |
| `/mctp reloadshops` | Manage | Reload the system shop catalog from `mcstorage/...` |

There is no shop list and no argument-free `open` / `editor`.  
`shopId`: letters, digits, `-`, `_` only (no subpaths). No rename.  
Commands and shop screens work in **survival** only (console `delete … confirm` and `reloadshops` do not).  
Config: `shops.manage_permission_level` (legacy key alias `upload_permission_level`).

Sell and buyback are unlimited. The cashier pool is the only trade gate (hard ceiling 5120 netherite coins = 512,000,000 copper). Buying stops when the cashier would exceed its cap; buyback stops when the cashier cannot pay, and destroys the items. There is no personal shop path.

The editor has no supply-mode or stock fields. Clearing a category removes that category. The trade screen lists sell and buyback offers under separate headers. The quantity box shows an estimated cost or payout in large-denomination coins; an invalid quantity shows "—". The matching button is disabled when the cashier would reject the trade.

Schema: [`specs/012-unlimited-cashier-shops/contracts/tshop-schema.md`](specs/012-unlimited-cashier-shops/contracts/tshop-schema.md).  
Features: [`004`](specs/004-server-editor-authority/), [`007`](specs/007-system-shop-trade/), [`010`](specs/010-remove-personal-shops/), [`011`](specs/011-system-shop-ux/), [`012`](specs/012-unlimited-cashier-shops/). Currency exchange from [`008`](specs/008-currency-exchange/) was removed in 009; use Lightman's Currency ATM. Personal shops from [`006`](specs/006-personal-shop-trade/) were removed in 010.

## Spec Kit

| Integration | Skills path |
|-------------|-------------|
| Claude Code | `.claude/skills/speckit-*` |
| Cursor | `.cursor/skills/speckit-*` |

## License

All Rights Reserved (see `mod_license` in `gradle.properties`).

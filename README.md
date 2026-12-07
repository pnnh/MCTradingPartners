# MCTradingPartners

NeoForge **1.21.1** shop editor: **JEI** search, **Complexity Analyzer** pricing, and **Lightman's Currency** (LC) payments. Edits authoritative **`.tshop`** (JSON5) files on the game instance under:

```text
<gamedir>/mcstorage/mctradingpartners/system/{shopId}.tshop
<gamedir>/mcstorage/mctradingpartners/personal/<playerUuid>/{shopId}.tshop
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
| `/mctp editor` / `… personal` | Any player | **List** own personal shops (create / open / delete empty) |
| `/mctp editor <shopId>` | Any player | Open/create **own** personal shop |
| `/mctp editor personal <shopId>` | Any player | Same |
| `/mctp editor personal <player>` | Manage level (default ≥2) | **List** that player's personal shops |
| `/mctp editor personal <player> <shopId>` | Manage level | Open/create that player's personal shop |
| `/mctp editor system` | Manage level | **List** system shops |
| `/mctp editor system <shopId>` | Manage level | Open/create system shop |
| `/mctp reloadshops` | Manage level | Reload catalog from `mcstorage/...` |
| `/mctp open` / `… personal` | Survival | **List** personal shops to buy or sell. No create or delete |
| `/mctp open <shopId>` | Survival | Open your personal shop for trade |
| `/mctp open personal <player>` | Survival | List that player's shops |
| `/mctp open personal <player> <shopId>` | Survival | Trade at that shop |
| `/mctp open system` | Survival | **List** system shops for trade |
| `/mctp open system <shopId>` | Survival | Trade at that system shop |

`shopId`: letters, digits, `-`, `_` only (no subpaths). Delete only when offer count is 0 (confirm). No rename.  
Commands and shop screens work in **survival** only.  
Config: `shops.manage_permission_level` (legacy key alias `upload_permission_level`).

Personal shops need physical stock. System shops use unlimited, static, or timed supply and the same three modes for buyback. Both directions are gated by the cashier pool (hard ceiling 5120 netherite coins = 512,000,000 copper). System buyback destroys items. Admins cannot deposit or withdraw a system cashier.

Schema: [`specs/003-remove-viscriptshop/contracts/tshop-schema.md`](specs/003-remove-viscriptshop/contracts/tshop-schema.md).  
Features: [`004`](specs/004-server-editor-authority/), [`005`](specs/005-shop-list-crud/), [`006`](specs/006-personal-shop-trade/), [`007`](specs/007-system-shop-trade/), [`009`](specs/009-simplify-system-shop/). Currency exchange from [`008`](specs/008-currency-exchange/) was removed in 009; use Lightman's Currency ATM.

## Spec Kit

| Integration | Skills path |
|-------------|-------------|
| Claude Code | `.claude/skills/speckit-*` |
| Cursor | `.cursor/skills/speckit-*` |

## License

All Rights Reserved (see `mod_license` in `gradle.properties`).

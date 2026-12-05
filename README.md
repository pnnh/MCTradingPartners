# MCTradingPartners

NeoForge **1.21.1** helper that lists items into **ViScriptShop** local `.shop` files with **JEI** search, **Complexity Analyzer** pricing, and **Lightman's Currency** barter payments. Flow matches ViScriptShop: edit local file → Upload → server reload.

Toolchain pin matches [MCMessageEvents](../MCMessageEvents): ModDevGradle 2.0.148, NeoForge 21.1.251, Java 21.

---

## Requirements

| Item | Version | Source |
|------|---------|--------|
| Minecraft | 1.21.1 | — |
| NeoForge | 21.1.251+ | ModDevGradle |
| Java (dev) | 21 | — |
| ViScriptShop | 1.2.5 (`[1.2.5,2.0.0)`) | Modrinth Maven |
| LDLib2 | 2.2.48 (`[2.2.0,3.0.0)`) | FirstDark snapshots |
| JEI | 19.51.0.417+ (`[19.51.0,20.0.0)`) | BlameJared |
| Complexity Analyzer | 0.9.x (`[0.9.0,1.0.0)`) | Modrinth Maven |
| Lightman's Currency | `1.21-2.3.x` (`[1.21-2.3.0,1.21-3.0.0)`) | Modrinth Maven |
| Python (Spec Kit) | 3.11+ | — |

All mod dependencies are declared in `build.gradle` / `gradle.properties` and resolved from official Maven remotes. Do not put dependency jars under `temp/` (gitignored scratch space only).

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

### Docker (unit / click-geometry regression)

```bat
docker build -t mctp-test .
docker run --rm mctp-test
docker compose -f docker-compose.test.yml up --build
```

## In-game

- `/mctp editor [shopId]` — open **browse** UI (permission 2+; Upload still needs ViScriptShop owners)
- `/mctp_client editor` — client-side open

Flow: browse categories/listings → **Add** → search (`query`, `@mod`, `#tag`) → Suggest → List / Unlist → Back → Save → Upload.

Settlement is **per category** (`currency` = VSS gold, `item_for_item` = LC coins). Missing categories default to LC barter. Toggle settlement only on empty categories. A `货币兑换` category is ensured (LC ladder seeded when empty).

UI language follows the game (`en_us` / `zh_cn`, English fallback).

Category rules: `data/mctradingpartners/shop_categories.json`.  
Pricing config: `mctradingpartners-common.toml` (`score_to_vss_scale`, `min_vss`).

MVP spec: `specs/001-shop-listing-mvp/`.

## Spec Kit

| Integration | Skills path |
|-------------|-------------|
| Claude Code | `.claude/skills/speckit-*` |
| Cursor | `.cursor/skills/speckit-*` |

Constitution: `.specify/memory/constitution.md`. Scripts: Python under `.specify/scripts/python/` (see `.specify/scripts/README.md`).

## License

All Rights Reserved (see `mod_license` in `gradle.properties`).

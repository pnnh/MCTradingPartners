# MCTradingPartners

NeoForge **1.21.1** helper that lists items into **ViScriptShop** local `.shop` files with **JEI** search and **Complexity Analyzer** price suggestions. Flow matches ViScriptShop: edit local file → Upload → server reload.

Toolchain pin matches [MCMessageEvents](../MCMessageEvents): ModDevGradle 2.0.148, NeoForge 21.1.251, Java 21.

---

## Requirements

| Item | Version | Source |
|------|---------|--------|
| Minecraft | 1.21.1 | — |
| NeoForge | 21.1.251+ | ModDevGradle |
| Java (dev) | 21 | — |
| ViScriptShop | 1.2.5 | Modrinth Maven |
| LDLib2 | 2.2.48 | FirstDark snapshots |
| JEI | 19.51.0.417+ | BlameJared |
| Complexity Analyzer | 0.9.4-alpha-1.21.1 | Modrinth Maven |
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

Full Minecraft GUI mouse/keyboard automation is not practical inside Docker Desktop. The image runs headless JUnit (including the List/Save click-band fix). Use host `runClient` for interactive UI checks.

```bat
docker build -t mctp-test .
docker run --rm mctp-test
docker compose -f docker-compose.test.yml up --build
```

## In-game

- `/mctp editor [shopId]` — open listing UI (permission 2+; Upload still needs ViScriptShop owners)
- `/mctp_client editor` — client-side open

UI: pick `.shop` under `ldlib2/assets/viscript_shop/shop/` → search (`query`, `@mod`, `#tag`) → Suggest (CA×scale) → List / Unlist → Save → Upload.

After List/Save you should see chat lines `[MCTP] Listed…` / `[MCTP] Saved…` and matching `Listed item` / `Saving shop` lines in `run/logs/latest.log`. If the price jumps to another oak_* item when you click List, rebuild — that was click-theft into the result list (fixed). Reopen the `.shop` in ViScriptShop after Save; the editor does not live-reload disk.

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

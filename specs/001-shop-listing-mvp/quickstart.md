# Quickstart — Shop Listing MVP

## Dev deps

All hard dependencies resolve from Maven (see `gradle.properties` / `build.gradle`):

- JEI — BlameJared
- LDLib2 — `https://maven.firstdark.dev/snapshots`
- ViScriptShop / Complexity Analyzer — Modrinth Maven

```bat
gradlew.bat build
gradlew.bat runClient
```

## In-game

1. Ensure CA has finished analysis (`ComplexityAnalyzerAPI.isReady()`).
2. Put or create a `.shop` under the game instance `ldlib2/assets/viscript_shop/shop/`.
3. `/mctp editor` (or `/mctp_client editor`) opens the listing UI.
4. Search (`query`, `@mod`, `#tag`) → select item → Suggest → List → Save → Upload.
5. Open the shop with ViScriptShop commands to verify.

Upload requires ViScriptShop **owners** permission (level 4).

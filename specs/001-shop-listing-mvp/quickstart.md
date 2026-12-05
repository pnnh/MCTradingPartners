# Quickstart — Shop Listing MVP

## Dev deps

全部硬依赖由 Maven 解析（见根目录 `gradle.properties` / `build.gradle`）：

- JEI — BlameJared  
- LDLib2 — FirstDark snapshots  
- ViScriptShop / Complexity Analyzer / Lightman's Currency — Modrinth Maven  

```bat
gradlew.bat test
gradlew.bat runClient
```

HTTPS PKIX（Windows）时：

```powershell
$env:JAVA_TOOL_OPTIONS="-Djavax.net.ssl.trustStoreType=Windows-ROOT"
.\gradlew.bat test
```

## In-game

1. 等待 CA 分析就绪。  
2. 准备 `.shop`：`run/ldlib2/assets/viscript_shop/shop/`（或正式实例同路径）。  
3. `/mctp editor` → **浏览页**（分类 / 商品 / 结算徽标）。  
4. **添加** → 搜索 → 选中（图标/名/ID）→ 推荐 → 上架 → **返回**。  
5. 浏览页 **保存** → **上传**（需 VSS owners）。  
6. 用 VSS 命令验证；若 VSS 编辑器已打开该文件，关闭后重开以刷新磁盘。

结算：空分类可「切换结算」；非空须先「清空分类」。打开商店会确保「货币兑换」并在空时播种 LC 阶梯。

## Speckit

```bat
python .specify/scripts/python/check_prerequisites.py --json --require-tasks --include-tasks
```

功能目录由 `.specify/feature.json` 指向 `specs/001-shop-listing-mvp/`。  
后续功能变更请走：specify → plan → tasks → implement，避免再次实现超前规格。

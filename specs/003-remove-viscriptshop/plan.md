# Implementation Plan: 移除 ViScriptShop / LDLib2 并自研系统店管线

**Branch**: `003-remove-viscriptshop` | **Date**: 2026-12-05 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/003-remove-viscriptshop/spec.md`

## Summary

去掉对 ViScriptShop 与 LDLib2 的硬依赖，用本模组自有领域模型 + **`.tshop`（JSON5，可注释）** 商店文件（与 `MCShopEditor` 等游戏外工具共用 schema），继续「本地编辑 → 保存 → 上传」。结算改为 **纯 LC（铜为最小面值）**。上传写入 **服务端约定目录** 并热加载，便于运维拷贝文件。仅系统商店；不实现玩家店与购买 UI。不内置 VSS NBT 读取。

## Technical Context

**Language/Version**: Java 21  
**Primary Dependencies**: NeoForge 21.1.251；JEI；Complexity Analyzer；Lightman's Currency。**移除** `viscript_shop`、`ldlib2`。  
**Storage**: 本地可配置目录下的 **`.tshop`（JSON5）**；服务端约定目录同 schema。  
**Testing**: JUnit（JSON5 解析含注释、往返、价格单位）；`runClient`/`runServer` 手工回归；样例 `.tshop` 供 MCShopEditor 对齐。  
**Target Platform**: NeoForge Minecraft 1.21.1（客户端编辑 + 服务端目录权威）。  
**Project Type**: Minecraft mod（BOTH）。  
**Performance Goals**: 单服数十系统店、每店数百 offer 时列表/加载可交互。  
**Constraints**: 不依赖 VSS Upload/SavedData；上传需权限；旧 currency 分类须可加载。  
**Scale/Scope**: 替换 ShopInfo 全链路；Gradle/mods.toml；文案与路径。

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Gate | Status |
|------|--------|
| I Spec before code | Pass — 003 spec clarified |
| II Toolchain pin | Pass — 不改 MC/NeoForge 版本 |
| III Build green | Pass — 去依赖后须 `build`/`test` 绿 |
| IV Soft deps | Pass — 去掉不应硬依赖的 VSS/LDLib2；LC/JEI/CA 仍为规格硬依赖 |
| V Prefer contracts | Pass — 自有目录与编解码契约；不静默改其它模组 |

**Post-design**: 仍通过；上传覆盖属明确运营行为。

## Project Structure

### Documentation (this feature)

```text
specs/003-remove-viscriptshop/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── shop-files-and-upload.md
└── tasks.md                 # /speckit-tasks
```

### Source Code (repository root)

```text
src/main/java/pnnh/mctradingpartners/
├── shop/
│   ├── model/                 # SystemShop, ShopCategory, ShopOffer (replace VSS types)
│   ├── codec/                 # .tshop JSON5 read / write
│   ├── ShopPaths.java         # local + server roots (no LDLib2)
│   ├── ShopFileService.java   # list/load/save local
│   ├── ShopUploadHelper.java  # C2S → write server dir + reload
│   ├── ShopListingService.java
│   └── ServerShopCatalog.java # load/reload from server dir
├── network/                   # UploadShopPayload (replace ShopEditorUploads)
├── client/screen/             # screens use own model types
├── pricing/                   # copper-based units (rename semantics)
└── config/                    # local/server shop root paths

src/test/java/.../shop/codec/  # round-trip + currency→LC migration
```

## Complexity Tracking

| Item | Why needed | Simpler alternative rejected |
|------|------------|------------------------------|
| `.tshop` JSON5 | 游戏外可注释编辑；MCShopEditor 对齐 | NBT / 纯 JSON 无注释 |
| Server file dir | 运维可拷贝（用户选 B） | SavedData 对运维不透明 |
| Drop ShopType.CURRENCY | 无虚拟币（用户选 A） | 自研◎ 增加范围 |

## Phase 0 / Phase 1

见 [research.md](./research.md)、[data-model.md](./data-model.md)、[contracts/](./contracts/)、[quickstart.md](./quickstart.md)。

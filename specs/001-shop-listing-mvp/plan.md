# Implementation Plan: 本地 `.shop` 上架 MVP

**Branch**: `001-shop-listing-mvp` | **Date**: 2026-12-05 | **Spec**: [spec.md](./spec.md)

**Input**: [spec.md](./spec.md)  
**Note**: 本文档为**实现后追溯对齐**的 Speckit plan，描述已落地架构，供后续变更以规格/计划先行。

## Summary

在 NeoForge 1.21.1 客户端提供 VSS 本地商店助手：浏览 `.shop` → 添加上架 → CA 定价 → 按分类 `shopType` 写入 VSS 金币或 LC 以物换物 → Save → Upload。硬依赖 VSS / LDLib2 / JEI / CA / LC。

## Technical Context

**Language/Version**: Java 21  

**Primary Dependencies**: NeoForge 21.1.251, ModDevGradle 2.0.148, ViScriptShop 1.2.5, LDLib2 2.2.48, JEI 19.51+, Complexity Analyzer 0.9.x, Lightman's Currency `1.21-2.3.x`（mods.toml 范围须写 `[1.21-2.3.0,1.21-3.0.0)`，因其版本串带 MC 前缀）  

**Storage**: 本地 gzip NBT `.shop`（LDLib2 assets）；上传至 VSS 服务端路径  

**Testing**: JUnit 5（`PricingService`、`PaymentPacker`、`ListingHitTest`、`CategoryTypeGuard`）；Docker 镜像跑同一套 headless test；GUI 用 `runClient`  

**Target Platform**: Minecraft 1.21.1 NeoForge（客户端 UI + 双方网络打开）  

**Project Type**: NeoForge mod（单模块 `src/main` + `src/test`）  

**Performance Goals**: 搜索结果默认上限 64（可配置）；单次打开商店可播种货币兑换  

**Constraints**: 与 VSS 编辑器 schema/字段兼容；Upload 需 owners；不以 SavedData 为源  

**Scale/Scope**: 运营精选 SKU，非 ATM 全量导出  

## Constitution Check

| 原则 | 状态 |
|------|------|
| I Spec Before Code | 曾违规（实现超前规格）；本次回填文档，后续变更必须先改 specs |
| II Shared Toolchain | 通过（1.21.1 / 21.1.251 / MDG 2.0.148 / Java 21 / Python scripts） |
| III Empty Mod Stays Green | 已非空模组；`build`/`test` 绿；GUI 靠 `runClient` |
| IV Soft Dependencies Stay Soft | **本功能显式硬依赖**（FR-001 覆盖）；宪法 Purpose 仍写「空模组」——建议另开 constitution 修订 |
| V Prefer contracts | 通过（`.shop` + Upload API，不静默改 VSS SavedData） |

## Project Structure

### Documentation (this feature)

```text
specs/001-shop-listing-mvp/
├── spec.md
├── plan.md              # 本文件
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/listing-ui.md
└── tasks.md
```

### Source Code

```text
src/main/java/pnnh/mctradingpartners/
├── MCTradingPartners.java          # 配置 + 命令注册 + 网络
├── category/TagCategoryRules.java
├── client/
│   ├── ClientModEvents.java        # /mctp_client
│   ├── ClientScreens.java          # 打开 Browse
│   └── screen/
│       ├── ShopBrowseScreen.java   # 一级浏览
│       ├── ShopListingScreen.java  # 二级上架
│       ├── ShopEditorSession.java
│       └── ListingHitTest.java
├── command/TradingPartnersCommands.java
├── config/TradingConfig.java
├── jei/{JeiItemSearch,TradingJeiPlugin}.java
├── network/{ModNetwork,OpenEditorPayload,ClientOpenEditor}.java
├── pricing/{ComplexityBridge,PricingService,Denomination*,PaymentPacker,SuggestedPayment}.java
└── shop/{ShopFileService,ShopListingService,ShopUploadHelper,CategoryTypeGuard}.java

src/main/resources/
├── assets/mctradingpartners/lang/{en_us,zh_cn}.json
├── data/mctradingpartners/shop_categories.json
└── META-INF/services/mezz.jei.api.IModPlugin

src/test/java/.../{PricingServiceTest,PaymentPackerTest,ListingHitTestTest,CategoryTypeGuardTest}.java
```

## Architecture

```mermaid
flowchart TB
  cmd["/mctp editor"] --> net[OpenEditorPayload]
  net --> browse[ShopBrowseScreen]
  browse --> session[ShopEditorSession]
  session --> file[ShopFileService]
  browse -->|Add| list[ShopListingScreen]
  list --> jei[JeiItemSearch]
  list --> ca[ComplexityBridge]
  list --> pack[PaymentPacker]
  list --> svc[ShopListingService]
  svc --> session
  browse -->|Save| file
  browse -->|Upload| up[ShopUploadHelper]
```

## Complexity Tracking

| 项 | 说明 |
|----|------|
| 硬依赖增多 | 偏离「空模组软依赖」默认；规格 FR-001 批准 |
| 点击命中几何 | UI 易碎；用纯函数 `ListingHitTest` + 单测锁回归 |
| 货币兑换播种 | 打开商店可能标 dirty；需 Save 才落盘 |

## Phase 映射（已完成）

见 [tasks.md](./tasks.md)（全部勾选为已实现追溯状态）。

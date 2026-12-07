# Implementation Plan: 简化系统店供货与收银台水池

**Branch**: `009-simplify-system-shop` | **Date**: 2026-12-07 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/009-simplify-system-shop/spec.md`

## Summary

系统店售卖去掉 `physical`，只保留 `unlimited` / `static` / `timed`。回收增加 `unlimited`，成交销毁物品，不再写入 `received`，也不自动上架。收银台仍是买卖两边的硬闸：购买不得超上限，回收不得透支；管理员不能再存取。旧系统店在改写前复制为同目录 `名字.tshop.back`（已存在则不覆盖），然后清空堆和已回收列表，`physical` 改为 `static` 且沿用原 `stock`。个人店规则不动。删除 `/mctp exchange` 与交易页兑换入口。

## Technical Context

**Language/Version**: Java 21

**Primary Dependencies**: NeoForge 21.1.251、Minecraft 1.21.1、Lightman's Currency（买卖结算，不新增兑换）

**Storage**: `mcstorage/mctradingpartners/system/<shopId>.tshop` 与同目录 `<shopId>.tshop.back`

**Testing**: JUnit 5 纯规则与迁移测试（不启动客户端）

**Target Platform**: NeoForge 客户端与专用服务器

**Project Type**: Minecraft mod

**Performance Goals**: 迁移只在该系统店文件仍含待清理数据时做一次备份和一次写回

**Constraints**: 备份失败不得改原文件；`.tshop.back` 不得被 `endsWith(".tshop")` 的列表扫进商店；个人店路径不得调用系统店迁移

**Scale/Scope**: 改现有交易、编辑器、加载与网络注册；不新增大屏流程

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

- **I. Spec Before Code**: 本目录 spec 先于实现。通过。
- **II. Shared NeoForge Toolchain**: 不改版本针。通过。
- **III. Empty Mod Stays Green**: 规则用单元测试覆盖；客户端按钮变更不在本次启动 `runClient`（环境无稳定游戏实例）。在 quickstart 标明需游戏内点选确认。
- **IV. Soft Dependencies Stay Soft**: 不把 LC 升为新的硬依赖；移除兑换后仍只用现有 `LcMoney` 买卖。通过。
- **V. Prefer Observation and Contracts Over Silent Mutation**: 迁移会改系统店文件，spec FR-007 明确允许，且先备份。记入 Complexity Tracking。

## Project Structure

### Documentation (this feature)

```text
specs/009-simplify-system-shop/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   ├── trade.md
│   └── migration.md
└── tasks.md
```

### Source Code (repository root)

```text
src/main/java/pnnh/mctradingpartners/
├── shop/SystemShopMigration.java
├── shop/ShopTradeRules.java
├── shop/ShopTradeService.java
├── shop/ShopSupplyRules.java
├── shop/ServerShopStore.java
├── shop/ServerShopCatalog.java
├── shop/model/QuotaMode.java
├── client/screen/ShopTradeScreen.java
├── client/screen/ShopBrowseScreen.java
├── network/ModNetwork.java
└── command/TradingPartnersCommands.java

src/test/java/pnnh/mctradingpartners/shop/
├── SystemShopTradeRulesTest.java
└── SystemShopMigrationTest.java
```

**Structure Decision**: 单模块 NeoForge 工程。迁移与交易规则放在 `shop`，界面只删系统店不该出现的按钮。兑换相关类与 payload 删除。

## Complexity Tracking

| Violation | Why Needed | Simpler Alternative Rejected Because |
|-----------|------------|-------------------------------------|
| 加载时改写系统店文件 | 去掉提取后，留下的实物堆和已回收列表没有出口 | 只拒绝交易会让旧店永远打不开；丢弃前先写 `.tshop.back` |

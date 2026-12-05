# Implementation Plan: 上架售卖 / 回收与分类可搜索下拉

**Branch**: `002-sell-buyback-ui` | **Date**: 2026-12-05 | **Spec**: [spec.md](./spec.md)

**Input**: [spec.md](./spec.md)

## Summary

扩展现有上架/浏览 UI：分类可搜索下拉；售卖价与回收价双 VSS 输入 + LC 图标；「上架售卖」(BUY) / 「上架回收」(SELL)；浏览页右键移除。回收价默认 floor(buy×0.8)，LC 高面值优先；VSS SELL 语义先落地后实机验证。

## Technical Context

**Language/Version**: Java 21  

**Primary Dependencies**: 既有 NeoForge 1.21.1 栈；ViScriptShop `MerchantInfo.TradeType.BUY|SELL`；无新硬依赖  

**Storage**: 本地 `.shop`（同 001）；SELL 与 BUY 同为 Category merchants  

**Testing**: JUnit — sell_fee 计算、PaymentPacker 回收打包、CategoryType 查找按 tradeType；GUI 手工 `runClient`  

**Target Platform**: Minecraft 客户端编辑器 UI  

**Project Type**: NeoForge mod（扩展 `client/screen`、`shop`、`pricing`、`config`）  

**Constraints**: 不新开 Maven 依赖；自制 Combo/右键菜单；保持与 001 会话/不重复 load 行为  

**Scale/Scope**: 单店运营上架；分类下拉上限展示 30  

## Constitution Check

| 原则 | 状态 |
|------|------|
| I Spec Before Code | 本功能先 specify/plan/tasks 再 implement |
| II Shared Toolchain | 不变 |
| III Green build | 保持 test/build |
| IV Soft deps | 无新增硬依赖 |
| V Contracts | 经 VSS merchant 字段写盘，不改 SavedData |

## Project Structure

### Documentation

```text
specs/002-sell-buyback-ui/
├── spec.md, plan.md, research.md, data-model.md
├── quickstart.md, contracts/, tasks.md, checklists/
```

### Source（拟改）

```text
src/main/java/pnnh/mctradingpartners/
├── config/TradingConfig.java          # sell_fee
├── pricing/PaymentPacker.java         # 复用高面值；sell_vss 计算 helper
├── shop/ShopListingService.java       # listSell / find by TradeType / removeById
├── client/screen/
│   ├── ShopListingScreen.java         # 布局、双按钮、tooltip、combo
│   ├── ShopBrowseScreen.java          # 右键菜单、售/收标记
│   ├── CategoryComboBox.java          # 新建：可搜索下拉
│   ├── ContextMenuOverlay.java        # 新建：右键移除
│   └── PaymentRender.java             # 双价旁图标
```

## Architecture

```mermaid
flowchart TB
  suggest[Suggest] --> buyBox[sellPrice_VSS]
  suggest --> sellBox[buybackPrice_VSS]
  buyBox --> packBuy[packBarter_highFirst]
  sellBox --> packSell[packBarter_highFirst]
  packBuy --> btnBuy[上架售卖 BUY]
  packSell --> btnSell[上架回收 SELL]
  btnBuy --> cat[CategoryInfo]
  btnSell --> cat
  browse[ShopBrowseScreen] -->|rightClick| rm[remove merchant]
```

## Complexity Tracking

| 项 | 说明 |
|----|------|
| 自制 ComboBox / ContextMenu | 原版无控件；需处理滚动、焦点、点击穿透 |
| VSS SELL + item_for_item | 假设 A/B 为给玩家报酬；实机验证后可能改写 |

## Phases

见 [tasks.md](./tasks.md)。

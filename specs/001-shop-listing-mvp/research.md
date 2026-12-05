# Research: 001-shop-listing-mvp

**Date**: 2026-12-05  
**Purpose**: 记录关键决策；并对照「已实现代码 ↔ 原规格」差异，说明本次文档回填范围。

## Decisions

### D1 — 持久化走本地 `.shop` + Upload，不碰 SavedData

- **Decision**: 读写 `LDLib2.getAssetsDir()/viscript_shop/shop/*.shop`，上传复用 `ShopEditorUploads`。
- **Rationale**: 与 VSS 官方编辑流程一致，避免双写。
- **Alternatives**: 直接改服务器 SavedData（拒绝，破坏兼容与权限模型）。

### D2 — 结算类型按分类，非按整店

- **Decision**: `CategoryInfo.ShopType` = `CURRENCY` | `ITEM_FOR_ITEM`。
- **Rationale**: VSS 1.2.5 模型如此；同分类混用会导致 Upload 报错（A/B 皆空）。
- **Alternatives**: 整店单一模式（拒绝，无法与现有多样分类店共存）。

### D3 — 缺分类默认以物换物（LC）

- **Decision**: `resolveTargetShopType` 在分类不存在时返回 `ITEM_FOR_ITEM`。
- **Rationale**: 运营侧更常用 LC 实物币；VSS 金币店可显式建 `currency` 分类或切换空分类类型。

### D4 — 面值阶梯参考 MCShopEditor，不强制复刻全部规则

- **Decision**: 固定 ladder（VSS1 + LC×6）；`packHighFirst` 最多 2 档；`<10` → 1 铜。
- **Rationale**: 满足 VSS A/B 槽限制；pricing_rules / GeoScan / Web 倍率不在本 MVP。
- **Alternatives**: 全量移植 MCShopEditor Python 规则引擎（推迟）。

### D5 — LC / 其他模组硬依赖 + semver 范围

- **Decision**: mods.toml / Maven 硬依赖；`[x.y.0, x+1.0.0)`。
- **Rationale**: 以物换物需要币种物品注册；API 假定大版本内稳定。
- **Note**: 宪法 IV「软依赖保持软」被本功能规格显式覆盖（FR-001）。

### D6 — 两级 UI：浏览 → 上架

- **Decision**: `ShopBrowseScreen` 一级；`ShopListingScreen` 二级；共享 `ShopEditorSession`。
- **Rationale**: 先看到店内现状再添加，减少误上架；Save 集中在浏览页。

### D7 — 点击优先级

- **Decision**: `super.mouseClicked` 先处理按钮；结果列表 `listBottom = height - 60`。
- **Rationale**: 修复 List/Save 被结果行偷点击导致「价格跳变且未 Listed」的缺陷。

## 代码 ↔ 规格差异分析（回填前）

| 区域 | 实现已有 | 原 specs 缺口 | 处理 |
|------|----------|---------------|------|
| LC 硬依赖与版本范围 | `gradle.properties` / mods.toml | 早期仅 VSS/JEI/CA | 已写入 FR-001 |
| 双结算 + PaymentPacker | `pricing/*`, `ShopListingService` | 早期仅 currency money | 已写入 FR-004/005、contract |
| 浏览/上架两级 UI | `ShopBrowseScreen` + session | 早期单页上架 | US1/FR-007/012/013 |
| 结算切换 / 清空 / 货币兑换 | Browse 按钮 + ensure seed | 缺失 | US4 / FR-009/010 |
| i18n en+zh | lang JSON + translatable | 仅一句 en | FR-011 / US5 |
| 搜索行图标+名+ID | Listing render | 未写 | FR-012 |
| 点击防盗 | `ListingHitTest` | 未写 | FR-014 / SC-004 |
| Speckit plan/tasks/data-model | 无 | 只有 spec+quickstart+contract | 本次补齐 |
| `.specify/feature.json` | 无 | 脚本无法解析 FEATURE_DIR | 本次补齐 |
| SELL / pricing_rules | 未实现 | 未要求 | FR-015 明确排除 |

## 开放项（非阻塞）

- 浏览页内联改价：明确不做（改价走二级 Suggest/List）。
- 「货币兑换」分类名固定中文写入 `.shop`；UI 标签可翻译——已实现。
- Constitution「空模组」表述过时：应由后续 `/speckit-constitution` 更新 Purpose，不在本回填修改原则正文（除非单独任务）。

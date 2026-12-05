# 001 规格与代码差异对齐说明

**日期**: 2026-12-05  
**目的**: 在不改业务代码的前提下，按 Speckit 要求把 `specs/001-shop-listing-mvp` 回填到与实现一致，并恢复可解析的 feature 上下文。

## 主要缺口（回填前）

1. 缺少 `plan.md` / `research.md` / `data-model.md` / `tasks.md`，无法跑完整 Speckit analyze。  
2. 缺少 `.specify/feature.json`，`check_prerequisites.py` 无法解析 FEATURE_DIR。  
3. `spec.md` 未覆盖：两级 UI、结算切换、货币兑换播种、i18n、搜索行图标、点击防盗、LC 硬依赖细节。  
4. `contracts` / `quickstart` 仍偏「单页 currency-only」叙事。

## 已完成文档动作

- 扩展 `spec.md`（US1–US5、FR-001–015、SC-004）  
- 新增 `plan.md`、`research.md`（含差异表）、`data-model.md`、`tasks.md`（全部 [x] 追溯）  
- 更新 `contracts/listing-ui.md`、`quickstart.md`  
- 写入 `.specify/feature.json`

## 后续建议

1. 单独修订 constitution Purpose（已非空模组；硬依赖由功能规格覆盖 IV）。  
2. 新需求必须先改 specs 再改代码（宪法 I）。  
3. 可选：跑 `/speckit-analyze` 做一次只读一致性报告。

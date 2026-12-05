# Tasks: 本地 `.shop` 上架 MVP

**Input**: [plan.md](./plan.md), [spec.md](./spec.md), [data-model.md](./data-model.md), [contracts/](./contracts/)

**Prerequisites**: 满足  
**Status**: 全部任务已在代码中完成；本文件为 Speckit 追溯清单（实现后回填）。后续增量请先改 spec/plan 再开新任务。

## Format: `[ID] [P?] [Story] Description`

---

## Phase 1: Setup

- [x] T001 固定 NeoForge 1.21.1 / MDG / Java 21 脚手架与 `gradle.properties`
- [x] T002 [P] 配置 Maven：BlameJared JEI、FirstDark LDLib2、Modrinth VSS/CA/LC；`extractViScriptLib`
- [x] T003 [P] mods.toml 硬依赖与 `[x.y,x+1)` 版本范围
- [x] T004 [P] Speckit 目录与 Claude/Cursor skills；`.specify/feature.json`

---

## Phase 2: Foundational

- [x] T005 `ShopFileService` 列表/加载/原子保存/快照日志
- [x] T006 `TradingConfig`（scale / min_vss / stock / search_limit）
- [x] T007 `ModNetwork` + `OpenEditorPayload` + `ClientOpenEditor` 隔离客户端类
- [x] T008 `/mctp editor` 与 `/mctp_client editor` 入口

---

## Phase 3: User Story 1 — 浏览与上架（P1）

- [x] T009 [US1] `ShopBrowseScreen`：分类/商品浏览、Save/Upload/Reload
- [x] T010 [US1] `ShopEditorSession` 共享内存与 dirty
- [x] T011 [US1] `ShopListingScreen` 二级上架：搜索 / Suggest / List
- [x] T012 [US1] 搜索结果渲染图标 + 名称 + registry id
- [x] T013 [US1] `ComplexityBridge` + `PricingService.scoreToVss`
- [x] T014 [US1] `PaymentPacker` / `DenominationLadder` 双结算 Suggest
- [x] T015 [US1] `ShopListingService.listBuy` 按 `shopType` 写 money 或 A/B
- [x] T016 [US1] `ShopUploadHelper` 调用 VSS Upload API

---

## Phase 4: User Story 2 — 下架（P1）

- [x] T017 [US2] `unlistBuy` / 按 merchant id 删除；覆盖两种 `shopType`

---

## Phase 5: User Story 3 — 标签分类（P2）

- [x] T018 [P] [US3] `shop_categories.json` + `TagCategoryRules`
- [x] T019 [US3] 缺分类默认 `ITEM_FOR_ITEM` 创建

---

## Phase 6: User Story 4 — 结算切换与货币兑换（P1）

- [x] T020 [US4] `CategoryTypeGuard` + `setCategoryShopType`（非空拒绝）
- [x] T021 [US4] 浏览页清空分类 / 切换结算
- [x] T022 [US4] `ensureCurrencyExchangeCategory` 播种 LC 阶梯

---

## Phase 7: User Story 5 — i18n 与反馈（P2）

- [x] T023 [P] [US5] `en_us.json` + `zh_cn.json`；UI/命令/状态 `Component.translatable`
- [x] T024 [US5] `notifyStatus` → 聊天 `[MCTP]` + 关键 INFO 日志

---

## Phase 8: Polish & Cross-cutting

- [x] T025 [P] `ListingHitTest` + 单测（按钮优先 / 旧几何会偷点击）
- [x] T026 [P] `PaymentPackerTest` / `PricingServiceTest` / `CategoryTypeGuardTest`
- [x] T027 [P] Dockerfile + `docker-compose.test.yml` headless test
- [x] T028 更新 README / quickstart / contracts 与实现一致

---

## Dependencies

- Phase 2 阻塞所有 US
- US1 为 US2/US4 的基础
- US3 可与 US1 定价并行，但 List 创建分类依赖 US1 服务
- US5 贯穿 UI 任务

## Parallel opportunities

- T002/T003/T004；T018/T023；T025/T026/T027

## Implementation notes（非任务）

- 明确不做：SELL、pricing_rules 全量、浏览内联改价、容器内真实 MC GUI 键鼠自动化

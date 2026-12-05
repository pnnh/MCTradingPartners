# Tasks: 上架售卖 / 回收与分类可搜索下拉

**Input**: [plan.md](./plan.md), [spec.md](./spec.md), [data-model.md](./data-model.md), [contracts/](./contracts/)

**Tests**: 要求覆盖 sell_fee、按 tradeType 查找/更新、分类过滤截断逻辑（纯函数优先）

## Phase 1: Setup

- [x] T001 [P] 在 `TradingConfig` 增加 `sell_fee`（默认 0.20，范围 0..1）并更新 en/zh 文案键骨架
- [x] T002 [P] 增加 `PricingService.buyToSellVss(buyVss, fee)`（或等价）与单测

## Phase 2: Foundational

- [x] T003 扩展 `ShopListingService`：`findMerchant(item, tradeType)`、`listBuy`/`listSell` 互不覆盖、`removeByMerchantId`
- [x] T004 [P] `PaymentPacker`/`PaymentRender` 支持对回收价独立打包与双路图标渲染辅助

---

## Phase 3: User Story 1 — 双价布局与推荐（P1）

- [x] T005 [US1] 重构 `ShopListingScreen` 输入行：分类左、售卖价、回收价；tooltip 三字段
- [x] T006 [US1] Suggest 同时填售卖价与回收价；两侧 LC 图标（窄屏可换行）
- [x] T007 [US1] i18n：字段说明、按钮「上架售卖」「上架回收」等

## Phase 4: User Story 2 — 分类 Combo（P1）

- [x] T008 [US2] 新建 `CategoryComboBox`（过滤、下拉、手输、滚动）
- [x] T009 [US2] 候选 = 店内分类 ∪ 规则名；截断 30 + 不可选「更多」行
- [x] T010 [US2] 接入 `ShopListingScreen` 替换原 category EditBox

## Phase 5: User Story 3 — 上架售卖 / 回收（P1）

- [x] T011 [US3] 底栏：上架售卖 / 上架回收 / 返回；移除下架
- [x] T012 [US3] 接线 `listBuy` / `listSell` + 状态条短文案与图标
- [x] T013 [US3] 单测：同物品 BUY+SELL 并存与分别更新

## Phase 6: User Story 4 — 浏览右键移除（P1）

- [x] T014 [US4] 浏览列表区分「售」「收」展示
- [x] T015 [US4] 右键菜单「移除」→ `removeByMerchantId` + dirty
- [x] T016 [US4] 更新 `contracts`/`quickstart` 与 001 交叉引用（如需）

## Phase 7: Polish

- [x] T017 [P] 回归：返回浏览不丢内存；List 点击优先级仍有效
- [x] T018 按 [quickstart.md](./quickstart.md) 手工验证清单（含 VSS 实机 SELL 语义备注）

## Dependencies

- T001–T004 阻塞所有 US  
- US1 布局可先于 US2，但 US2 替换分类控件依赖 T005 区域  
- US3 依赖 T003 + US1 价格框  
- US4 依赖 T003 删除 API  

## Parallel

- T001∥T002；T004∥T003 后半；T008 可与 T005 并行后在 T010 合并

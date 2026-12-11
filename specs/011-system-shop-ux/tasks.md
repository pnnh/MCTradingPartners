# Tasks: 系统店编辑与购买 UX

**Input**: `/specs/011-system-shop-ux/`

## Phase 1: Setup

- [X] T001 确认本目录与 `.specify/feature.json`

## Phase 2: US1 编辑器

- [X] T002 [US1] `ShopBrowseScreen`：单击选中报价、高亮、策略循环仅作用于选中行
- [X] T003 [US1] 选中后展示/编辑 stock·stockCap·restock 或 quota·quotaCap·restock（按 side/mode）
- [X] T004 [US1] 策略与字段相关语言键（中英）

## Phase 3: US2 购买页

- [X] T005 [US2] `ShopTradeScreen`：在售/回收分区列表；标题行不可选
- [X] T006 [US2] 选中摘要 + Buy/Sell 按方向启用
- [X] T007 [US2] 交易页相关语言键

## Phase 4: US3 文案

- [X] T008 [US3] `ShopListScreen` / browse 加载状态去掉 scope 字面量；更新 README 如需
- [X] T009 [P] `./gradlew test`；需要时补小单测

## Dependencies

T002 → T003。T005 → T006。T008 可并行。

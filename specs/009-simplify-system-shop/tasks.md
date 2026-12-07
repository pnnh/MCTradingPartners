# Tasks: 简化系统店供货与收银台水池

**Input**: Design documents from `/specs/009-simplify-system-shop/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/

**Tests**: 规格要求可独立验证的规则，包含单元测试。

## Phase 1: Setup

- [X] T001 确认 `specs/009-simplify-system-shop/` 与 `.specify/feature.json` 指向该目录

## Phase 2: Foundational

- [X] T002 在 `src/main/java/pnnh/mctradingpartners/shop/model/QuotaMode.java` 增加 `unlimited`
- [X] T003 在 `src/main/java/pnnh/mctradingpartners/shop/SystemShopMigration.java` 实现迁移判定、内存改写与 `.tshop.back` 备份

## Phase 3: User Story 1+2 - 三种供货与无限回收 (P1)

- [X] T004 [US1] 系统店购买拒绝 `physical`，其余供货行为保持，于 `ShopTradeRules.java`
- [X] T005 [US2] 系统店回收支持无限、销毁物品、不写 `received`，于 `ShopTradeRules.java`
- [X] T006 [US1] 保存校验拒绝系统店 `physical` 与个人店无限回收，于 `ShopSupplyRules.java` 与 `ShopPriceRules.java`
- [X] T007 [US1] 编辑器供货与回收循环，以及新上架的系统店默认 `static`，于 `ShopBrowseScreen.java` 与 `ShopListingScreen.java`
- [X] T008 [P] [US2] 更新 `SystemShopTradeRulesTest` 覆盖无限回收与销毁

## Phase 4: User Story 3 - 系统店只保留买卖 (P1)

- [X] T009 [US3] 系统店拒绝存取、取回、自动上架，于 `ShopTradeService.java`
- [X] T010 [US3] 交易界面去掉兑换，系统店不画管理按钮，于 `ShopTradeScreen.java`

## Phase 5: User Story 4 - 备份后迁移 (P2)

- [X] T011 [US4] `ServerShopStore.loadOrCreate` 与 `ServerShopCatalog` 加载系统店时迁移并写回
- [X] T012 [P] [US4] `SystemShopMigrationTest` 覆盖备份不覆盖、堆件数不进 `stock`、个人店不迁移

## Phase 6: User Story 5 - 移除兑换 (P2)

- [X] T013 [US5] 删除兑换命令、屏幕、服务与 payload，协议版本改为 7
- [X] T014 [US5] 更新 README、语言键与冒烟脚本中的兑换入口

## Phase 7: Polish

- [X] T015 运行相关单元测试并勾选本文件

## Dependencies

US1/US2 依赖 T002。US4 依赖 T003。US3 与 US5 可在规则落地后并行。US5 不依赖迁移。

## Parallel Example

T008 与 T012 都是测试，可在对应生产代码之后并行编写。

## Implementation Strategy

先改规则和迁移（可单元测试），再改界面和删除兑换，最后跑 `gradlew test`。

# Tasks: 移除个人商店范围

**Input**: `/specs/010-remove-personal-shops/`

## Phase 1: Setup

- [X] T001 确认本目录与 `.specify/feature.json`

## Phase 2: Foundational — 模型与 codec

- [X] T002 删除 `SupplyMode.PHYSICAL`；缺省改为 `STATIC`；删除 `autoList`、`stacks`、`received` 模型字段
- [X] T003 更新 `TshopCodec`：不读写已删字段；旧字段忽略
- [X] T004 删除或收窄 `ShopScope` / `ShopPaths.personalDir` / catalog personal 扫描

## Phase 3: US1 — 命令

- [X] T005 [US1] 重写 `TradingPartnersCommands`：仅 open/editor/reloadshops 系统店路径
- [X] T006 [US1] 删除 `PlayerRefResolver`（若无其它引用）

## Phase 4: US2 — 服务端与网络

- [X] T007 [US2] `ShopTradeService`/`ShopTradeRules`/`ShopPriceRules`/`ShopSupplyRules`/`ShopAccess`/`ShopListActions` 去掉个人店分支与账本 action
- [X] T008 [US2] 删除 `ShopStockMenu`/`ShopStockScreen`/`ModMenus` 及相关注册
- [X] T009 [US2] 收窄 payload（去掉 ownerUuid/ownerView 或固定系统）；协议 version 8
- [X] T010 [US2] 迁移代码不再提及个人店例外；清理 `SystemShopMigration` 对 stacks/received/autoList 的依赖（字段已删则简化）

## Phase 5: US2/US3 — 客户端与文档

- [X] T011 [US2] `ShopTradeScreen`/`ShopListScreen`/`ShopEditorSession`/`ClientScreens` 去掉个人店与店主账本 UI
- [X] T012 [US3] 更新 README、lang、ai-gui 冒烟；删除过时个人店文案
- [X] T013 [P] 更新/删除相关单测后跑 `./gradlew test`

## Dependencies

T002–T004 先于交易与命令。T005 可与 T007 并行。T011 依赖 T009。

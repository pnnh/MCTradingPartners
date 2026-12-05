# Tasks: 商店列表增删

**Input**: [plan.md](./plan.md), [spec.md](./spec.md), [data-model.md](./data-model.md), [contracts/](./contracts/)

**Prerequisites**: 004 已实现（ShopPaths / ShopAccess / ServerShopStore / OpenEditor）

## Phase 1: Setup

- [X] T001 [P] README 补充无 shopId 列表命令说明于 `README.md`
- [X] T002 [P] lang 列表/新建/删除文案于 `en_us.json` / `zh_cn.json`

## Phase 2: Foundational

- [X] T003 [P] `ShopDeleteGuard`（offer 计数 / canDelete）+ 单测于 `src/main/java/.../shop/ShopDeleteGuard.java` 与 `src/test/.../ShopDeleteGuardTest.java`
- [X] T004 `ServerShopStore.listShopIds` / `deleteIfEmpty`（或等价）于 `ServerShopStore.java`
- [X] T005 网络：OpenShopList / CreateShop / DeleteShop（+ 回执或刷新）于 `src/main/java/.../network/` 与 `ModNetwork.java`

**Checkpoint**: 服务端可列/建/删，包已注册

## Phase 3: User Story 1 — 个人列表 (P1) 🎯 MVP

**Independent Test**: `/mctp editor` → 新建 → 打开 → 空店可删

- [X] T006 [US1] `ShopListScreen` 展示条目、新建输入、删除确认于 `src/main/java/.../client/screen/ShopListScreen.java`
- [X] T007 [US1] 命令无 shopId → 开个人列表于 `TradingPartnersCommands.java`
- [X] T008 [US1] 列表选中 → 复用 OpenEditor 通道；新建成功后进编辑器于 ClientScreens / network handlers

## Phase 4: User Story 2 — 系统列表 (P1)

- [X] T009 [US2] `/mctp editor system`（无 id）→ 系统列表；无权限拒绝于 `TradingPartnersCommands.java`
- [X] T010 [US2] 列表 UI 复用同一 `ShopListScreen`（context=system）

## Phase 5: User Story 3 — 代管列表 (P2)

- [X] T011 [US3] `/mctp editor personal <player>` 无第三参 → 代管列表；消歧规则按 contracts 于 `TradingPartnersCommands.java`
- [X] T012 [US3] 非 OP 拒绝代管列表

## Phase 6: User Story 4 — 返回列表 (P2)

- [X] T013 [US4] 编辑器关闭/返回可回到同 context 列表（再请求刷新）于 Browse/List screens

## Phase 7: Polish

- [X] T014 [P] `gradlew test` / `build`
- [X] T015 quickstart 勾选
- [X] T016 清理与命令帮助文案

## Dependencies

- Foundational 阻塞全部 US  
- US1 MVP → US2/US3 扩 context → US4 导航  

## MVP

T001–T008（个人列表增删开编辑）

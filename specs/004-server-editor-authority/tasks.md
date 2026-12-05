# Tasks: 服务端权威商店编辑存储

**Input**: [plan.md](./plan.md), [spec.md](./spec.md), [data-model.md](./data-model.md), [contracts/](./contracts/)

**Prerequisites**: plan.md, spec.md；research / data-model / contracts / quickstart 已就绪

**Tests**: 路径、shopId、ShopAccess 优先纯单测（plan 要求）

**Organization**: 按用户故事分阶段；Foundational 阻塞全部 US

## Format: `[ID] [P?] [Story] Description`

- **[P]**: 可并行（不同文件、无未完成依赖）
- **[Story]**: US1–US4 对应 spec 用户故事
- 描述含确切路径

---

## Phase 1: Setup

**Purpose**: 配置与文档锚点对齐新数据根

- [X] T001 废弃/移除 `TradingConfig` 中 `local_root` / `server_root`；保留管理用 permission level（可改名或注释说明用于 editor manage）于 `src/main/java/pnnh/mctradingpartners/config/TradingConfig.java`
- [X] T002 [P] 更新 README：权威路径 `mcstorage/mctradingpartners/`、命令表、去掉本地 Upload / `/mctp_client` 主路径于 `README.md`

---

## Phase 2: Foundational（阻塞全部用户故事）

**Purpose**: 路径、校验、鉴权、服务端存储、同步包骨架

**⚠️ CRITICAL**: 完成前不得开始 US 实现

- [X] T003 重写 `ShopPaths`：`GAMEDIR/mcstorage/mctradingpartners` + `system/` + `personal/{uuid}/` + `fileFor` 防逃逸于 `src/main/java/pnnh/mctradingpartners/shop/ShopPaths.java`
- [X] T004 [P] 新增 `ShopIdRules`（`^[A-Za-z0-9_-]+$`）于 `src/main/java/pnnh/mctradingpartners/shop/ShopIdRules.java` + 单测 `src/test/java/pnnh/mctradingpartners/shop/ShopIdRulesTest.java`
- [X] T005 [P] 新增 `ShopAccess`（system / 本人 personal / 代管）于 `src/main/java/pnnh/mctradingpartners/shop/ShopAccess.java` + 单测 `src/test/java/pnnh/mctradingpartners/shop/ShopAccessTest.java`
- [X] T006 [P] `ShopPaths` 单测对齐新根与 personal/system 布局于 `src/test/java/pnnh/mctradingpartners/shop/ShopPathsTest.java`
- [X] T007 服务端 `ServerShopStore`（或改造 `ShopFileService`）：按 scope/owner  load / createEmpty / atomicSave，仅服务端调用于 `src/main/java/pnnh/mctradingpartners/shop/ServerShopStore.java`（可删或瘦身旧本地 `ShopFileService`）
- [X] T008 改造 `ServerShopCatalog.reload` 扫描新根 system+personal 于 `src/main/java/pnnh/mctradingpartners/shop/ServerShopCatalog.java`
- [X] T009 扩展/替换网络：S2C 打开（scope、ownerUuid、shopId、tshopText）、C2S 保存、S2C 回执；注册于 `src/main/java/pnnh/mctradingpartners/network/` 与 `ModNetwork.java`（`SaveShopPayload` 取代旧 Upload 语义）
- [X] T010 客户端 Session 携带 scope/ownerUuid/shopId；打开由包填充内存店、不再读本地盘于 `src/main/java/pnnh/mctradingpartners/client/screen/ShopEditorSession.java`

**Checkpoint**: 路径/鉴权/存盘/包可单测或编译通过，可接命令与 UI

---

## Phase 3: User Story 1 — 普通玩家编辑自己的个人店 (P1) 🎯 MVP

**Goal**: `/mctp editor personal <shopId>`（或默认 personal）打开/创建自己的店；上架后 Save 写 `personal/<uuid>/`

**Independent Test**: 无 OP 账号打开 → 上架 → 保存 → 重开仍在；磁盘在 personal 目录

- [X] T011 [US1] 重写 `/mctp editor`：`personal <shopId>` / 默认 personal+自己；**全体玩家**可执行自用 personal；非法 shopId 拒绝于 `src/main/java/pnnh/mctradingpartners/command/TradingPartnersCommands.java`
- [X] T012 [US1] 打开流程：服务端鉴权+load/create → S2C → 客户端开 `ShopBrowseScreen` 于命令与 `ClientOpenEditor` / `ClientScreens`
- [X] T013 [US1] Browse「保存」改为 C2S Save；普通玩家保存强制 owner=自己；去 Upload 按钮于 `ShopBrowseScreen.java` / `ShopUploadHelper.java`
- [X] T014 [US1] lang 状态：保存成功/失败/无 shopId/非法 id 于 `src/main/resources/assets/mctradingpartners/lang/en_us.json` 与 `zh_cn.json`

**Checkpoint**: US1 可独立验收（quickstart 条目 1）

---

## Phase 4: User Story 2 — OP 编辑系统店 (P1)

**Goal**: `/mctp editor system <shopId>` 仅管理权限；保存写 `system/`

**Independent Test**: OP 保存 system 文件；降权后保存/打开 system 失败，personal 仍可

- [X] T015 [US2] 命令注册 `editor system <shopId>` + 管理权限校验于 `TradingPartnersCommands.java`
- [X] T016 [US2] 打开/保存 system 走 `ShopAccess` + `ServerShopStore`；无权限明确失败文案于 network handlers / lang
- [X] T017 [US2] `/mctp reloadshops` 针对新根；管理权限于 `TradingPartnersCommands.java`

**Checkpoint**: US2 与 US1 并存；降权不写穿 system

---

## Phase 5: User Story 3 — OP 代管他人个人店 (P2)

**Goal**: `/mctp editor personal <player> <shopId>`；player=名或 UUID

**Independent Test**: OP 用名与 UUID 写入同一 `personal/<uuid>/`；普通玩家代管被拒

- [X] T018 [US3] 玩家解析（在线名 → UUID 字面量）工具于 `src/main/java/pnnh/mctradingpartners/shop/PlayerRefResolver.java`（或 command 包内）
- [X] T019 [US3] 命令 `personal <player> <shopId>` + 管理权限；打开/保存目标 owner 为解析 UUID 于 `TradingPartnersCommands.java` 与 Save 鉴权
- [X] T020 [US3] 普通玩家伪造他人 ownerUuid 的 Save 被服务端拒绝（强制本人）回归说明/日志于 Save handler

**Checkpoint**: US3 独立可测

---

## Phase 6: User Story 4 — 移除本地草稿与客户端旁路 (P2)

**Goal**: 无 `/mctp_client`、无 Upload、无本地权威路径误导

**Independent Test**: 命令不存在；UI 无 Upload；权威文件仅在 mcstorage 下

- [X] T021 [US4] 删除 `ClientModEvents` 中 `/mctp_client` 注册于 `src/main/java/pnnh/mctradingpartners/client/ClientModEvents.java`（可删类若空）
- [X] T022 [US4] 清理旧 Upload 专用类型/文案/Legacy 提示中与「本地草稿+Upload」冲突部分于 network / lang / `LegacyShopPathHint.java`
- [X] T023 [US4] 确认客户端打开路径不再调用本地 `ShopFileService.list/load` 作为权威于 screens / session

**Checkpoint**: US4 文档与命令表一致

---

## Phase 7: Polish

- [X] T024 [P] `gradlew.bat test` / `build` 全绿
- [X] T025 按 [quickstart.md](./quickstart.md) 勾选手测项（能跑的项）
- [X] T026 清理死代码与过时注释（旧 local/server_root、Upload 残留）

---

## Dependencies & Execution Order

### Phase Dependencies

- Phase 1 → Phase 2 → US1 (Phase 3) → US2 / US3（可并行）→ US4 → Polish
- Phase 2 **阻塞** 所有用户故事

### User Story Dependencies

- **US1 (P1)**: 仅依赖 Foundational — **MVP**
- **US2 (P1)**: 依赖 Foundational；与 US1 共享命令类但可先合 US1 再扩 system
- **US3 (P2)**: 依赖 Foundational + 建议 US1 保存通道已通
- **US4 (P2)**: 可与 US2/US3 并行收尾；建议在 Save 替换 Upload 后做

### Parallel Opportunities

- T002∥T001 文档与配置
- T004∥T005∥T006（单测与规则类）
- US2 与 US3 在 US1 稳定后可由不同人并行（注意 `TradingPartnersCommands` 合并）

---

## Parallel Example: Foundational

```text
T004 ShopIdRules + test
T005 ShopAccess + test
T006 ShopPathsTest
```

---

## Implementation Strategy

### MVP

1. Phase 1–2  
2. Phase 3 US1（personal 自用打开+保存）  
3. **STOP** 按 quickstart 条目 1 验收  

### Incremental

4. US2 system  
5. US3 代管  
6. US4 清理旁路  
7. Polish  

---

## Notes

- 本 feature **不**做商店列表增删、`/mctp open`、保存历史备份  
- 缺 shopId 时命令失败并提示（005 再做列表）  
- 旧 config/`server_shops` 不做自动搬家  

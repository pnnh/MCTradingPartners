# Tasks: 系统商店供货与交易

**Input**: [plan.md](./plan.md), [spec.md](./spec.md), [research.md](./research.md), [data-model.md](./data-model.md), [contracts/](./contracts/), [quickstart.md](./quickstart.md)

**Prerequisites**: 006 已实现（个人店交易、LcMoney、店级锁、生存门槛、购买 UI）。本 feature 不实现货币兑换页（008）。

**Tests**: quickstart 与 plan 要求的纯逻辑单测纳入对应阶段。不要求先写失败测试。

**Organization**: 按用户故事分段，便于单独实现和验收。

## Format: `[ID] [P?] [Story] Description`

- **[P]**: 可与同阶段其他 [P] 任务并行（不同文件、不依赖未完成任务）
- **[Story]**: 仅用户故事阶段使用（US1–US6）

## Phase 1: Setup

**Purpose**: 文案与命令说明，不改结算行为

- [X] T001 [P] 在 `README.md` 写明 `/mctp open system` 已开放系统店交易，并保留个人店说明；注明兑换页仍未实现
- [X] T002 [P] 系统店上限、无限库存、补货、策略拒绝等文案写入 `src/main/resources/assets/mctradingpartners/lang/en_us.json` 与 `src/main/resources/assets/mctradingpartners/lang/zh_cn.json`

---

## Phase 2: Foundational

**Purpose**: 系统店模型字段、编解码、懒结算骨架、个人/系统分支。完成前不得做各用户故事。

**⚠️ CRITICAL**: 所有用户故事依赖本阶段

- [X] T003 为系统店增加 `cashierCapCopper`、`restockDay` 与硬顶常量，改 `src/main/java/pnnh/mctradingpartners/shop/model/SystemShop.java` 与 `src/main/java/pnnh/mctradingpartners/shop/ShopPriceRules.java`（系统已回收 25600；个人仍 640）
- [X] T004 售卖 `supply` / 回收 `quotaMode` 与 timed 字段写入 `src/main/java/pnnh/mctradingpartners/shop/model/ShopOffer.java`
- [X] T005 读写系统店扩展字段，改 `src/main/java/pnnh/mctradingpartners/shop/codec/TshopCodec.java` 与 `src/test/java/pnnh/mctradingpartners/shop/codec/TshopCodecTest.java`
- [X] T006 主世界游戏日懒结算于 `src/main/java/pnnh/mctradingpartners/shop/SystemRestock.java` 与 `src/test/java/pnnh/mctradingpartners/shop/SystemRestockTest.java`
- [X] T007 扩展 `src/main/java/pnnh/mctradingpartners/shop/ShopTradeService.java`：支持 `ShopScope.SYSTEM` 路径、打开/交易前调用懒结算；个人店路径行为不变
- [X] T008 编辑保存：策略/上限校验与实物切换守卫，改 `src/main/java/pnnh/mctradingpartners/network/SaveShopPayload.java` 与必要时的 `src/main/java/pnnh/mctradingpartners/shop/ShopLedgerMerge.java`

**Checkpoint**: 系统店文件可读写新字段；个人店买卖与 640 上限仍按 006

---

## Phase 3: User Story 1 — 打开系统店并购买 (Priority: P1) 🎯 MVP

**Goal**: 生存玩家打开系统店，按等额铜价值购买；收银台将超上限则整笔拒绝。

**Independent Test**: 配置一件可买系统货且收银台未满。生存玩家 `/mctp open system` 买 1 件成功。再买会使余额超过上限时失败，双方不变。

- [X] T009 [US1] 系统店购买：可买数量（含无限）、`cashier + revenue ≤ cap`、虚空或实物出货于 `src/main/java/pnnh/mctradingpartners/shop/ShopTradeService.java` 与 `src/main/java/pnnh/mctradingpartners/shop/ShopTradeRules.java`
- [X] T010 [P] [US1] 收银台上限单测于 `src/test/java/pnnh/mctradingpartners/shop/ShopTradeRulesTest.java`（或新建系统店规则测试）
- [X] T011 [US1] 开放 `/mctp open system` / `… <shopId>`，去掉 006 的拒绝，于 `src/main/java/pnnh/mctradingpartners/command/TradingPartnersCommands.java` 与 `src/main/java/pnnh/mctradingpartners/network/ShopListActions.java`
- [X] T012 [US1] 交易界面显示无限库存与系统收银台上限相关提示于 `src/main/java/pnnh/mctradingpartners/client/screen/ShopTradeScreen.java`

**Checkpoint**: 有系统店库存时可被生存玩家买走；超上限拒售

---

## Phase 4: User Story 2 — OP 配置售卖供货策略 (Priority: P1)

**Goal**: 编辑器可为每条售卖设置 unlimited / static / timed / physical；改离实物前必须清空 stacks。

**Independent Test**: OP 分别配置四种策略。购买后 static/timed 减数；unlimited 不减；physical 减堆。有 stacks 时改成 unlimited 保存失败。

- [X] T013 [P] [US2] 策略枚举校验与实物切换守卫单测于 `src/test/java/pnnh/mctradingpartners/shop/ShopSupplyRulesTest.java`
- [X] T014 [US2] 服务端保存校验 supply/stockCap/restockPerDay 与非 physical 禁止 stacks，于 `src/main/java/pnnh/mctradingpartners/network/SaveShopPayload.java` 或新建 `src/main/java/pnnh/mctradingpartners/shop/ShopSupplyRules.java`
- [X] T015 [US2] 编辑器为系统店售卖提供策略与上限控件于相关 `src/main/java/pnnh/mctradingpartners/client/screen/` 编辑界面（如 `ShopListingScreen.java` / `ShopBrowseScreen.java`）

**Checkpoint**: 四种售卖策略可保存并影响购买；实物守卫生效

---

## Phase 5: User Story 3 — 系统店回收与额度策略 (Priority: P1)

**Goal**: 固定或 timed 回收；禁止无限；已回收上限 25600；自动上架仅并入 physical 售卖行。

**Independent Test**: 固定回收 5 件、收银台足够时卖出 2 件成功。额度剩 3。将满 25600 时拒绝。试图保存无限回收失败。

- [X] T016 [P] [US3] 系统回收额度与 25600 上限单测于 `src/test/java/pnnh/mctradingpartners/shop/ShopTradeRulesTest.java`
- [X] T017 [US3] 系统店 sellToShop：quotaMode、收银台、25600、自动上架仅 physical，于 `src/main/java/pnnh/mctradingpartners/shop/ShopTradeRules.java` 与 `ShopTradeService.java`
- [X] T018 [US3] 编辑器回收策略控件（static/timed，无无限）于系统店编辑界面文件

**Checkpoint**: 系统店可回收；无限回收不可保存；个人店 640 不变

---

## Phase 6: User Story 4 — 收银台上限与存取 (Priority: P1)

**Goal**: 默认硬顶 512,000,000；OP 可设更小；超额存入与将超限售卖拒绝；余额不随游戏日变。

**Independent Test**: 设较小上限。买到等于上限成功；再买失败。存入超额失败。跳过游戏日后余额不变。

- [X] T019 [P] [US4] `cashierCapCopper` 默认/硬顶/拒绝单测于相关测试类
- [X] T020 [US4] 系统店 `depositMoney` / `withdrawMoney` 权限与上限校验于 `src/main/java/pnnh/mctradingpartners/shop/ShopTradeService.java`
- [X] T021 [US4] 交易/编辑界面展示与编辑收银台上限于客户端 screen 文件

**Checkpoint**: 上限约束售卖与存入；提取仍可用

---

## Phase 7: User Story 5 — 游戏日懒结算补货 (Priority: P2)

**Goal**: 仅打开或交易时按主世界游戏日补 timed 字段；无后台扫描；不超过各自上限。

**Independent Test**: timed 售卖为 0。推进主世界日数后打开商店，数量回升。仅等现实时间不回升。

- [X] T022 [US5] 确认打开列表/打开交易/买卖入口均在锁内调用 `SystemRestock`，于 `ShopTradeService.java` 与 `ShopListActions.java`
- [X] T023 [P] [US5] 补货公式边界单测（elapsed=0、封顶、perDay 缺省）于 `src/test/java/pnnh/mctradingpartners/shop/SystemRestockTest.java`

**Checkpoint**: 懒结算只在交互时发生；现实时间不触发

---

## Phase 8: User Story 6 — OP 提取与权限边界 (Priority: P2)

**Goal**: 管理权限可提取系统店已回收；普通玩家只能买卖；个人店规则不被破坏。

**Independent Test**: OP 提取已回收成功。普通玩家无提取/策略控件。个人店抽查仍按 006。

- [X] T024 [US6] 系统店提取已回收与存取的权限门闩于 `ShopTradeService.java` / `TradeActionPayload.java`（管理权限 vs 店主；系统店无「店主 uuid」时用 manage level）
- [X] T025 [US6] 普通玩家交易 UI 隐藏系统店管理控件；管理权限可见，于 `ShopTradeScreen.java`
- [X] T026 [P] [US6] 回归：个人店路径不受系统 cap/25600/supply 影响的单测或断言于现有个人店测试

**Checkpoint**: 权限边界清晰；个人店语义未回退

---

## Phase 9: Polish

**Purpose**: 验收与帮助文本

- [X] T027 [P] 跑通 `gradlew test` 与 `gradlew build`
- [ ] T028 按 `specs/007-system-shop-trade/quickstart.md` 做生存模式手工验收并勾选
- [X] T029 [P] `README.md` 与命令帮助和实现一致（含 open system、上限、策略概要）

---

## Dependencies & Execution Order

### Phase Dependencies

- Setup 无依赖
- Foundational 依赖 Setup，并挡住全部用户故事
- US1 只依赖 Foundational（可用手写系统店文件验收购买与上限）
- US2 依赖 Foundational；与 US1 共用购买，但策略配置可单独验收
- US3 依赖 Foundational 与购买界面；回收不依赖四种售卖全齐
- US4 依赖 Foundational 的 cap 字段；与 US1 一起形成「满额拒售」
- US5 依赖 T006 懒结算与 timed 字段；可在 US2/US3 之后加固入口
- US6 依赖交易与提取路径
- Polish 在要交付的故事完成之后

### User Story Dependencies

- **US1 (P1)**: Foundational 之后即可；MVP
- **US2 (P1)**: Foundational 之后；完善虚空供货
- **US3 (P1)**: Foundational 之后；系统回收
- **US4 (P1)**: 与 US1 强相关（上限拒售）
- **US5 (P2)**: timed 策略配置后完整验收
- **US6 (P2)**: 提取与权限

### Parallel Opportunities

- T001 与 T002 可并行
- T003 与 T004 可并行（随后 T005 编解码）
- T010 可与 T011 并行
- T013 可与 T015 并行（校验 vs UI）
- T016 可与 T018 并行
- T019 可与 T021 并行

### Parallel Example: User Story 1

```text
T010 上限单测
T011 开放 open system 命令
T009 购买结算（需先有 T007）
```

## Implementation Strategy

### MVP First (User Story 1 Only)

1. 完成 Phase 1 与 Phase 2
2. 完成 Phase 3（含收银台上限拒售）
3. 用手写系统店文件验证购买与超限失败
4. 再补策略编辑、回收、懒结算与权限

### Incremental Delivery

1. US1：能买系统店货，满额拒售
2. US2：OP 能配四种供货
3. US3：能卖给系统店
4. US4：上限可配、存取受约束
5. US5：游戏日补货正确
6. US6：OP 提取与权限

可玩最小闭环是 US1 + 默认/手写 supply。US2 让 OP 不必手改 JSON。

## Notes

- 货币兑换页属于 008
- 个人店：无虚空无限、无游戏日补货、收银台无玩法上限、已回收 640 — 回归不得破坏
- 虚空出货是规格要求的原则 V 例外，已在 plan Complexity Tracking 记录

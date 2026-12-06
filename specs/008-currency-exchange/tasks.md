# Tasks: 货币兑换页

**Input**: [plan.md](./plan.md), [spec.md](./spec.md), [research.md](./research.md), [data-model.md](./data-model.md), [contracts/](./contracts/), [quickstart.md](./quickstart.md)

**Prerequisites**: 006 已实现（`LcMoney`、`PaymentPacker.packExact`、`SurvivalGate`）。本 feature 不改商店买卖规则。

**Tests**: quickstart 与 plan 要求的纯逻辑单测纳入对应阶段。不要求先写失败测试。

**Organization**: 按用户故事分段，便于单独实现和验收。

## Format: `[ID] [P?] [Story] Description`

- **[P]**: 可与同阶段其他 [P] 任务并行（不同文件、不依赖未完成任务）
- **[Story]**: 仅用户故事阶段使用（US1–US3）

## Phase 1: Setup

**Purpose**: 文案与说明，不改结算行为

- [X] T001 [P] 在 `README.md` 写明 `/mctp exchange` 与交易页兑换入口；注明不写商店、无手续费、不进出银行
- [X] T002 [P] 兑换相关文案写入 `src/main/resources/assets/mctradingpartners/lang/en_us.json` 与 `src/main/resources/assets/mctradingpartners/lang/zh_cn.json`

---

## Phase 2: Foundational

**Purpose**: 可用铜查询、目标组合校验、兑换服务骨架。完成前不得做各用户故事 UI。

**⚠️ CRITICAL**: 所有用户故事依赖本阶段

- [X] T003 为 `src/main/java/pnnh/mctradingpartners/shop/LcMoney.java` 增加只读 `availableCopper(ServerPlayer)`（钱包+背包，不含银行）
- [X] T004 [P] 目标组合校验（未知面值、负数、总价值）于 `src/main/java/pnnh/mctradingpartners/shop/CurrencyExchangeRules.java`（或同等命名）与 `src/test/java/pnnh/mctradingpartners/shop/CurrencyExchangeRulesTest.java`
- [X] T005 服务端等额兑换编排（默认 `packExact`、显式目标、失败回滚）于 `src/main/java/pnnh/mctradingpartners/shop/CurrencyExchangeService.java`
- [X] T006 [P] `PaymentPacker.packExact` 等额与边界单测补充于 `src/test/java/pnnh/mctradingpartners/pricing/PaymentPackerTest.java`

**Checkpoint**: 无 UI 时可用服务端方法对测试玩家逻辑做单测或准备好手工调用

---

## Phase 3: User Story 1 — 打开兑换页并查看持有货币 (Priority: P1) 🎯 MVP

**Goal**: 生存玩家通过命令或交易页打开兑换界面，看到可用铜价值；非生存拒绝；不含银行。

**Independent Test**: 生存 `/mctp exchange` 打开并显示钱包+背包等额价值；创造打开失败；仅银行有钱时显示 0。

- [X] T007 [US1] 注册 `/mctp exchange` 与生存门槛于 `src/main/java/pnnh/mctradingpartners/command/TradingPartnersCommands.java`
- [X] T008 [US1] 打开兑换网络 payload 与客户端打开于 `src/main/java/pnnh/mctradingpartners/network/` 与 `ClientScreens` / `ModNetwork`
- [X] T009 [US1] `CurrencyExchangeScreen` 展示可用铜与面值拆分于 `src/main/java/pnnh/mctradingpartners/client/screen/CurrencyExchangeScreen.java`
- [X] T010 [US1] `ShopTradeScreen` 增加「兑换」按钮跳转同一打开流程

**Checkpoint**: 生存可打开兑换页并看到余额；非生存被拒

---

## Phase 4: User Story 2 — 免费等额兑换成目标面值组合 (Priority: P1)

**Goal**: 高面值优先或指定组合；等额；失败整笔回滚；背包满掉落。

**Independent Test**: 152 铜杂币 → 高面值优先后总价值仍 152；目标超额拒绝且物品不变。

- [X] T011 [US2] 确认兑换 payload 与 `CurrencyExchangeService` 接入于 `src/main/java/pnnh/mctradingpartners/network/`
- [X] T012 [US2] 兑换屏：高面值优先确认、可选显式组合、错误提示于 `CurrencyExchangeScreen.java`
- [X] T013 [P] [US2] 目标超额 / 零余额拒绝单测于 `CurrencyExchangeRulesTest` 或服务测试辅助类

**Checkpoint**: 成功兑换等额；失败不改物品

---

## Phase 5: User Story 3 — 只动玩家货币，不改商店 (Priority: P2)

**Goal**: 兑换路径不读写商店文件、不改银行；无手续费。

**Independent Test**: 兑换前后同一 `.tshop` 与银行余额不变；可用铜价值兑换前后相等。

- [X] T014 [US3] 审计 `CurrencyExchangeService`：无 `ShopPaths` / codec / 店锁调用；文档化于类注释
- [X] T015 [P] [US3] README / 帮助文案强调边界（不写商店、无银行、无手续费）

**Checkpoint**: 边界与规格一致

---

## Phase 6: Polish

**Purpose**: 验收与构建

- [X] T016 [P] 跑通 `gradlew test` 与 `gradlew build`
- [ ] T017 按 `specs/008-currency-exchange/quickstart.md` 做生存模式手工验收并勾选
- [X] T018 [P] `README.md` 与命令帮助和实现一致

---

## Dependencies & Execution Order

### Phase Dependencies

- Setup 无依赖
- Foundational 依赖 Setup，并挡住全部用户故事
- US1 只依赖 Foundational（可先打开只读页）
- US2 依赖 US1 打开链路与 Foundational 兑换服务
- US3 依赖 US2 成功路径，做边界审计
- Polish 在要交付的故事完成之后

### User Story Dependencies

- US1 → US2 → US3（展示 → 执行 → 边界确认）

### Parallel Opportunities

- T001 ∥ T002；T004 ∥ T006；T013 ∥ T012 的文案部分；T015 ∥ T014；T016 ∥ T018

### Implementation Strategy

1. Foundational：可用铜 + 规则 + 服务
2. MVP：命令 + 打开屏 + 交易页入口
3. 确认兑换与失败回滚
4. 边界审计与构建

## Notes

- 铜币 = 1，阶梯与 006 相同
- 不实现自定义汇率或跨货币种类

# Tasks: 个人商店购买与回收

**Input**: [plan.md](./plan.md), [spec.md](./spec.md), [research.md](./research.md), [data-model.md](./data-model.md), [contracts/](./contracts/), [quickstart.md](./quickstart.md)

**Prerequisites**: 005 已实现（个人店路径、编辑器、列表）。本 feature 不实现系统店购买和货币兑换页。

**Tests**: quickstart 与 plan 要求的纯逻辑单测纳入对应阶段。不要求先写失败测试。

**Organization**: 按用户故事分段，便于单独实现和验收。

## Format: `[ID] [P?] [Story] Description`

- **[P]**: 可与同阶段其他 [P] 任务并行（不同文件、不依赖未完成任务）
- **[Story]**: 仅用户故事阶段使用（US1–US6）

## Phase 1: Setup

**Purpose**: 文案与命令说明，不改结算行为

- [X] T001 [P] 在 `README.md` 写明 `/mctp open` 只打开个人店交易，`/mctp open system` 拒绝
- [X] T002 [P] 购买、回收、存取、模式拒绝文案写入 `src/main/resources/assets/mctradingpartners/lang/en_us.json` 与 `src/main/resources/assets/mctradingpartners/lang/zh_cn.json`

---

## Phase 2: Foundational

**Purpose**: 铜价值、账本文档、货币封装、生存模式门槛。完成前不得做各用户故事。

**⚠️ CRITICAL**: 所有用户故事依赖本阶段

- [X] T003 去掉虚拟金并将铜币定为 1，更新 `src/main/java/pnnh/mctradingpartners/pricing/DenominationLadder.java` 与 `src/main/java/pnnh/mctradingpartners/pricing/PaymentPacker.java`
- [X] T004 [P] 按铜 = 1 更新 `src/test/java/pnnh/mctradingpartners/pricing/PaymentPackerTest.java`
- [X] T005 为个人店增加收银台、售卖实物堆、回收额度、已回收堆，改 `src/main/java/pnnh/mctradingpartners/shop/model/SystemShop.java` 与 `src/main/java/pnnh/mctradingpartners/shop/model/ShopOffer.java`
- [X] T006 读写 schema 2，且 schema 1 缺省账本、无实物堆时不可购买，改 `src/main/java/pnnh/mctradingpartners/shop/codec/TshopCodec.java` 与 `src/test/java/pnnh/mctradingpartners/shop/codec/TshopCodecTest.java`
- [X] T007 封装 Lightman's Currency 玩家货币的等额扣付（背包与已装备钱包，不含银行）于 `src/main/java/pnnh/mctradingpartners/shop/LcMoney.java`
- [X] T008 店级锁与账本读写骨架于 `src/main/java/pnnh/mctradingpartners/shop/ShopTradeService.java`
- [X] T009 非生存模式拒绝全部 `/mctp` 子命令于 `src/main/java/pnnh/mctradingpartners/command/TradingPartnersCommands.java`

**Checkpoint**: 旧个人店可加载但买不到货；创造模式命令被拒绝

---

## Phase 3: User Story 1 — 打开个人店并购买 (Priority: P1) 🎯 MVP

**Goal**: 生存玩家打开个人店，按等额铜价值买走实物，货款进入收银台。

**Independent Test**: 准备带 `stacks` 的 schema 2 个人店。另一名生存玩家购买 1 件。买家得到原物品，收银台增加。余额不足时双方不变。`/mctp open system` 被拒绝。

- [X] T010 [US1] 购买校验与出货（数量、等额货款、整笔失败）于 `src/main/java/pnnh/mctradingpartners/shop/ShopTradeService.java`
- [X] T011 [P] [US1] 打开购买界面与购买请求的网络包于 `src/main/java/pnnh/mctradingpartners/network/ModNetwork.java` 及同目录新 payload
- [X] T012 [US1] `/mctp open` 个人店列表与指定店，并拒绝 system，于 `src/main/java/pnnh/mctradingpartners/command/TradingPartnersCommands.java`
- [X] T013 [US1] 只读购买界面（数量默认 1、标价说明、无编辑控件）于 `src/main/java/pnnh/mctradingpartners/client/screen/ShopTradeScreen.java`

**Checkpoint**: 有实物库存的个人店可被其他生存玩家买走

---

## Phase 4: User Story 2 — 放入实物并设置价格 (Priority: P1)

**Goal**: 店主从物品栏拖入售卖库存，并遵守售价与回收价的先后约束。

**Independent Test**: 拖入 3 件后背包减少，重进后仍在。回收价高于售价、售价低于已有回收价、价格为 0 或大于 999,999,999 均不能保存。

- [X] T014 [P] [US2] 价格与额度规则及单测于 `src/main/java/pnnh/mctradingpartners/shop/ShopPriceRules.java` 与 `src/test/java/pnnh/mctradingpartners/shop/ShopPriceRulesTest.java`
- [X] T015 [US2] 店主容器：把物品栏堆叠移入售卖库存于 `src/main/java/pnnh/mctradingpartners/shop/ShopStockMenu.java`
- [X] T016 [US2] 编辑保存只改价格、分类、额度和自动上架，不覆盖收银台与实物堆，于 `src/main/java/pnnh/mctradingpartners/network/SaveShopPayload.java`

**Checkpoint**: 个人店售卖库存只来自拖入的物品；保存不会退回货款

---

## Phase 5: User Story 3 — 把东西卖给个人店 (Priority: P1)

**Goal**: 按物品 id 收购，保留原堆叠，额度与已回收件数不超过 640。

**Independent Test**: 收银台足够时，卖出一把耐久不同的同 id 物品。已回收中是原物品。640 满或余额不足时整笔拒绝。

- [X] T017 [P] [US3] 回收额度与 640 已回收上限单测于 `src/test/java/pnnh/mctradingpartners/shop/ShopTradeRulesTest.java`
- [X] T018 [US3] 按物品 id 扣物、保留组件、减额度、减收银台于 `src/main/java/pnnh/mctradingpartners/shop/ShopTradeService.java`
- [X] T019 [US3] 卖给店铺的请求与顾客按钮于 `src/main/java/pnnh/mctradingpartners/network/ModNetwork.java` 与 `src/main/java/pnnh/mctradingpartners/client/screen/ShopTradeScreen.java`

**Checkpoint**: 未登记的物品不能卖；失败时物品和钱不变

---

## Phase 6: User Story 4 — 提取与自动上架 (Priority: P2)

**Goal**: 店主取走货款和已回收物品；勾选自动上架且已有售卖行时，新收物品并入售卖库存。

**Independent Test**: 提取全部已回收物品，背包满则掉落，店内不再保留。无售卖行时自动上架不生效；补上售卖行后下一笔并入售卖库存。

- [X] T020 [US4] 提取货款（高面值优先）与提取已回收物品于 `src/main/java/pnnh/mctradingpartners/shop/ShopTradeService.java`
- [X] T021 [US4] 自动上架并入同 id 实物售卖行，否则留在已回收，于 `src/main/java/pnnh/mctradingpartners/shop/ShopTradeService.java`
- [X] T022 [US4] 仅店主可见的提取与自动上架控件于 `src/main/java/pnnh/mctradingpartners/client/screen/ShopTradeScreen.java`

**Checkpoint**: 其他玩家看不到提取和上架

---

## Phase 7: User Story 5 — 为回收预存货款 (Priority: P2)

**Goal**: 店主存入收银台。余额不随时间变化，也不因变高而拒绝购买。

**Independent Test**: 新店存入一笔后别的玩家才能按不超过余额的回收价成交。跳过游戏日后余额不变。

- [X] T023 [US5] 店主存入等额铜、拒绝超额与非店主于 `src/main/java/pnnh/mctradingpartners/shop/ShopTradeService.java`
- [X] T024 [US5] 存入数额输入于 `src/main/java/pnnh/mctradingpartners/client/screen/ShopTradeScreen.java`

**Checkpoint**: 尚未卖出过的店也能收购

---

## Phase 8: User Story 6 — 非生存模式拒绝 (Priority: P2)

**Goal**: 创造、冒险、旁观不能打开本模组界面，也不能绕过命令门槛。

**Independent Test**: 三种非生存模式执行 `/mctp editor` 与 `/mctp open`，均被拒绝且商店文件不变。生存模式不受影响。

- [X] T025 [US6] 交易与打开界面的网络包再次检查生存模式于 `src/main/java/pnnh/mctradingpartners/network/ModNetwork.java`
- [X] T026 [US6] 客户端在非生存模式不打开商店界面于 `src/main/java/pnnh/mctradingpartners/client/ClientScreens.java`

**Checkpoint**: 命令与界面两条路都不接受非生存模式

---

## Phase 9: Polish

**Purpose**: 验收与帮助文本

- [X] T027 [P] 跑通 `gradlew test` 与 `gradlew build`
- [ ] T028 按 `specs/006-personal-shop-trade/quickstart.md` 做生存模式手工验收并勾选
- [X] T029 [P] 命令帮助与 `README.md` 中的 open 表和实现一致

---

## Dependencies & Execution Order

### Phase Dependencies

- Setup 无依赖
- Foundational 依赖 Setup，并挡住全部用户故事
- US1 只依赖 Foundational，可用手写 schema 2 文件验收
- US2 依赖 Foundational；与 US1 共用购买界面，但拖入库存可单独验收
- US3 依赖 Foundational 与 US1 的购买界面；回收规则不依赖 US2 的拖放
- US4 依赖 US3 的已回收物品
- US5 依赖 Foundational 的收银台；与 US3 一起才形成「先存钱再收购」
- US6 的命令拒绝在 T009 已开始；本阶段补上界面和网络包
- Polish 在要交付的故事完成之后

### User Story Dependencies

- **US1 (P1)**: Foundational 之后即可开始
- **US2 (P1)**: Foundational 之后即可开始
- **US3 (P1)**: Foundational 之后即可开始；顾客按钮放在 US1 的界面上
- **US4 (P2)**: 需要 US3 的已回收数据
- **US5 (P2)**: Foundational 之后即可开始
- **US6 (P2)**: T009 之后补路径；可与 US1 并行

### Parallel Opportunities

- T001 与 T002 可并行
- T004 可与 T005 并行（T004 仍应在 T003 之后跑测试）
- T011 可与 T010 并行，直到把购买按钮接到服务
- T014 可与 T015 并行
- T017 可与 T018 的界面部分并行
- US5 可与 US1 由不同人同时做

### Parallel Example: User Story 1

```text
T011 网络包定义于 network/ModNetwork.java 与新 payload
T010 购买结算于 shop/ShopTradeService.java
```

两条在接到同一按钮前可分开写。

## Implementation Strategy

### MVP First (User Story 1 Only)

1. 完成 Phase 1 与 Phase 2
2. 完成 Phase 3
3. 用手写带实物堆的个人店验证购买与整笔失败
4. 确认 `/mctp open system` 被拒绝后再继续

### Incremental Delivery

1. US1：能买
2. US2：店主能放入真正的货
3. US3：别人能卖给店
4. US4：店主能取货，自动上架可用
5. US5：没卖出过也能预存货款
6. US6：非生存模式的界面路径也堵上

可玩的最小闭环是 US1 + US2。只做 US1 时，库存要靠测试文件准备。

## Notes

- 系统店无限库存、固定虚空库存、游戏日补货、收银台上限属于 007
- 货币兑换页属于 008
- 编辑器全量保存不得覆盖 `cashierCopper`、售卖实物堆和已回收堆

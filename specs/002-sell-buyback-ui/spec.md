# 功能规格：上架售卖 / 回收与分类可搜索下拉

**Feature Branch**: `002-sell-buyback-ui`  
**Created**: 2026-12-05  
**Status**: Draft  
**Input**: 上架页双价（售卖 + 回收）、分类可搜索下拉与 tooltip；浏览页右键移除；回收价为售价 8 折且 LC 高面值优先；VSS `SELL` 语义先实现后实机验证

## User Scenarios & Testing

### User Story 1 - 上架页双价布局与推荐（Priority: P1）

作为管理员，我在上架页看到「分类（左）— 售卖价 — 回收价」；推荐后填入 CA 售价与 8 折回收价；LC 分类下两个价格框旁显示对应币种图标；悬停三个框有含义说明。

**Independent Test**: 打开添加页 → Suggest 一物品 → 售价与回收价（约 80%）均有值；LC 时两侧有币图标；悬停显示 tooltip。

**Acceptance Scenarios**:

1. **Given** 已选物品且 CA 可用，**When** 点推荐，**Then** 售卖价 = buy_vss，回收价 = floor(buy_vss × (1 − sell_fee))（默认 fee=0.20）。
2. **Given** 目标分类为以物换物，**When** 售卖价或回收价有有效 VSS 值，**Then** 各自右侧（或换行）显示高面值优先的 LC 图标×数量；不足 1 铜抬到 1 铜。
3. **Given** 鼠标悬停分类 / 售卖价 / 回收价输入区，**When** 停留，**Then** 显示该字段用途的简短说明。

### User Story 2 - 分类可搜索下拉（Priority: P1）

分类框支持过滤、下拉选择或手输；候选项来自当前商店已有分类名 + 标签规则建议名；超过 30 条时只显示前 30，末行提示「还有更多，请优化关键词」且不可选。

**Acceptance Scenarios**:

1. **Given** 商店有多于 30 个分类名匹配某关键词，**When** 打开下拉，**Then** 可见至多 30 条可选 + 1 条不可选提示。
2. **Given** 用户输入未在列表中的分类名，**When** 上架，**Then** 允许手输并按既有规则创建/匹配分类。

### User Story 3 - 上架售卖与上架回收（Priority: P1）

底栏为「上架售卖」「上架回收」「返回」（无下架）。售卖写入 `BUY`；回收写入同分类下独立的 `SELL` merchant，支付为回收价（货币 money 或 LC A/B）。可单独上架回收；同物品同分类 BUY 与 SELL 可并存；更新时按 tradeType 分别更新。

**Acceptance Scenarios**:

1. **Given** 有效售卖价，**When** 上架售卖，**Then** 同分类新增或更新 BUY 行，不删除已有 SELL。
2. **Given** 有效回收价，**When** 上架回收，**Then** 同分类新增或更新 SELL 行，不删除已有 BUY；LC 回收打包高面值优先。
3. **Given** 回收 VSS 不足 10，**When** 上架回收到以物换物分类，**Then** 支付抬到 1 铜币。

### User Story 4 - 浏览页右键移除（Priority: P1）

添加页无下架；浏览页商品列表右键弹出菜单可移除该条（售卖或回收）。

**Acceptance Scenarios**:

1. **Given** 列表中有一条 BUY 或 SELL，**When** 右键 → 移除，**Then** 该 merchant 从内存删除并标 dirty；需 Save 落盘。
2. **Given** 同物品同时有售与收，**When** 只移除其中一条，**Then** 另一条保留。

### Edge Cases

- CA 无效：允许手填售价；回收价可手填或按当前售价框推算。
- 改售价不自动强制改回收价（推荐时一起填；之后可独立编辑）。
- VSS 对 `item_for_item` + `SELL` 的运行时语义以实机为准；本规格先按「玩家交 itemResult，获得 money/A/B」实现，不一致再开调整。
- 下拉打开时点击外部关闭；键盘 Esc 关闭。
- 窄屏：LC 图标可换到下一行，不与输入框重叠。

## Requirements

### Functional Requirements

- **FR-001**: 上架页 MUST 提供分类、售卖价（VSS）、回收价（VSS）三个可编辑字段；悬停 MUST 显示用途 tooltip。
- **FR-002**: 分类控件 MUST 支持搜索过滤、下拉选择与手输；匹配过多时 MUST 最多展示 30 条可选 + 1 条不可选「更多」提示。
- **FR-003**: 推荐 MUST 写入售卖价 buy_vss，并写入回收价 floor(buy_vss × (1 − sell_fee))；sell_fee 默认可配置为 0.20。
- **FR-004**: 以物换物时，售卖价与回收价各自 MUST 用高面值优先打包至多 2 档 LC，并在对应输入旁显示图标；不足 10 VSS 抬到 1 铜。
- **FR-005**: 「上架售卖」MUST 写/更新 `TradeType.BUY`；「上架回收」MUST 写/更新同分类 `TradeType.SELL`；二者 MUST 互不覆盖。
- **FR-006**: 上架页 MUST NOT 提供下架按钮；底栏为上架售卖、上架回收、返回。
- **FR-007**: 浏览页商品行 MUST 支持右键菜单移除该 merchant（BUY 或 SELL）。
- **FR-008**: 浏览列表 SHOULD 区分售卖与回收展示（如「售」「收」标记）。
- **FR-009**: 允许在无 BUY 时单独存在 SELL（及反之）。

### Key Entities

- **SellOffer (BUY)**: 玩家付钱/币买走商品  
- **BuybackOffer (SELL)**: 玩家交商品换回钱/币  
- **CategoryCombo**: 可搜索分类输入  
- **sell_fee**: 回收折扣（默认 0.20 → 8 折）

### Assumptions

- VSS `SELL` 在 currency / item_for_item 下均将 money 或 A/B 视为给玩家的报酬；实机验证后若不符再调整规格。
- 回收 LC 打包与售卖相同：高面值优先（不用 prefer_low）。
- 不在本功能做 SELL 的 Upload 权限变更（仍走既有 Save/Upload）。

## Success Criteria

- **SC-001**: 管理员能在一次会话内对同一物品分别完成售卖上架与回收上架，浏览页可见两条且可分别右键删除。
- **SC-002**: 推荐后回收价数值等于 floor(售卖价 × 0.8)（默认 fee）；手动改价后两侧 LC 图标与各自 VSS 一致。
- **SC-003**: 分类下拉在超过 30 条匹配时不超过 30 条可选，并出现不可选提示行。
- **SC-004**: 三个价格/分类字段悬停均有可读说明；窄分辨率下控件不互相重叠到不可用。

# Feature Specification: 无限库存与收银台节流精简

**Feature Branch**: `012-unlimited-cashier-shops`

**Created**: 2026-12-18

**Status**: Draft

**Input**: User description: "销售与回收统一无限库存；购买页不显示库存；取消静态库存与按游戏日补货，仅用收银台余额调节买卖；编辑器去掉切换供货与库存策略/数量设定，保留清空分类且清空后删除该分类；去掉分类名后的 [LC]；移除系统商店列表页，仅支持带 shopId 的命令；editor 对不存在的店打开即内存创建、Save 才落盘；新增 /mctp delete 需二次确认；购买页数量旁显示预估金额，非法/未选中显示 —，收银台将导致失败时提示并禁用对应按钮；收银台余额与上限保持现状显示/规则。"

## User Scenarios & Testing *(mandatory)*

### User Story 1 - 买卖只受收银台约束 (Priority: P1)

生存玩家用 `/mctp open <shopId>` 打开已有系统店。列表不显示每行库存或可用额度。购买成功则货款进入收银台（不超过上限）；向商店卖出成功则从收银台付款并销毁物品。没有「卖光」或「回收额度用尽」；唯一限制是玩家钱包、数量合法性，以及收银台已满（不能再买）或余额不足（不能再回收）。

**Why this priority**: 核心经济模型变更。

**Independent Test**: 配置无限语义的店后，连续购买直到将触顶则失败；收银台归零后回收失败；中间成交不依赖库存字段。

**Acceptance Scenarios**:

1. **Given** 店内有在售行且收银台未满，**When** 玩家购买合法数量，**Then** 成交，物品到账，收银台增加，界面无库存数字。
2. **Given** 本笔货款会使收银台超过上限，**When** 确认购买，**Then** 整笔拒绝，提示与禁用态一致。
3. **Given** 店内有回收行且收银台余额足够，**When** 玩家卖出合法数量，**Then** 成交，物品销毁，收银台减少。
4. **Given** 收银台余额小于本笔回收款，**When** 尝试卖出，**Then** 整笔拒绝，提示与禁用态一致。
5. **Given** 任意报价，**When** 查看购买页行，**Then** 不显示库存/额度/`×N`/「无限」可用量标签。

---

### User Story 2 - 购买页预估金额与按钮门禁 (Priority: P1)

玩家选中一行并修改数量时，数量框左侧显示本笔预估花费或收入（按当前启用方向），并换算成较大面值硬币展示。未选中、数量非正整数或非数字时显示「—」。若按当前数量成交会因收银台满（购买）或不足（回收）失败，则显示明确提示，且对应购买或回收按钮不可点。

**Why this priority**: 去掉库存后，收银台成为主要反馈，需要事前可见。

**Independent Test**: 改数量观察预估；把数量调到会顶满/掏空收银台时按钮变灰并有提示。

**Acceptance Scenarios**:

1. **Given** 选中在售且数量为合法正整数，**When** 查看数量框左侧，**Then** 显示预估花费（大面值打包），购买可用（若收银台允许）。
2. **Given** 选中回收且数量合法，**When** 查看，**Then** 显示预估收入，回收按钮按收银台是否足够启用。
3. **Given** 未选中或数量非法，**When** 查看，**Then** 预估为「—」，成交按钮不可用。
4. **Given** 选中在售且 `单价×数量` 会使收银台超上限，**When** 查看，**Then** 有「因收银台满将失败」类提示，购买按钮不可点。
5. **Given** 选中回收且 `单价×数量` 大于收银台余额，**When** 查看，**Then** 有「因收银台不足将失败」类提示，回收按钮不可点。

---

### User Story 3 - 命令入口无列表 (Priority: P1)

玩家只能用带商店名的命令打开交易或编辑。命令树中不再有无参数的 `/mctp open` 与 `/mctp editor`。有管理权限者用 `/mctp editor <shopId>` 打开编辑：若磁盘尚无该店，进入空店草稿，**直到点击 Save 才写入文件**；已有文件则加载编辑。`/mctp delete <shopId>` 在确认后删除该店文件（不论是否仍有报价）。`/mctp open <shopId>` 仅打开已存在的店交易，不存在则失败提示。

**Why this priority**: 去掉列表页后入口与生命周期必须清楚。

**Independent Test**: 无参命令不可用；editor 新 id 不落盘直至 Save；delete 确认后文件消失；open 缺店失败。

**Acceptance Scenarios**:

1. **Given** 任意玩家，**When** 输入无参 `/mctp open` 或 `/mctp editor`，**Then** 命令无法匹配（无该重载）。
2. **Given** 管理权限者，**When** `/mctp editor newshop` 且磁盘无此文件，**Then** 打开空编辑界面且磁盘仍无该文件；**When** 点击 Save，**Then** 文件出现。
3. **Given** 已有系统店，**When** `/mctp open thatid`，**Then** 打开交易页。
4. **Given** 管理权限者，**When** `/mctp delete thatid` 并在二次确认中同意，**Then** 商店文件删除且目录刷新。
5. **Given** 管理权限者，**When** `/mctp delete thatid` 后在确认中取消，**Then** 文件仍在。

---

### User Story 4 - 编辑器去掉供货策略 UI (Priority: P1)

编辑器不再出现「切换供货」及选中后的库存/额度/补货数字框。保留「清空分类」：清空该分类下所有报价后，**删除该分类本身**。左侧分类名不再带 `[LC]` 标识。仍可上架、右键移除单条、保存、关闭。

**Why this priority**: 与无限库存模型对齐，去掉无效控件。

**Independent Test**: 界面无供货切换与库存字段；清空分类后面板不再列出该分类。

**Acceptance Scenarios**:

1. **Given** 编辑器打开，**When** 查看底部与选中态，**Then** 无切换供货、无库存策略/数量设定控件。
2. **Given** 某分类下有若干报价，**When** 确认清空分类，**Then** 该分类下报价清空且分类从列表消失。
3. **Given** 分类列表，**When** 查看名称，**Then** 无 `[LC]` 后缀。
4. **Given** 上架售卖与回收，**When** 保存并交易，**Then** 按无限 + 收银台规则成交，无需配置供货模式。

---

### Edge Cases

- Save 新店与已有店：已有店仍按账本合并规则保留收银台等服务端权威字段（若仍适用）；新店首次 Save 直接创建文件。
- 删除不存在的 shopId：提示未找到，不弹无意义确认或确认后提示未找到。
- 删除确认面向玩家：回车执行命令后出现确认界面；取消关闭确认且不删。
- 非玩家执行源（控制台）：允许带显式 `confirm` 子参数删除，或拒绝并提示仅玩家可确认——默认：**仅玩家**可走确认屏；控制台需 `/mctp delete <id> confirm`。
- 清空已空分类：若分类已无报价，清空操作应仍删除该分类（或提示已空并删除）；避免留下空壳分类。
- 购买页仍显示收银台余额行；上限逻辑与硬顶保持现状，本期不改配置入口。

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: 系统店售卖与回收 MUST 均为无限供给/无限回收额度；MUST NOT 再使用静态库存或按游戏日补货。
- **FR-002**: 购买页 MUST NOT 显示每行库存或可用额度。
- **FR-003**: 成交门禁 MUST 保留：购买受收银台上限约束；回收受收银台余额约束；收银台显示与上限规则保持现状。
- **FR-004**: 数量框左侧 MUST 显示预估金额（启用方向）；未选中或数量非法时 MUST 显示「—」。
- **FR-005**: 若本笔会因收银台满/不足失败，MUST 提示，且对应购买/回收按钮 MUST 不可点击。
- **FR-006**: 命令树 MUST 仅含：`/mctp open <shopId>`、`/mctp editor <shopId>`、`/mctp delete <shopId>`（及控制台用 confirm 变体）、`/mctp reloadshops`。MUST NOT 提供无参 open/editor，MUST NOT 再提供系统商店列表页。
- **FR-007**: `/mctp editor <shopId>` 在店不存在时 MUST 打开内存草稿且 MUST NOT 写盘，直到用户 Save。
- **FR-008**: `/mctp delete <shopId>` MUST 经二次确认后删除该店文件（允许非空）；权限与 editor 同级管理权限；生存门槛与其它命令一致。
- **FR-009**: 编辑器 MUST 移除切换供货与库存策略/数量设定；MUST 保留清空分类，且清空后删除该分类项；分类名 MUST NOT 显示 `[LC]`。
- **FR-010**: `.tshop` 与模型 MUST 删除供货/库存/额度/补货相关字段（未发布，不做兼容）；写出仅保留商店与报价所需字段。

### Key Entities

- **系统店**: id、显示名、收银台余额与上限、分类与报价；无 restockDay。
- **报价**: 方向、物品、数量（单笔单位）、标价；无 supply/stock/quota/restock 字段。
- **草稿店**: 仅存在于编辑会话，Save 前无磁盘文件。

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 管理员配置店时不再需要选择或编辑任何库存策略，上架后即可按价买卖。
- **SC-002**: 买家仅通过命令中的商店名进入交易，并能在改数量时预先看到花费/收入及收银台失败原因。
- **SC-003**: 抽查新保存的 `.tshop`，不含 supply/stock/quota/restock 类字段。
- **SC-004**: 对不存在的 id 执行 editor 后、Save 前，磁盘无对应文件；Save 后出现；delete 确认后消失。

## Assumptions

- 未发布，无历史数据迁移与协议兼容负担；协议版本可递增。
- `/mctp delete` 可删除非空店；确认文案包含商店 id（可附带报价数量）。
- 玩家删除走确认界面；控制台使用 `/mctp delete <shopId> confirm`。
- 「清空分类」对已无报价的分类：直接删除该分类。
- 收银台上限字段与硬顶行为不改；不新增编辑上限的 UI。

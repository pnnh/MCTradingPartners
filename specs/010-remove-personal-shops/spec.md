# Feature Specification: 移除个人商店范围

**Feature Branch**: `010-remove-personal-shops`

**Created**: 2026-12-11

**Status**: Draft

**Input**: User description: "暂时完全移除个人商店（编辑与购买）。模组只保留系统商店。`/mctp open` 与 `/mctp editor` 直接等于系统店列表，不保留 `system` 子命令。schema 删除个人店专用字段。本 feature 只删范围与死代码；系统店编辑与购买 UX 另开第二期。"

## User Scenarios & Testing *(mandatory)*

### User Story 1 - 命令只打开系统店 (Priority: P1)

生存玩家执行 `/mctp open` 或 `/mctp open <shopId>`，进入系统店列表或指定系统店买卖。有管理权限的玩家执行 `/mctp editor` 或 `/mctp editor <shopId>`，进入系统店列表或指定系统店编辑。不再存在 `personal` 或 `system` 子命令，也不再能按玩家名打开别人的店。

**Why this priority**: 入口决定玩家能否找到唯一的商店范围。

**Independent Test**: 生存模式 `/mctp open` 打开系统店列表；`/mctp editor system` 之类旧写法不可用或无法匹配；有管理权限者 `/mctp editor` 打开系统店列表。

**Acceptance Scenarios**:

1. **Given** 生存玩家，**When** `/mctp open`，**Then** 打开系统店只读列表（可买卖，不可在此新建删除）。
2. **Given** 生存玩家，**When** `/mctp open <shopId>`，**Then** 打开该系统店交易界面。
3. **Given** 有管理权限的玩家，**When** `/mctp editor`，**Then** 打开系统店列表（可新建、打开、删除空店）。
4. **Given** 任意玩家，**When** 输入 `/mctp open personal` 或 `/mctp editor system`，**Then** 命令树中无这些字面量（解析失败或不是本模组子命令）。
5. **Given** 无管理权限的生存玩家，**When** `/mctp editor`，**Then** 拒绝（与原先系统店编辑权限一致）。

---

### User Story 2 - 个人店能力与字段消失 (Priority: P1)

模组不再加载或写入 `personal/<uuid>/` 下的商店。交易与编辑不再出现存入/提取收银台、放入/取回物品、自动上架、实物预上架。商店文件 schema 不再包含个人店专用字段。

**Why this priority**: 去掉第二条范围后，规则与文件格式才能收敛到系统店。

**Independent Test**: 代码与文档中无个人店路径；新保存的 `.tshop` 不含 `received`、`stacks`、`autoList`、`supply=physical`；交易界面无店主账本按钮。

**Acceptance Scenarios**:

1. **Given** 服务器启动或 reloadshops，**When** 目录下仍有 `personal/`，**Then** 不被加载进商店目录。
2. **Given** 系统店交易界面，**When** 查看，**Then** 只有数量、购买、卖出、关闭（及必要展示），没有存取、放入、取回、自动上架。
3. **Given** 保存系统店，**When** 写出文件，**Then** 不含 `received`、报价行 `stacks`、`autoList`，且 `supply` 仅为 unlimited/static/timed。
4. **Given** 读入仍含旧个人字段的文件，**When** 解析，**Then** 忽略这些字段（或不写出），不因此崩溃；系统店业务仍按 009 规则运行。

---

### User Story 3 - 系统店原有买卖与编辑仍可用 (Priority: P1)

去掉个人店后，系统店无限/固定/按日售卖、无限/固定/按日回收、收银台水池、懒结算补货、编辑器上架与保存仍按 009 行为工作。本 feature 不改系统店交互布局或文案体验（留给第二期）。

**Why this priority**: 删除范围不能破坏当前唯一产品路径。

**Independent Test**: 配置系统店售卖与回收后，生存玩家能买能卖；OP 能列表、编辑、保存；单元测试覆盖系统店规则仍通过。

**Acceptance Scenarios**:

1. **Given** 已配置的系统店，**When** 生存玩家购买与回收，**Then** 收银台与库存/额度按 009 规则变化。
2. **Given** 有管理权限者，**When** 编辑并保存系统店，**Then** 文件写回系统目录且可供打开交易。
3. **Given** 本 feature 完成，**When** 对比交易/编辑界面布局，**Then** 不要求相对 009 有 UX 改进（允许因删除死按钮而更干净）。

---

### Edge Cases

- 磁盘上遗留的 `personal/` 目录不自动删除；只是不再被读取。
- 旧命令习惯（`open personal`、`editor system`）全部失效；帮助与 README 只写新命令。
- 空白或未知 scope 字符串若仍出现在内部 API，不得再默认成 personal。
- 第二期 UX 不在本 feature 范围：不重做供货编辑控件、不重排购买页信息架构。

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: `/mctp open` MUST 打开系统店列表；`/mctp open <shopId>` MUST 打开该系统店交易。MUST NOT 提供 `personal` 或 `system` 子命令。
- **FR-002**: `/mctp editor` MUST 打开系统店列表（需管理权限）；`/mctp editor <shopId>` MUST 打开/创建该系统店编辑。MUST NOT 提供 `personal` 或 `system` 子命令，MUST NOT 按玩家引用打开他人商店。
- **FR-003**: 模组 MUST NOT 扫描、加载或保存 `personal/<uuid>/` 商店文件。
- **FR-004**: 写出的 `.tshop` MUST NOT 包含 `received`、报价 `stacks`、`autoList`、`supply=physical`。读入时 MAY 忽略这些字段。
- **FR-005**: 交易与服务端 MUST NOT 再提供个人店账本操作：存入/提取收银台、放入/取回物品、自动上架、stock 菜单。
- **FR-006**: 系统店买卖、补货、收银台上限、编辑保存行为 MUST 与 009 一致（本 feature 不引入 UX 重设计）。
- **FR-007**: README、语言键与冒烟脚本 MUST 反映仅系统店的命令与能力。

### Key Entities

- **系统店文件**: 仅位于 `system/<shopId>.tshop`。
- **售卖/回收行**: 仅 unlimited/static/timed（售卖）与 unlimited/static/timed（回收）；无实物堆、无自动上架。
- **收银台**: 仅由玩家购买增加、玩家回收减少。

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 生存玩家用两条命令（`/mctp open` 与带 shopId）即可到达系统店买卖，无需选择 personal/system。
- **SC-002**: 源码与公开文档中不再出现可用的个人店命令路径或 personal 数据根作为权威路径。
- **SC-003**: 抽查保存后的系统店文件，个人店专用字段不再写出。
- **SC-004**: 系统店购买/回收/编辑保存的既有单元测试或等价断言全部通过。

## Assumptions

- 模组尚未正式发布；不做低版本协议/文件兼容承诺。读旧字段时忽略即可，不必生成个人店迁移备份。
- 第二期单独做系统店编辑与购买 UX。
- `/mctp reloadshops` 保留，仅重载系统店。

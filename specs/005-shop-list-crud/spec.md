# Feature Specification: 商店列表增删

**Feature Branch**: `005-shop-list-crud`

**Created**: 2026-12-05

**Status**: Draft

**Input**: User description: "无 shopId 时弹出商店列表页；仅支持新增与删除（不改名）；删除要求全部分类 offers 总数为 0 且二次确认；基于 004 服务端权威目录与 personal/system 权限；选中后进入既有编辑器。"

## User Scenarios & Testing *(mandatory)*

### User Story 1 - 无 shopId 时打开自己的个人店列表 (Priority: P1)

作为普通玩家，我执行 `/mctp editor` 或 `/mctp editor personal`（不带 shopId）。系统打开我的个人商店列表；我可新建空店、打开已有店进入编辑器，或在空店上删除。

**Why this priority**: 004 要求带 shopId；无列表则无法发现/创建商店，流程仍断。

**Independent Test**: 无 OP 执行无参 editor → 见自己的列表 → 新建 `demo` → 进入编辑 → 返回列表可见。

**Acceptance Scenarios**:

1. **Given** 玩家 A 无个人店，**When** `/mctp editor`，**Then** 打开空列表并可新建。
2. **Given** 列表页，**When** 输入合法 shopId 并确认新建，**Then** 服务端创建空 personal 店并进入编辑器（或列表刷新后可选中进入）。
3. **Given** 列表中有空店，**When** 删除并二次确认，**Then** 对应 `.tshop` 从个人目录移除。
4. **Given** 店内 offers 总数 > 0，**When** 尝试删除，**Then** 拒绝并提示先清空商品。

---

### User Story 2 - OP 系统店列表 (Priority: P1)

作为管理权限玩家，我执行 `/mctp editor system`（无 shopId）打开系统店列表，可新建/打开/删除空系统店。

**Why this priority**: 与个人列表对称；系统店运维入口。

**Independent Test**: OP `/mctp editor system` → 新建 → 删除空店；普通玩家无此入口。

**Acceptance Scenarios**:

1. **Given** OP，**When** `/mctp editor system`，**Then** 列出 `system/` 下商店。
2. **Given** 普通玩家，**When** `/mctp editor system`，**Then** 被拒绝。
3. **Given** 非空系统店，**When** 删除，**Then** 拒绝。

---

### User Story 3 - OP 代管他人个人店列表 (Priority: P2)

作为 OP，我执行 `/mctp editor personal <player>`（无 shopId）查看该玩家个人店列表，可新建/打开/删除其空店。

**Why this priority**: 对齐 004 代管；依赖列表基础设施。

**Independent Test**: OP 带玩家名打开列表；普通玩家带他人名被拒。

**Acceptance Scenarios**:

1. **Given** OP 与玩家 B，**When** `/mctp editor personal B`，**Then** 显示 B 的 personal 店列表。
2. **Given** 普通玩家，**When** `/mctp editor personal B`，**Then** 被拒绝。

---

### User Story 4 - 从列表进入编辑与返回 (Priority: P2)

作为用户，我在列表中选择商店进入既有浏览/上架编辑器；关闭或返回可回到列表（同一 scope/owner 上下文）。

**Why this priority**: 闭环体验；依赖 US1/US2。

**Independent Test**: 列表 → 打开 → 保存 → 返回列表，脏状态不丢文件（已保存则列表元数据可刷新）。

**Acceptance Scenarios**:

1. **Given** 列表有店，**When** 选择打开，**Then** 进入与 `/mctp editor … <shopId>` 相同的编辑体验。
2. **Given** 编辑器，**When** 返回列表，**Then** 仍在原 scope/owner 列表。

---

### Edge Cases

- 非法 shopId 新建 → 拒绝（同 004 字符集）。
- 重名新建 → 拒绝或打开已有（默认：提示已存在，不覆盖）。
- 删除不可逆；必须二次确认。
- 不提供重命名 shopId。
- 列表数据来自服务端，非客户端本地盘。

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: 当 `/mctp editor` 相关调用**省略 shopId** 时，MUST 打开商店列表 UI（而非报错退出）；带 shopId 的行为保持 004。
- **FR-002**: 列表 MUST 按当前命令上下文限定：自己的 personal、指定玩家的 personal（仅管理权限）、或 system（仅管理权限）。
- **FR-003**: 用户 MUST 能在列表中**新建**空商店（合法 shopId）；服务端创建空 `.tshop` 后 MUST 可进入编辑或刷新列表。
- **FR-004**: 用户 MUST 能**删除**商店，当且仅当该店全部分类下 offers 总数为 0；否则 MUST 拒绝并提示先清空；删除 MUST 二次确认且仅删权威目录中对应文件。
- **FR-005**: 列表 MUST NOT 提供重命名 shopId。
- **FR-006**: 选择已有商店 MUST 打开与 004 相同的编辑器同步通道（S2C 正文）。
- **FR-007**: 新建/删除/列表查询的权限 MUST 与 004 `ShopAccess` 一致（服务端强制）。
- **FR-008**: 普通玩家 MUST NOT 看到或操作系统店列表，MUST NOT 列出他人 personal 店。

### Key Entities

- **ShopListEntry**：scope、ownerUuid（可空）、shopId、可选 offerCount / 是否可删。
- **ShopListContext**：当前列表的 scope + owner（自己或代管目标）。

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 新玩家可在 1 分钟内完成「无参打开列表 → 新建 → 进入编辑」。
- **SC-002**: 对 offers>0 的店，10/10 次删除尝试被拒绝且文件仍在。
- **SC-003**: 空店删除后，列表与磁盘均不再出现该 shopId。
- **SC-004**: 无管理权限用户无法打开 system 或他人 personal 列表（抽查拒绝率 100%）。

## Assumptions

- 依赖 004 已落地的路径、鉴权、打开/保存通道。
- 「返回列表」可通过关闭编辑器后再次发列表包，或客户端保留上下文再请求刷新。
- 重名策略：拒绝新建并提示已存在。
- 不包含购买/`/mctp open`、不包含保存历史备份。

## Out of Scope

- 重命名、移动、批量导入导出。
- 跨玩家商店搜索（除 OP 显式指定 `<player>`）。
- 购买与兑换 UI。

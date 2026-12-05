# Feature Specification: 服务端权威商店编辑存储

**Feature Branch**: `004-server-editor-authority`

**Created**: 2026-12-05

**Status**: Draft

**Input**: User description: "所有商店文件直接落在服务端模组数据目录（mcstorage/mctradingpartners），分 system 与 personal/<uuid>；取消本地草稿与 Upload；编辑器手动 Save 写服务端；/mctp editor 对普通玩家开放 personal，system 与代管他人店仅 OP；移除 /mctp_client；购买/兑换留给后续 /mctp open；商店列表增删另开 feature。"

## User Scenarios & Testing *(mandatory)*

### User Story 1 - 普通玩家编辑自己的个人店 (Priority: P1)

作为普通玩家，我执行 `/mctp editor personal my_shop`（或等价默认 personal）。若该店尚不存在，系统为我创建空个人店；我在编辑器中上架/改价后点击保存，内容持久化到服务端个人店目录。我不能指定 system，也不能编辑他人的店。

**Why this priority**: 去掉本地 Upload 后，这是个人经济编辑的主闭环；无此则流程断裂。

**Independent Test**: 无 OP 账号在专用服或单机未作弊下执行命令 → 上架 → 保存 → 重启或重开编辑器后商品仍在对应个人路径下。

**Acceptance Scenarios**:

1. **Given** 玩家 A 无 OP，**When** 执行 `/mctp editor personal demo` 且 `demo` 不存在，**Then** 创建空个人店并打开编辑器。
2. **Given** 玩家 A 已打开自己的 `demo` 并上架商品（内存脏），**When** 点击保存，**Then** 服务端个人店文件更新，状态变为已同步。
3. **Given** 玩家 A 无 OP，**When** 执行 `/mctp editor system anything`，**Then** 被拒绝并提示无权操作系统店。
4. **Given** 玩家 A 无 OP，**When** 尝试打开或保存玩家 B 的个人店，**Then** 被拒绝。

---

### User Story 2 - OP 编辑系统店 (Priority: P1)

作为具备 OP / 作弊权限的玩家，我执行 `/mctp editor system catalog` 打开或创建系统店，编辑上架后保存；普通玩家无法写入系统店。

**Why this priority**: 系统店是整合包官方货架的权威来源，与个人店权限必须同时正确。

**Independent Test**: OP 创建并保存系统店；降为普通权限后无法再保存系统店；文件位于系统店目录。

**Acceptance Scenarios**:

1. **Given** OP 玩家，**When** `/mctp editor system catalog`，**Then** 打开或创建系统店并进入编辑器。
2. **Given** OP 已改系统店，**When** 保存，**Then** 系统店文件更新。
3. **Given** 曾为 OP 的玩家现已无 OP，**When** 尝试保存系统店或再次 `/mctp editor system …`，**Then** 被拒绝；其仍可编辑自己的 personal 店。

---

### User Story 3 - OP 代管他人个人店 (Priority: P2)

作为 OP，我执行 `/mctp editor personal <player> [shopId]`（`<player>` 为在线/可解析的用户名或 UUID）打开或创建该玩家名下的个人店并保存；删改规则与本人编辑相同（本 feature 不包含列表删店，但保存写入目标为该玩家目录）。

**Why this priority**: 运维需要；依赖 P1 的个人路径与权限框架。

**Independent Test**: OP 用玩家名与 UUID 两种形式打开同一玩家店；普通玩家无法使用带 `<player>` 的代管形式。

**Acceptance Scenarios**:

1. **Given** OP 与玩家 B，**When** `/mctp editor personal B shop1`，**Then** 打开/创建 B 目录下的 `shop1`。
2. **Given** OP 使用 B 的 UUID，**When** 打开同一店，**Then** 与用户名解析到同一所有者目录。
3. **Given** 普通玩家，**When** `/mctp editor personal B shop1`，**Then** 被拒绝。

---

### User Story 4 - 移除本地草稿与客户端旁路命令 (Priority: P2)

作为管理员，我确认编辑器不再依赖本地 shops 目录与 Upload；`/mctp_client` 系列不可用；保存只写服务端模组数据目录。重载目录命令（若保留）针对新根路径。

**Why this priority**: 防止双源真相与旧流程误导运维。

**Independent Test**: 文档与命令表无 Upload/本地根；执行已移除的客户端命令无效果或提示已移除；保存后仅新路径出现文件。

**Acceptance Scenarios**:

1. **Given** 旧流程习惯，**When** 在编辑器中查找 Upload，**Then** 无上传入口（或明确不可用）。
2. **Given** 客户端，**When** 执行 `/mctp_client editor`，**Then** 命令不存在或明确提示改用 `/mctp editor`。
3. **Given** 已保存的商店，**When** 在实例目录下查看，**Then** 文件位于 `mcstorage/mctradingpartners/system|personal/...`，而非旧 config 本地草稿路径作为权威。

---

### Edge Cases

- 指定的 `shopId` 含非法字符或不合法格式 → 拒绝并提示允许的字符集。
- 保存时网络断开或无权限 → 不写半文件；客户端提示失败，内存可仍为脏。
- OP 失去权限时若仍开着系统店编辑界面 → 下次保存必须失败；再次获 OP 后可再保存。
- `<player>` 无法解析（无此人）→ 拒绝打开/创建。
- 未带 `shopId`：本 feature **不**交付商店列表增删 UI；命令可要求 shopId，或打开后提示需指定商店（完整列表页属后续 feature）。
- 历史版本备份：明确不在本 feature。

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: 商店权威文件 MUST 仅存储在游戏实例下的模组数据根：`mcstorage/mctradingpartners/`（`mcstorage/` 为固定前缀；`mctradingpartners/` 为模组 id 小写）。相对该根：`system/{shopId}.tshop` 与 `personal/{ownerUuid}/{shopId}.tshop`。
- **FR-002**: 系统 MUST 取消「本地草稿目录编辑 → Upload → 服务端」作为权威链路；编辑器保存 MUST 将当前商店内容提交并由服务端写入上述路径（原子替换，避免半文件）。
- **FR-003**: 打开编辑器时 MUST 从服务端加载目标商店内容；若目标 `.tshop` 不存在且调用者有权，MUST 创建空商店再打开。
- **FR-004**: 命令形状 MUST 为：`/mctp editor <personal|system> [player] [shopId]`，其中类型在前；`personal` 下可选 `<player>`（用户名或 UUID）仅供具备管理权限者代管；省略类型时默认 `personal` 的行为 MUST 有文档说明且对普通玩家安全（不得默认成 system）。
- **FR-005**: 不具备管理权限（非 OP/未达约定 permission level）的玩家 MUST NOT 传入 `system`，MUST NOT 代管他人 personal 店；MUST 能编辑并保存**自己的** personal 店。
- **FR-006**: 具备管理权限的玩家 MUST 能编辑 system 店，并 MUST 能代管任意玩家的 personal 店；失去管理权限后 MUST 立即不能再写 system/他人店，但仍可写自己的 personal 店。
- **FR-007**: `shopId` MUST 仅允许英文字母、数字、连字符、下划线；MUST NOT 含路径分隔或子目录。
- **FR-008**: 商店文件名（shopId）MUST NOT 在本 feature 提供重命名能力（与服务端路径一一对应）。
- **FR-009**: 系统 MUST 移除 `/mctp_client` 系列命令（或等价客户端旁路入口）。
- **FR-010**: 编辑器 UI MUST 移除或停用 Upload；手动「保存」为唯一持久化动作（本 feature 不做历史备份）。
- **FR-011**: 本 feature MUST NOT 实现购买、兑换或 `/mctp open`；MUST NOT 实现商店列表页的新建/删除浏览（属后续 feature），但 MUST 支持在已知 shopId 下的打开/创建空店与保存。
- **FR-012**: 用户可见文案与 README MUST 说明新数据根路径、命令与权限；MUST NOT 再引导「本地 shops + Upload」为唯一流程。

### Key Entities

- **SystemShop 文件**：既有 `.tshop` 文档；落在 system 或某玩家 personal 目录。
- **ShopScope**：`system` | `personal`，决定根子目录与权限。
- **Owner**：personal 店的所有者 UUID（目录名）；用户名仅用于解析到 UUID。
- **EditorSession**：客户端内存中的当前店与脏标记；保存成功后与服务端文件一致。

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 普通玩家可在 2 分钟内完成「打开个人店 → 上架一件 → 保存 → 重开仍在」的路径（给定合法 shopId）。
- **SC-002**: 在 10 次无权限尝试（普通玩家写 system / 代管他人）中，100% 被拒绝且服务端对应文件未被改写。
- **SC-003**: 保存成功后，运维可在实例目录 `mcstorage/mctradingpartners/...` 直接找到对应 `.tshop`，无需再查旧本地草稿或 Upload 缓存。
- **SC-004**: 文档与游戏内命令帮助不再出现「必须用 /mctp_client」或「先 Upload」作为主路径；抽查相关文案 0 处权威冲突。
- **SC-005**: OP 与普通玩家身份切换后，下一次保存/打开的权限结果与当前身份一致（无「过期 OP」写穿）。

## Assumptions

- 「管理权限」与现有配置的 permission level（及单机作弊 / 专用服 OP）一致；假 OP 边界由服务端 permission 判定，不信任客户端自称。
- 多世界共用同一 `mcstorage` 下商店为可接受结果（本实例一份数据）；不要求按 dimension/world 隔离。
- `<player>` 解析优先在线玩家，其次 UUID 字面量；离线用户名解析若平台无法解析则失败（不静默建错目录）。
- 未带 shopId 时的完整商店列表增删 UI 由后续 feature 交付；本 feature 以「带 shopId 的编辑保存」为可独立验收切片。
- `/mctp open` 购买兑换、保存历史备份均不在范围。
- 既有 `.tshop` schema、LC 上架与双价编辑能力在迁移后继续使用，仅改变存储位置与读写通道。

## Out of Scope

- 商店列表页：浏览全部商店、空店删除（offers>0 禁删）、二次确认删文件。
- `/mctp open` 及一切购买/货币兑换结算。
- 保存时多版本历史备份。
- 重命名 shopId、迁移旧 config/`server_shops` 自动搬家工具（可用文档说明手工复制）。

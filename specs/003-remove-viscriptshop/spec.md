# Feature Specification: 移除 ViScriptShop（及非必需的 LDLib2）并自研商店管线

**Feature Branch**: `003-remove-viscriptshop`

**Created**: 2026-12-05

**Status**: Draft → Clarified

**Input**: 新开 Speckit feature，移除 ViScriptShop 依赖；分析 LDLib2 是否必须并尽可能去除；去除后已有编辑/上架/浏览能力不受影响，需替代实现；暂时沿用「本地编辑商店文件 → 上传生效」；仅系统商店，不做玩家对玩家商店。

## Clarifications (2026-12-05)

| # | Topic | Decision |
|---|--------|----------|
| Q1 | 文件格式 | **`.tshop` + JSON5**（可注释）；非 NBT；见 Session |
| Q2 | 结算 | **A** — 不再使用虚拟币；**仅 LC**；铜币为最低面值货币 |
| Q3 | 服务端落库 | **B** — 上传写入服务端约定目录；启动/重载从该目录加载，便于运维拷贝 |

### Session 2026-12-05

- Q: 本地商店文件格式是否改为 JSON、不再自研 NBT 编解码，以便 `../MCShopEditor` 等游戏外工具编辑？ → A: **是 — 权威商店文件为结构化文本**；游戏内外共用同一 schema；不再以实现 VSS NBT 兼容编解码为目标。
- Q: 扩展名与旧 NBT 策略？ → A: **扩展名 `.tshop`；内容为 JSON5（允许注释）；不内置 VSS NBT 读取**（旧 `.shop` 由外部工具/脚本转换，不在本模组运行时解析）。

## Background — LDLib2 作用分析

当前代码中 LDLib2 **仅**用于：

1. `LDLib2.getAssetsDir()`：定位本地 `.shop` 根目录（与 VSS 共用 `assets/viscript_shop/shop`）。
2. `Platform.getFrozenRegistry()`：序列化/反序列化商店 NBT 时传入注册表。

**不**使用 LDLib2 的 UI、同步、配方或其它运行时能力。因此在去掉 VSS 后，LDLib2 **不是必须依赖**：可用本模组约定目录 + 原版注册表访问替代。本 feature **一并移除 LDLib2 硬依赖**。

## User Scenarios & Testing *(mandatory)*

### User Story 1 - 无 VSS/LDLib2 时仍可浏览与编辑系统店 (Priority: P1)

运营者在未安装 ViScriptShop、未安装 LDLib2 的环境中，使用现有编辑入口打开系统商店：列出本地商店文件、浏览分类与商品、添加/售卖与回收上架、保存本地文件。结算一律为 LC（铜为最小面值）；不再出现「VSS 金币」结算切换。

**Why this priority**: 去依赖后的回归基线；否则现有工作流断裂。

**Independent Test**: 干净环境仅装本模组 + JEI + CA + LC，执行浏览→上架→保存，确认文件落盘且 UI 可用。

**Acceptance Scenarios**:

1. **Given** 环境无 ViScriptShop/LDLib2，**When** 打开编辑器并加载已有系统店，**Then** 分类与商品正常显示。
2. **Given** 选中物品并上架售卖/回收，**When** 保存，**Then** 本地 **`.tshop`（JSON5）** 文件更新且重启编辑器后仍在；该文件可用游戏外工具按文档 schema 打开（可含注释）。
3. **Given** 模组元数据，**When** 加载游戏，**Then** 不要求 `viscript_shop` 或 `ldlib2` 作为硬依赖。
4. **Given** 打开编辑器，**When** 查看分类操作，**Then** 无「切换为 VSS 金币」类结算；推荐价以 LC 面值（铜起）表达。

---

### User Story 2 - 上传使系统店写入服务端目录 (Priority: P1)

运营者在本地编辑完成后点击上传；服务端将商店写入**约定目录**下的文件并热加载为系统商店，无需 ViScriptShop Upload。运维可直接备份/替换该目录中的文件。

**Why this priority**: 规格明确保留「本地编辑 → 上传生效」；无此则去 VSS 后无法上线。

**Independent Test**: 联机：改价 → 上传 → 服务端约定目录出现/更新对应文件 → 重载后仍在。

**Acceptance Scenarios**:

1. **Given** 本地有未上传更改，**When** 有权限者上传，**Then** 服务端约定目录中对应 **`.tshop`** 被写入/覆盖，且运行时目录刷新。
2. **Given** 无权限玩家，**When** 尝试上传，**Then** 被拒绝且服务端文件不变。
3. **Given** 上传成功后重启服务端，**When** 再次进入，**Then** 系统店仍从该目录加载成功。
4. **Given** 运维或 MCShopEditor 直接替换目录中某 **`.tshop`** 并触发重载，**When** 完成，**Then** 运行时反映新文件（无需再经客户端上传）。

---

### User Story 3 - 仅系统商店边界清晰 (Priority: P2)

产品与 UI/文案明确：当前仅支持由运营配置的系统商店；不提供玩家开设个人店、玩家间交易店或所有权转让。

**Why this priority**: 缩小范围，避免把玩家店模型带入替代实现。

**Independent Test**: 规格与界面无「我的商店 / 玩家店」入口；权限模型仅区分运营者与普通玩家。

**Acceptance Scenarios**:

1. **Given** 普通玩家，**When** 打开编辑相关指令，**Then** 无权限或不可用。
2. **Given** 文档/状态文案，**When** 阅读，**Then** 不再引导依赖 VSS 编辑器或 LDLib2 资源路径；说明本模组本地目录与服务端约定目录。

---

### Edge Cases

- 旧 **VSS NBT `.shop`**：模组运行时 **不读取**；需先由外部转换为 `.tshop`。
- 旧逻辑中的 `currency` / 虚拟币价：schema 仅表达 LC；外部工具导出时不得再写 VSS◎ 结算。
- 上传时服务端已有同 id：默认覆盖 `.tshop` 并热加载。
- 损坏或非法 JSON5：跳过并报告，不影响其它店。
- 文件中的注释：加载时忽略；模组保存时 **不要求** 保留原注释（允许重写为规范 JSON5/无注释子集，见 Assumptions）。

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: 模组 MUST NOT 将 ViScriptShop 列为硬依赖；启动与编辑流程在无该模组时 MUST 可用。
- **FR-002**: 模组 MUST NOT 将 LDLib2 列为硬依赖。
- **FR-003**: 系统 MUST 提供自有商店领域模型（店 / 分类 / 商品条目），替代对 VSS 类型的编译依赖，并支撑现有浏览、双价上架、售/收标记、右键移除等已交付能力。
- **FR-004**: 系统 MUST 在本模组约定的本地根目录列出、加载、保存系统商店文件，保留「先本地编辑再上传」。
- **FR-005**: 系统 MUST 提供不依赖 VSS 的上传通道：将商店写入**服务端约定目录**并热加载；仅授权运营者可上传。
- **FR-006**: 系统 MUST 仅支持系统商店；MUST NOT 实现玩家个人商店或玩家间商店所有权。
- **FR-007**: 去除依赖后，既有编辑器用户旅程 MUST 保持可用（结算改为纯 LC，允许去掉 VSS 结算切换控件）。
- **FR-008**: 商店权威文件扩展名 MUST 为 **`.tshop`**；内容 MUST 为 **JSON5**（允许注释与 JSON5 宽松语法中本项目文档列出的子集）；本地与服务端 MUST 使用同一 schema；MUST 提供可供游戏外工具（含 `MCShopEditor`）使用的 schema/字段文档；MUST NOT 在运行时解析 VSS NBT `.shop`。
- **FR-009**: 结算 MUST **仅使用 Lightman's Currency**；MUST NOT 保留 VSS◎/自研虚拟币；**铜币为最低面值**；内部定价单位映射到以铜为基准的 LC 价值。
- **FR-010**: 服务端 MUST 从约定目录加载系统店 `.tshop`；上传与运维/外部工具替换文件后 MUST 支持重载；目录路径 MUST 可配置并写进文档。
- **FR-011**: JEI、Complexity Analyzer、Lightman's Currency 的硬依赖保持不变。
- **FR-012**: 用户可见文案 MUST 说明本模组本地/服务端商店目录、`.tshop`/JSON5 与 schema 位置，MUST NOT 再要求 VSS 编辑器或 ldlib2 路径作为唯一说明。
- **FR-013**: 服务端 MUST 提供重载系统店目录的运营手段（指令或上传后自动重载）。
- **FR-014**: `.tshop` schema MUST 能表达系统店、分类、售卖/回收报价与 LC 支付档，使模组内编辑器与外部编辑器在合法文件上可互操作（注释保留策略见 Assumptions）。

### Key Entities

- **SystemShop**: 运营维护的商店；稳定 id；非玩家所有。
- **ShopCategory**: 分类；结算固定为 LC（无 VSS currency 类型）。
- **ShopOffer**: 售卖或回收报价（BUY/SELL）；支付为 LC 物品档位。
- **LocalShopDocument**: 客户端/运营机本地可编辑的 **`.tshop`（JSON5）** 文件。
- **ServerShopFile**: 服务端约定目录中的权威 **`.tshop`** 文件。
- **ShopTshopSchema**: 文档化的 JSON5/JSON 结构（版本字段可选），供本模组与 MCShopEditor 对齐。

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 在不含 ViScriptShop 与 LDLib2 的测试包中，运营者可在 10 分钟内完成「打开系统店 → 上架一物 → 保存 → 上传」。
- **SC-002**: 去依赖后，浏览、双价上架、移除、确认框、分类推荐等回归清单通过率 100%（功能等价；结算仅 LC）。
- **SC-003**: 模组依赖清单中不再出现 ViScriptShop 与 LDLib2。
- **SC-004**: 无权限用户无法覆盖服务端约定目录中的系统店文件（测试拒绝率 100%）。
- **SC-005**: 运营者可用文档中带注释的 `.tshop` 样例，在游戏外编辑后放入本地或服务端目录，并在游戏内成功加载（互操作验收）。
- **SC-006**: 运维可在不打开游戏客户端的情况下，通过替换服务端目录 `.tshop` + 重载使系统店更新生效。

## Assumptions

- 「已有功能」指 001/002 编辑器侧能力；玩家购买 UI / 兑换页另开 feature。
- 内部「buy_vss」等命名可逐步改为「price units / copper-value」，对外以 LC 铜为最小面值。
- Upload 权限：权限等级 ≥2（或与现网一致），不向普通玩家开放。
- 客户端本地根目录默认独立于旧 LDLib2 路径。
- MCShopEditor 将改为读写 `.tshop` / JSON5（适配可并行；本模组先落地 schema + 读写）。
- **注释保留**：模组 **加载** 时必须接受带注释的 JSON5；**保存** 时允许写出无注释的规范 JSON 文本（仍使用 `.tshop` 扩展名），不保证往返保留人工注释——人工注释以外部编辑器维护为主。
- JSON5 支持范围：至少注释 + 标准 JSON 数据模型；尾随逗号等若实现成本低可支持，并在 schema 文档中写明。

## Out of Scope

- 玩家对玩家商店、所有权、店税。
- VSS 购物车、阶段锁、促销引擎。
- 玩家购买 UI、钱包结算、货币兑换页（后续 feature）。
- 与 ViScriptShop 运行时双写；游戏内 NBT `.shop` 读取或转换。
- 在本 feature 内完整重写 MCShopEditor（仅要求 schema 可被其消费）。

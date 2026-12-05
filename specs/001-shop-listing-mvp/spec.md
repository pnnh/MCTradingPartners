# 功能规格：本地 `.shop` 上架与价格推荐 MVP

**Feature Branch**: `001-shop-listing-mvp`  
**Created**: 2026-12-05  
**Updated**: 2026-12-05（按已实现代码回填 Speckit 文档）  
**Status**: Implemented (docs synced)  
**Input**: 本地 ViScriptShop `.shop` 编辑 + JEI 搜索 + Complexity Analyzer 定价 + Lightman's Currency 以物换物

> 说明：本规格曾落后于实现。本文档与同目录 `plan.md` / `data-model.md` / `contracts/` / `tasks.md` 以**当前代码**为准做追溯对齐，供后续 Speckit 变更以规格先行。

## User Scenarios & Testing

### User Story 1 - 浏览商店并上架商品（Priority: P1）

作为整合包管理员（作弊 / OP），我打开助手后先看到当前 `.shop` 的分类与商品列表；点击添加进入上架页，搜索物品、接受 CA 定价与标签分类建议，上架后返回浏览页保存并上传，使在线商店与 VSS「编辑→上传」流程一致。

**Why this priority**: MVP 核心价值。

**Independent Test**: `runClient` 安装 VSS + JEI + CA + LC；在 `ldlib2/assets/viscript_shop/shop/` 准备 `.shop`；`/mctp editor` → 浏览 → 添加 → 上架一件原版物品 → 返回 → Save → Upload；用 VSS 命令打开商店核对。

**Acceptance Scenarios**:

1. **Given** 本地已有 `.shop`，**When** 执行 `/mctp editor`，**Then** 打开浏览页并显示分类与商品；右上角「添加」进入上架页。
2. **Given** 目标分类名尚不存在，**When** Suggest，**Then** 推荐 LC 以物换物（高面值优先至多 2 档）；List 创建 `item_for_item` 分类。
3. **Given** 已存在 `currency` 分类，**When** Suggest/List 写入该分类，**Then** 仅写 VSS `money`，A/B 为空。
4. **Given** 浏览页存在未保存改动，**When** Save 再 Upload（owners），**Then** 走 ViScriptShop 上传管线并 reload。

### User Story 2 - 下架商品（Priority: P1）

作为管理员，我从本地 `.shop` 移除某物品的 BUY 报价并保存（不限结算类型）。

**Independent Test**: 上架 → 下架 → Save，确认该 registry id 的 BUY merchant 已移除。

**Acceptance Scenarios**:

1. **Given** 物品已上架（currency 或 item_for_item），**When** Unlist 并 Save，**Then** 该物品不再有 BUY merchant。

### User Story 3 - 标签驱动分类建议（Priority: P2）

建议分类来自物品标签规则；缺失分类默认建成以物换物（LC）。

**Independent Test**: 对带食物标签物品 Suggest → 落入「食物」或规则命中名；List 时若分类不存在则创建。

**Acceptance Scenarios**:

1. **Given** `shop_categories.json` 规则，**When** 物品匹配某 tag 规则，**Then** 使用第一条命中的分类名。
2. **Given** 无匹配规则，**When** Suggest，**Then** 回退分类名为 `杂项`。

### User Story 4 - 分类结算类型切换与货币兑换（Priority: P1）

同一分类仅一种结算；空分类可在 VSS 金币与 LC 以物换物间切换；打开商店时确保「货币兑换」分类存在并可播种 LC 阶梯。

**Acceptance Scenarios**:

1. **Given** 分类无 merchant，**When** 切换结算类型，**Then** `shopType` 更新。
2. **Given** 分类仍有 merchant，**When** 尝试切换，**Then** 拒绝并提示先清空。
3. **Given** 商店缺少或空的「货币兑换」，**When** 加载或点击货币兑换按钮，**Then** 创建 `item_for_item` 分类并在空时播种 LC 兑换行（已有内容不覆盖）。

### User Story 5 - 中英界面与可观测反馈（Priority: P2）

界面与聊天提示跟随游戏语言（`en_us` / `zh_cn`，缺省英文）；List/Save 等操作有聊天 `[MCTP]` 反馈与日志。

**Acceptance Scenarios**:

1. **Given** 游戏语言为中文，**When** 打开 UI，**Then** 按钮/状态为中文键翻译。
2. **Given** 上架成功，**When** List，**Then** 聊天出现 Listed/Updated 类提示，且日志含 `Listed item`。

### Edge Cases

- CA 未就绪 / 无效分数：允许手填价格，不虚构分数。
- JEI 运行时缺失：回退原版注册表搜索，仍支持 `@mod` / `#tag` / 文本。
- 同物品重复 List：更新已有 BUY，不新增第二行。
- 无 owners：Upload 被 VSS 拒绝；本地 Save 仍可成功。
- 空商店目录：状态提示，不崩溃。
- `buy_vss < 10` 且目标为以物换物：抬到 1 铜币后允许上架。
- 上架页结果列表与底栏按钮同 X：按钮点击优先，结果带截止在动作栏之上（防误选导致「价格跳变」）。
- 同名分类已存在但 `shopType` 与目标不符：拒绝上架并提示类型冲突。
- VSS 编辑器已打开同一文件：Save 后需关闭重开才能看到磁盘内容。

## Requirements

### Functional Requirements

- **FR-001**: 运行时硬依赖 ViScriptShop、LDLib2、JEI（客户端）、Complexity Analyzer、Lightman's Currency，版本范围为 `[x.y.0, x+1.0.0)` 风格（以各模组当前主版本为准）。
- **FR-002**: 在 `LDLib2.getAssetsDir()/viscript_shop/shop/` 读写与 VSS schema v7 兼容的 gzip NBT `.shop`。
- **FR-003**: 不得直接改 VSS SavedData；Upload 必须走 `ShopEditorUploads.uploadShopToServer`。
- **FR-004**: 上架必须遵循目标分类 `shopType`：`currency` → `money`；`item_for_item` → LC A/B（≤2 档）。
- **FR-005**: 定价 `buy_vss = max(min_vss, floor(score * scale))`（默认 scale=10、min=1）；以物换物高面值优先打包，不足 10 VSS 抬到 1 铜。
- **FR-006**: 分类建议由 `data/mctradingpartners/shop_categories.json` 有序 tag 规则驱动。
- **FR-007**: `/mctp editor [shop]` 与 `/mctp_client editor` 打开**浏览页**；「添加」打开上架页。
- **FR-008**: 相同 registry id 再次 List 必须更新而非重复 BUY。
- **FR-009**: 仅当分类 merchant 为空时允许切换结算类型。
- **FR-010**: 必须确保「货币兑换」`item_for_item` 分类；为空时播种 LC 阶梯兑换。
- **FR-011**: UI 字符串提供 `en_us` + `zh_cn`，缺 key 回退英文。
- **FR-012**: 浏览页展示分类（名称+结算徽标+数量）与商品（图标、名称、支付摘要）；上架页搜索结果展示图标、本地化名、registry id。
- **FR-013**: 浏览与上架共享内存会话（dirty）；Save/Upload/Reload 在浏览页；List/Unlist 仅改内存。
- **FR-014**: 客户端 UI 点击处理必须优先 widgets，结果列表命中带不得覆盖底栏按钮。
- **FR-015**: 本轮仅支持 BUY；不要求 SELL 行、pricing_rules 全量移植或浏览页内联改价。
- **FR-016**: 底栏动作按钮必须按可用宽度等分/分行布局，不得因分辨率或 GUI 缩放互相重叠。
- **FR-017**: 操作状态/错误必须在编辑器前景状态条显示；编辑器打开期间不得依赖聊天栏作为唯一反馈通道。

### Key Entities

见 [data-model.md](./data-model.md)。

## Success Criteria

- **SC-001**: `./gradlew test`（含 PricingService / PaymentPacker / ListingHitTest / CategoryTypeGuard）通过。
- **SC-002**: `runClient` 可同时加载 JEI、CA、VSS、LC 与本模组。
- **SC-003**: 管理员可不打开 VSS `ShopEditor`，仅用本助手完成至少一次 List/Unlist/Save/Upload。
- **SC-004**: 对同一 oak 搜索结果点击 List 时，不得因误选其他行而改变建议价（点击优先级回归）。

# Research: 007 系统商店供货与交易

**Date**: 2026-12-06

## D1 — 供货策略枚举

- **Decision**: 售卖 `supply` 取值为 `unlimited` | `static` | `timed` | `physical`。回收 `quotaMode` 取值为 `static` | `timed`（禁止 `unlimited`）。
- **Rationale**: 规格四种售卖、两种回收。固定静态与时间补货购买时都减当前数；无限不减；实物减堆叠。
- **Alternatives considered**: 用布尔组合（isUnlimited + restockDays）。交叉状态多，保存校验更难。

## D2 — 游戏日来源与懒结算

- **Decision**: 使用主世界（overworld）的日数。打开系统店或对该店交易时，在店文件锁内：读取上次结算日 → 按经过的日数补 `timed` 字段到上限 → 写回上次结算日 → 再处理本笔交易。不跑全服定时任务。
- **Rationale**: 规格明确主世界游戏日、懒结算、无后台扫描。
- **Alternatives considered**: 现实时间；按玩家所在维度日数。会与「主世界」约定冲突，且跨维度不一致。

日数接口以 NeoForge 1.21.1 服务端 API 为准（实现时读取 overworld `dayTime` / 等价日计数）。补货公式：`current = min(cap, current + daysElapsed * perDay)`；若规格未要求每日增量而是「按日回满」，则采用 **经过至少 1 日则补到上限** 的简化：`if daysElapsed > 0 then current = cap`。本方案选择 **按日增量且封顶**，`perDay` 默认等于上限（即一天回满），OP 可把 `perDay` 设为更小。若文档未单独暴露 `perDay`，默认 `perDay = cap`（一天回满到上限）。

## D3 — 收银台上限

- **Decision**: 字段 `cashierCapCopper`，默认与硬顶均为 `5120L * 100_000L = 512_000_000L`。OP 可设 `1…硬顶`。售卖成交前：`cashier + revenue > cap` → 拒绝。`cashier + revenue == cap` → 允许。存入同理。
- **Rationale**: 修订 5 拍板。
- **Alternatives considered**: 吞掉超出部分。规格禁止。个人店无上限：系统路径单独分支。

## D4 — 实物切换守卫

- **Decision**: 保存时若目标策略不是 `physical` 且该售卖行 `stacks` 非空 → 拒绝并提示先取走实物。
- **Rationale**: 规格要求。防止虚空模式仍挂着实物或丢失组件。
- **Alternatives considered**: 自动清空实物。会悄悄销毁 OP 物品。

## D5 — 与 006 合并保存

- **Decision**: 系统店编辑保存可写策略、上限、价格、额度；仍不得用客户端快照覆盖当前 `cashierCopper`、`received`、实物 `stacks`（与 006 `ShopLedgerMerge` 同思路）。策略与 cap 由服务端校验后写入。
- **Rationale**: 交易与编辑并发时避免丢账本。
- **Alternatives considered**: 系统店允许整文件覆盖。会丢刚成交的货款。

## D6 — 本 feature 不做什么

- **Decision**: 不做货币兑换页；不改个人店 640 / 无上限 / 无虚空时间策略；不引入 Curios 硬依赖。
- **Rationale**: 拆分表 008 与 006 边界。

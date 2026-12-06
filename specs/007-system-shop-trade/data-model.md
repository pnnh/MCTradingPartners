# Data Model: 007 系统商店供货与交易

权威文件：`mcstorage/mctradingpartners/system/<shopId>.tshop`。个人店路径与 006 不变。

## ShopDocument（系统店）

| 字段 | 规则 |
|------|------|
| `schemaVersion` | ≥ 2 |
| `id` / `displayName` / `categories` | 与既有 schema 相同 |
| `cashierCopper` | 64 位非负。成交与存取改动 |
| `cashierCapCopper` | 1…`512_000_000`。缺省 = 硬顶 |
| `received` | 已回收真实堆叠。每种物品 id 件数合计 ≤ **25600** |
| `restockDay` | 上次懒结算使用的主世界游戏日（整店或可按行；实现选整店一字段即可） |

硬顶常量：`SYSTEM_CASHIER_HARD_CAP = 5120 × 100_000 = 512_000_000` 铜。

## 售卖行（系统店）

同一物品 id 一行。

| 字段 | 规则 |
|------|------|
| `item` / `priceUnits` / `pay` / `category` | 与 006 相同价格约束 |
| `supply` | `unlimited` \| `static` \| `timed` \| `physical` |
| `stock` | 当前可买件数。`unlimited` 时展示无限，成交不减；`static`/`timed` 成交减；`physical` 时以 `stacks` 件数为准 |
| `stockCap` | `timed` 时的上限；`static` 可作初始/编辑上限参考 |
| `restockPerDay` | `timed` 每日增量，缺省 = `stockCap`（一天回满） |
| `stacks` | 仅 `physical`；出货取真实堆。非 physical 时必须为空 |

切换：目标不是 `physical` 且 `stacks` 非空 → 拒绝保存。

## 回收行（系统店）

| 字段 | 规则 |
|------|------|
| `item` / `priceUnits` / `autoList` | 与 006 相同；回收价 ≤ 售价 |
| `quotaMode` | `static` \| `timed`（禁止无限） |
| `quota` | 当前可收件数；成交减少 |
| `quotaCap` | `timed` 上限 |
| `restockPerDay` | `timed` 每日增量，缺省 = `quotaCap` |

## 懒结算（整店锁内，打开或交易前）

1. 读取主世界当前游戏日 `day`。
2. `elapsed = max(0, day - restockDay)`。
3. 对每个 `timed` 售卖：`stock = min(stockCap, stock + elapsed * restockPerDay)`。
4. 对每个 `timed` 回收：`quota = min(quotaCap, quota + elapsed * restockPerDay)`。
5. `restockDay = day`。
6. 再校验并执行本笔买卖。

`elapsed == 0` 时步骤 3–4 为无操作。

## 交易

**购买**：懒结算 → 可买数量够（非 unlimited）→ 单价合法 → `cashier + revenue ≤ cap` → 买家付得起 → 扣款 → 出货（unlimited/static/timed 虚空创建或 physical 取堆）→ `cashier += revenue` → 减 stock（非 unlimited）。

**回收**：懒结算 → 有报价且额度够 → 价约束 → 收银台够 → 已回收 + 数量 ≤ 25600 或可自动上架 → 扣玩家物品 → 付钱 → 减额度 → 入已回收或并入 physical 售卖行。

**存入**：权限 → `cashier + amount ≤ cap` → 扣玩家钱 → 加收银台。

**提取钱/已回收**：权限校验；个人店权限规则不变。

## 不变量

- 系统 `cashierCopper` ≤ `cashierCapCopper` ≤ 硬顶。
- 系统已回收按物品 id ≤ 25600；个人仍 ≤ 640。
- 回收无 `unlimited`。
- 非 physical 售卖行无实物堆。
- 失败交易不改变玩家与账本。
- 个人店路径不得获得本 feature 的虚空/时间/上限语义。

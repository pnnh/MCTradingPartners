# Data Model: 008 货币兑换

本 feature **不增加** 商店文件字段，也不持久化兑换状态。下列为运行时概念。

## AvailableMoney（可用货币）

| 字段 | 规则 |
|------|------|
| `copper` | 玩家背包 + 已装备钱包（经 LC MoneyAPI，含 Curios）的铜价值总和；不含银行 |
| `breakdown` | 可选展示：按 `PaymentPacker.packExact(copper)` 得到的面值数量列表 |

`copper == 0` 时禁止提交兑换。

## ExchangeTarget（目标组合）

| 字段 | 规则 |
|------|------|
| `mode` | `HIGH_FIRST`（默认）或 `EXPLICIT` |
| `coins` | `EXPLICIT` 时：硬币物品 id → 数量（≥ 0）；id 必须属于 `DenominationLadder.LC_ITEMS` |
| `targetCopper` | `Σ(count × denomination)`；必须等于当前 `AvailableMoney.copper` |

`HIGH_FIRST`：服务端用 `PaymentPacker.packExact(available)` 生成 `coins`，其总价值恒等于 `available`（阶梯以铜=1，无截断）。

## ExchangeRequest（一次兑换请求）

| 字段 | 规则 |
|------|------|
| `player` | 生存 `ServerPlayer` |
| `target` | 见上 |
| 结果 | 成功：玩家可用铜价值与兑换前相同，面值分布接近目标；失败：物品与货币与兑换前一致 |

## 不变量

- 成功兑换前后 `AvailableMoney.copper` 相等。
- 失败兑换不改变玩家物品、钱包、银行、任何 `.tshop`。
- 兑换路径不打开商店文件锁、不调用商店存取。
- 发放放不下的硬币掉在玩家脚下，价值不丢。

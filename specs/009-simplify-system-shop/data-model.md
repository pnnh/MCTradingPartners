# Data Model: 009 系统店简化

权威文件仍是 `mcstorage/mctradingpartners/system/<shopId>.tshop`。个人店路径与 006 不变。

## 售卖行（系统店）

| 字段 | 规则 |
|------|------|
| `supply` | `unlimited` \| `static` \| `timed`。禁止 `physical` |
| `stock` | `static` / `timed` 的当前可买件数。`unlimited` 成交不减 |
| `stockCap` / `restockPerDay` | 仅 `timed` 需要上限 ≥ 1 |
| `stacks` | 系统店必须为空 |

缺省或读到 `physical` 的系统店售卖，在迁移中改为 `static`，`stock` 保持原值。

## 回收行（系统店）

| 字段 | 规则 |
|------|------|
| `quotaMode` | `static` \| `timed` \| `unlimited` |
| `quota` | `static` / `timed` 的当前可收件数；`unlimited` 不减 |
| `quotaCap` / `restockPerDay` | 仅 `timed` |
| `autoList` | 系统店忽略。迁移时清为 false |

个人店回收不得为 `unlimited`。

## 已回收与收银台

| 字段 | 系统店 |
|------|--------|
| `received` | 迁移后为空。回收成交不再追加 |
| `cashierCopper` | 购买增加，回收减少。不得为负，不得大于 `cashierCapCopper` |
| `cashierCapCopper` | 仍是 1…512,000,000，默认硬顶 |

## 备份

`system/<shopId>.tshop.back` 是迁移前的原始字节。不参与列表、不参与交易。

## 迁移条件

系统店满足任一条件即迁移：存在 `received` 元素；任一售卖 `supply == physical` 或 `stacks` 非空；任一回收 `autoList == true`。

顺序：若 `.tshop.back` 不存在则复制原文件；复制成功后改内存并写回 `.tshop`。复制失败则中止，不写回。

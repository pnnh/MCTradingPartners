# Contract: 008 兑换

## 打开兑换

- 来源：`/mctp exchange`，或个人/系统店 `ShopTradeScreen` 的「兑换」按钮。
- 服务端校验生存模式后，向客户端打开兑换屏并附带：
  - `availableCopper`（长整型）
  - 可选：高面值优先拆分列表（物品 id + 数量），仅供展示
- 不附带商店文档、收银台或库存。

## 确认兑换

客户端 → 服务端 payload：

| 字段 | 含义 |
|------|------|
| `highFirst` | `true`：忽略显式列表，服务端 `packExact(available)` |
| `coins` | `highFirst=false` 时的 id→数量映射 |

服务端：

1. 非生存 → 拒绝。
2. 读取最新 `availableCopper`；为 0 → 拒绝。
3. 解析目标总铜价值；与 `availableCopper` 不等、含未知面值或负数 → 拒绝，不改物品。
4. `LcMoney.extract(player, availableCopper)`；失败 → 拒绝（若部分扣款已发生须补回）。
5. 按目标发放硬币（`insertOrDrop` / 等价）；放不下则掉落脚下。
6. 成功响应可刷新界面上的可用价值；失败回传错误文案。

## 禁止

- 读写 `.tshop`、改收银台/库存/已回收。
- 银行存取。
- 手续费或汇率表。
- 在兑换屏内发起买卖或编辑。

# Data Model: 003 系统商店（无 VSS）

## SystemShop

| 字段 | 说明 |
|------|------|
| id | 相对路径 id（无 `.shop` 后缀） |
| displayName | 可选显示名 |
| categories | `ShopCategory` 列表 |

## ShopCategory

| 字段 | 说明 |
|------|------|
| id / name | 分类标识与显示名 |
| settlement | **固定 LC**（模型可省略枚举，或仅保留 `LC`） |
| icon | 物品图标 |
| offers | `ShopOffer` 列表 |

**迁移**: 旧 `ShopType.CURRENCY` → 加载为 LC；其下 offer 的纯 `money` 价在首次保存前转为 LC 档位。

## ShopOffer

| 字段 | 说明 |
|------|------|
| id | UUID |
| tradeSide | SELL_TO_PLAYER（原 BUY）/ BUYBACK（原 SELL） |
| resultItem | 商品 ×1 |
| priceUnits | 内部铜基准价值 |
| payA / payB | LC 物品栈（≤2 档，高面值优先打包） |
| stock | 库存（编辑器写入；运行时购买另议） |

## Paths

| 角色 | 默认 | 配置键（示意） |
|------|------|----------------|
| 本地编辑根 | `config/mctradingpartners/shops` | `shops.local_root` |
| 服务端权威根 | `config/mctradingpartners/server_shops` 或世界旁约定路径 | `shops.server_root` |

文件名：`{id}.tshop`（JSON5；id 可含 `/` 时映射为子目录）。

## 不变量

- 无虚拟币余额字段；支付只通过 LC 物品（及后续 MoneyAPI）。
- 系统店无 owner 玩家 UUID。
- 上传覆盖同 id 文件。

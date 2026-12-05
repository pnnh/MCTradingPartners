# `.tshop` JSON5 schema（供 MCShopEditor / 外部工具）

扩展名：`.tshop`。内容为 JSON5 子集：允许 `//` 与 `/* */` 注释、对象/数组尾逗号。模组**加载**时剥离注释；**保存**写出规范 JSON（仍用 `.tshop` 扩展名）。

## 根对象

| 字段 | 类型 | 说明 |
|------|------|------|
| `schemaVersion` | int | 当前为 `1` |
| `id` | string | 相对路径 id（无扩展名；可用 `/` 表示子目录） |
| `displayName` | string | 显示名（可空，回退为 id） |
| `categories` | array | `ShopCategory` |

## ShopCategory

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | string | UUID 或稳定 id |
| `name` | string | 分类显示名 |
| `icon` | string | 物品 registry id |
| `offers` | array | `ShopOffer` |

结算固定为 LC（无 `shopType` / 虚拟币字段）。

## ShopOffer

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | string | UUID |
| `side` | string | `sell`（售卖给玩家）或 `buyback`（回收） |
| `item` | string | 商品 registry id |
| `count` | int | 商品数量（编辑器默认 1） |
| `priceUnits` | int | 铜基准内部价值 |
| `pay` | array | LC 支付栈，≤2 档：`{ "item", "count" }` |
| `stock` | int | 库存；`-1` 表示无限 |

## 样例

见同目录 [`example.tshop`](./example.tshop)。

## 非目标

- 不解析 ViScriptShop NBT `.shop`。
- 无玩家店 owner 字段。

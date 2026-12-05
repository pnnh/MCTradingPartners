# Data Model: 001-shop-listing-mvp

## 外部模型（ViScriptShop）

### ShopInfo

- 根商店对象；含 `name`、`categoryInfos[]`、促销/锁定等字段（本模组主要读写分类与 merchant）。

### CategoryInfo

| 字段 | 含义 |
|------|------|
| `id` | UUID 字符串 |
| `name` | 分类显示名（`.shop` 内可中文；「货币兑换」名固定） |
| `shopType` | `CURRENCY` \| `ITEM_FOR_ITEM` |
| `iconType` / `iconItem` | 分类图标 |
| `merchants[]` | 报价列表 |

**不变量**：同一分类内所有 merchant 的支付形态必须匹配 `shopType`（currency 可空 A/B；item_for_item 的 A/B 不可皆空于 Upload）。

### MerchantInfo（本 MVP 仅 BUY）

| 字段 | currency | item_for_item |
|------|----------|---------------|
| `tradeType` | BUY | BUY |
| `itemResult` | 售出物 ×1 | 售出物（兑换行可为币） |
| `money` | buy_vss | 0（商品上架） |
| `itemA` / `itemB` | 空 | 至多两档 LC 堆叠 |
| `stock` | 配置默认（99999） | 商品默认；兑换行 -1 |
| `id` | UUID | UUID |

## 本模组实体

### ShopHandle

- `relativeId`：相对 shop 根的 id（无 `.shop` 后缀）
- `file`：绝对路径

### ShopSnapshot

- `categories` / `merchants` / `fileBytes` / `lastModifiedMillis` — 日志与状态展示

### ShopEditorSession（客户端内存）

- 当前 `ShopHandle` + `ShopInfo`
- `dirty`：内存相对磁盘是否有未保存变更
- `selectedCategoryIndex`
- 商店列表缓存与切换

### CostResult（ComplexityBridge）

- `ready` / `valid` / `score` / `error`

### Denomination / PackedPayment

- Ladder：`vss_gold(1)` + LC copper…netherite（10…1e6）
- `PackedPayment`：`tiers[≤2]`、`truncatedVss`、`bumpedToMinCopper`

### SuggestedPayment

- 按目标 `shopType` 生成的 Suggest 结果 + i18n 摘要键

### TagCategoryRules.Suggestion

- `categoryName` + `iconItemId`；规则来自 datapack JSON

### OpenEditorPayload

- 服务端命令 → 客户端打开浏览页的网络载荷（`shopId` 字符串）

## 状态转换

```text
磁盘 .shop
  --load--> ShopInfo (memory, dirty?=exchange seed)
  --list/unlist/toggle/clear--> dirty=true
  --save--> 磁盘 .shop, dirty=false
  --upload--> VSS 服务端文件 (+ optional reload)
```

分类结算切换：

```text
merchants.isEmpty() ? setShopType : reject
```

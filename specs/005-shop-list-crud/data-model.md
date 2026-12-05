# Data Model: 005 商店列表

## ShopListContext

| 字段 | 说明 |
|------|------|
| scope | `personal` \| `system` |
| ownerUuid | personal 必填；system 空 |

## ShopListEntry

| 字段 | 说明 |
|------|------|
| shopId | 合法 id |
| offerCount | 全部分类 offers 之和 |
| deletable | `offerCount == 0` |

## 删除规则

```text
canDelete(shop) <=> sum(category.offers.size) == 0
```

## 与 004 关系

列表不改变 SystemShop schema；创建 = `ServerShopStore.loadOrCreate` 空店；删除 = 删除权威路径文件后刷新列表。

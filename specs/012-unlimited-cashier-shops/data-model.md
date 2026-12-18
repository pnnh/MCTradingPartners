# Data Model: 012

## SystemShop

保留：`schemaVersion`、`id`、`displayName`、`cashierCopper`、`cashierCapCopper`、`categories`。  
删除：`restockDay`。

## ShopOffer

保留：`id`、`side`、`itemId`、`count`、`priceUnits`、`pay`。  
删除：`supply`、`stock`、`stockCap`、`quota`、`quotaMode`、`quotaCap`、`restockPerDay`。

## 删除的类型/能力

`SupplyMode`、`QuotaMode`、按日补货、`ShopOfferFieldPlan`（若仅服务库存 UI）、列表 CRUD、空店才删的限制（改为确认后任意删）。

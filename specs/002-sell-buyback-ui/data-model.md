# Data Model: 002-sell-buyback-ui

## Merchant 角色

| 角色 | tradeType | 玩家行为 | 支付字段 |
|------|-----------|----------|----------|
| 售卖 | BUY | 付钱/币 → 拿走 itemResult | currency: money；LC: A/B 为玩家付出 |
| 回收 | SELL | 交出 itemResult → 拿回钱/币 | currency: money；LC: A/B 为店铺付给玩家 |

同一 `CategoryInfo` 可同时含同一 `itemResult` 的 BUY 与 SELL（不同 merchant id）。

## 价格

| 字段 | 含义 |
|------|------|
| buy_vss | 售卖价（玩家买） |
| sell_vss | 回收价 = floor(buy_vss × (1 − sell_fee)) |
| sell_fee | 默认 0.20 |

LC 两侧各自对对应 VSS 做 `packBarter`（高面值优先，&lt;10→1铜）。

## CategoryCombo 候选项

- 来源：当前商店 `categoryInfos[].name` ∪ 标签规则表中的 category 名  
- 过滤：子串匹配（忽略大小写）  
- 展示：最多 30 条可选；若还有更多，追加不可选提示行  

## Browse 行视图

- 结果物图标 + 名称 + 「售」|「收」标记 + 支付图标/VSS  
- 右键 → 移除该 merchant（按 id）

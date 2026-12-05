# Contract: 售卖 / 回收上架与浏览移除

## Merchant 写入

### 上架售卖 (BUY)

- `tradeType` = buy  
- `itemResult` = 选中物品 ×1  
- currency: `money` = 售卖 VSS；A/B 空  
- item_for_item: `money` = 0；A/B = pack(售卖 VSS)  

### 上架回收 (SELL)

- `tradeType` = sell  
- `itemResult` = 选中物品 ×1  
- currency: `money` = 回收 VSS；A/B 空  
- item_for_item: `money` = 0；A/B = pack(回收 VSS)（高面值优先；不足 10→1 铜）  

### 更新键

- 同一分类内按 `(itemResult registry id, tradeType)` 查找；命中则更新价格/支付，否则新建。

## UI

| 控件 | 行为 |
|------|------|
| 分类 Combo | 搜索/下拉/手输；≤30 可选 + 可选的「更多」提示行 |
| 售卖价 / 回收价 | VSS 数字；tooltip；旁侧 LC 图标 |
| 上架售卖 / 上架回收 / 返回 | 底栏等分；无下架 |
| 浏览右键 | 菜单「移除」→ 按 merchant id 删除 |

## 配置

- `mctradingpartners-common.toml` → `pricing.sell_fee`（0..1，默认 0.20）

## 与 001 的关系

- Save / Upload / Reload / 分类结算切换仍走浏览页（001）。本契约只扩展上架侧 BUY/SELL 与浏览移除。

## 验证假设（非契约硬保证）

- VSS 运行时：SELL 时玩家交付 itemResult，获得 money 或 A/B。实机不符则修订本契约。

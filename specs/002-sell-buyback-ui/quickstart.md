# Quickstart — 002 售卖 / 回收

1. `gradlew.bat test` / `runClient`  
2. `/mctp editor` → 添加  
3. 搜索物品 → 推荐：确认售价与约 8 折回收价、LC 图标  
4. 「上架售卖」→ 返回浏览应见「售」行  
5. 再进入添加同一物品 → 「上架回收」→ 浏览见「收」行  
6. 右键某一行 → 移除 → 保存  
7. 实机打开 VSS 商店验证：玩家买入与卖出（回收）支付是否符合预期  

分类框：输入过滤；超过 30 匹配时应出现不可选提示行。

## 手工验证备注（T018）

- 返回浏览后未保存的上架仍在内存（dirty）；勿点「重载」除非要丢弃。  
- 上架页底栏优先于结果列表命中（与 001 List 点击修复一致）。  
- **VSS SELL 语义**：当前写入假设为「玩家交付 `itemResult`，获得 `money` 或 A/B」；若实机相反，修订 [contracts/listing-sell-buyback.md](./contracts/listing-sell-buyback.md) 后再改打包方向。  
- 配置项：`pricing.sell_fee` 默认 `0.20`（见 `mctradingpartners-common.toml`）。

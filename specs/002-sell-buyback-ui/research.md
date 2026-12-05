# Research: 002-sell-buyback-ui

## Decisions

### D1 — 回收价公式

- **Decision**: `sell_vss = floor(buy_vss * (1 - sell_fee))`，默认 `sell_fee=0.20`（8 折），可配置。
- **Rationale**: 对齐 MCShopEditor `default_pricing.toml`。
- **Alternatives**: 固定 0.8 写死（拒绝，留配置更稳）。

### D2 — 回收 LC 打包高面值优先

- **Decision**: 与售卖相同 `packHighFirst`；不足 10 → 1 铜。
- **Rationale**: 用户明确要求；不采用 MCShopEditor 的 `sell_prefer_low`。

### D3 — SELL 写入策略

- **Decision**: 同分类独立 `TradeType.SELL` merchant；`itemResult`=商品；currency→`money`；item_for_item→A/B 为付给玩家的 LC。
- **Rationale**: VSS 枚举支持 SELL；先实现后实机验证语义。
- **Risk**: 若 VSS 对 SELL 的 A/B 含义不同，再开修正任务。

### D4 — BUY/SELL 并存与独立上架

- **Decision**: 查找/更新按 `(item, tradeType)`；允许无 BUY 时仅有 SELL。
- **Rationale**: 用户确认的默认。

### D5 — 分类 Combo

- **Decision**: 自研 `CategoryComboBox`：过滤商店已有名 + 规则建议名；最多 30 可选 + 末行不可选提示。
- **Rationale**: 原版无 ComboBox。

### D6 — 下架入口

- **Decision**: 上架页去掉下架；浏览页右键菜单移除当前 merchant。
- **Rationale**: 用户需求。

## 参考

- MCShopEditor: `sell_fee`, `buy_and_sell`, `TRADE_SELL` + `make_currency_merchant`
- 001: `ShopListingScreen`, `ShopBrowseScreen`, `PaymentPacker`, `ShopListingService`

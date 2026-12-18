# Research: 012

## 无限库存后的字段

**Decision**: 删除 `SupplyMode`/`QuotaMode` 及 offer 上 stock/quota/cap/restock；删除商店 `restockDay`；删除 `SystemRestock` 调用链。  
**Rationale**: 未发布且需求只要无限。  
**Alternatives**: 字段恒写 unlimited——死代码。

## Editor 延迟创建

**Decision**: `openEditor` 对缺失 id 返回内存空 `SystemShop`，不调用写盘；`SaveShopPayload` 在 `!exists` 时直接 save。`loadOrCreate` 拆成 `load` / `draft` / `save`。  
**Rationale**: 用户明确 Save 前不落盘；现状 `createEmpty` 会 atomicWrite。

## 删除确认

**Decision**: 玩家执行 `/mctp delete <id>` → 服务端发打开确认的客户端包或用原版 `ConfirmScreen` 流程（C2S 确认包）；控制台 `/mctp delete <id> confirm`。删除**不要求**空店。  
**Rationale**: 「回车后二次确认」；列表空删限制已无入口。

## 列表页

**Decision**: 删除 `ShopListScreen` 与 list CRUD payload 注册/发送路径。  
**Rationale**: 仅命令带 id。

## 预估与门禁

**Decision**: 客户端用 `priceUnits * qty` 与当前 `cashierCopper`/`cashierCapCopper` 判断；与服务端 `ShopTradeRules` 条件一致。  
**Rationale**: 与 FR-004/005 对齐；不新增协议字段。

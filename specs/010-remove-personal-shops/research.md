# Research: 010 移除个人店

## ShopScope 去留

**Decision**: 删除 `ShopScope` 枚举；存储/权限/交易 API 默认且仅系统店。  
**Rationale**: 未发布，保留枚举只会留下 `fromWire` 默认 PERSONAL 的陷阱。  
**Alternatives**: 保留单例 SYSTEM——多一层无收益的间接。

## ownerUuid / ownerView

**Decision**: 打开交易 payload 不再传玩家 UUID；固定系统店。`ownerView` 删除；交易界面不再有店主账本行。列表/编辑 payload 去掉 owner 字段或忽略。  
**Rationale**: 系统店无「店主视角」差异（009 已统一）。  
**Alternatives**: 保留字段恒为 `"system"`——无必要的协议噪音。

## Schema 字段

**Decision**: 写出时不包含 `received`、`stacks`、`autoList`、`physical`。读入时忽略。`SupplyMode.PHYSICAL` 删除；缺省 supply 改为 `STATIC`。`ShopOffer.stacks` / `SystemShop.received` / `autoList` 从模型删除。  
**Rationale**: 用户要求顺手删除专用字段。  
**Alternatives**: 留字段永不写出——死代码。

## 命令树

**Decision**: `/mctp open`、`/mctp open <shopId>`；`/mctp editor`、`/mctp editor <shopId>`；`reloadshops`。无 `personal`/`system` 字面量。  
**Rationale**: 用户明确不要同义子命令。

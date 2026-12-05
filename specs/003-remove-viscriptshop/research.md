# Research: 003-remove-viscriptshop

**Date**: 2026-12-05

## Decisions

### D1 — 移除 ViScriptShop 与 LDLib2

- **Decision**: `mods.toml` / Gradle 去掉二者；自有 model + codec + 路径 + 上传包。
- **Rationale**: 编辑器未使用 VSS 购买/阶段/购物车；LDLib2 仅 assets 路径与 FrozenRegistry。
- **Alternatives**: 软依赖可选 VSS（拒绝，上传与类型仍纠缠）。

### D2 — 商店文件为 `.tshop` + JSON5（clarify 修订）

- **Decision**: 扩展名 **`.tshop`**；内容 **JSON5**（至少支持注释）；本地与服务端同一 schema；文档化供 `../MCShopEditor`。运行时 **不读** VSS NBT `.shop`。模组保存可不保留注释。
- **Rationale**: 外部工具需注释与易编辑文本；与 Option A（无内置 NBT）一致，扩展名避免与 VSS `.shop` 混淆。
- **Risk**: Java 侧需 JSON5 解析（库或预处理器）；写出策略需在契约中写清。

### D3 — 纯 LC，铜为最小面值

- **Decision**: 删除分类「VSS 金币 / currency」结算与切换 UI；所有报价支付为 LC 物品档（`PaymentPacker`）；内部单位 = 以铜为基准的价值（现 ladder 中铜为最低档）。
- **Rationale**: 用户选 A；与后续 MoneyAPI/钱包一致。
- **Migration**: 旧 `currency` + `money`：将 money 视为内部单位，保存时改为 LC A/B 打包；加载后 `shopType` 视为 LC。

### D4 — 本地与服务端目录

- **Decision**:
  - **本地默认**: `config/mctradingpartners/shops/`（相对游戏目录，可配置）。
  - **服务端默认**: 世界或 config 下 `mctradingpartners/shops/`（可配置，文档写明）。
  - 可选：启动时若新目录空且旧 LDLib2/`viscript_shop/shop` 有文件，提示或一次性复制。
- **Rationale**: 去掉 LDLib2；运维路径清晰。

### D5 — 上传 = 写服务端目录 + 重载

- **Decision**: C2S 带商店 id + NBT/字节；服务端校验权限后写入约定目录 `{id}.shop`，再 `ServerShopCatalog.reload()`。另提供 `/mctp reloadshops`（权限 ≥2）。
- **Rationale**: 用户选 B；替换文件即可运维。
- **Alternatives**: SavedData（拒绝）。

### D6 — 价格命名

- **Decision**: 代码内逐步将 `buy_vss`/`sell_vss` 语义改为 `priceUnits`（铜基准价值）；对外文案用 LC/铜，不再提 VSS◎。
- **Rationale**: 避免「无 VSS 仍叫 vss」误导。

## Open implementation notes

- 逆向 `.shop` NBT：以仓库内/运行时写出的样本 + 现 `ShopFileService` 往返为黄金用例。
- `Platform.getFrozenRegistry()` → 服务端/客户端可用的 `HolderLookup` / `RegistryAccess`（按 NeoForge 1.21.1 惯例）。

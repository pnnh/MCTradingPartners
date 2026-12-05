# Contract: Listing UI ↔ ViScriptShop `.shop`

## Local filesystem

- Root: `{LDLib2.getAssetsDir()}/viscript_shop/shop/`
- File: `{relativeId}.shop`（gzip NBT，`version_num=7`）
- Serialize/deserialize：ViScriptShop `Shop.serializeRuntimeNBT` / `Shop.deserializeRuntimeInfo`
- Save：写临时文件后 `ATOMIC_MOVE`（失败则 `REPLACE_EXISTING`）；成功后 `ShopHelper.clearCache()`

## Commands / network

| 入口 | 行为 |
|------|------|
| `/mctp editor [shopId]`（权限 ≥2） | 服务端发 `OpenEditorPayload` → 客户端打开 `ShopBrowseScreen` |
| `/mctp_client editor [shopId]` | 客户端直接打开浏览页 |

## UI flow

1. **Browse**（`ShopBrowseScreen`）  
   - 商店切换 / Reload / Save / Upload / Close  
   - 左：分类（名称 + VSS|LC 徽标 + merchant 数）  
   - 右：选中分类的商品（结果物图标、名称、支付摘要）  
   - 切换结算（仅空分类）、清空分类、确保「货币兑换」  
   - 右上角 **添加** → Listing（商店级入口，**不**锁定当前选中分类）  
   - 从 Listing 返回时**不得**重新从磁盘 load（否则会冲掉仅内存的上架）；仅首次打开或显式 Reload 读盘  
2. **Listing**（`ShopListingScreen`）  
   - 搜索（JEI，失败回退注册表；`query` / `@mod` / `#tag`）  
   - 结果行：图标 + 本地化名 + registry id  
   - 选中物品 / 推荐时按标签规则**刷新分类框**（不沿用浏览页选中分类）  
   - Suggest / List / Unlist；Back 回浏览（不在此页 Save）  
   - `mouseClicked`：widgets 优先；结果带截止在状态条之上

## Merchant shape（currency BUY）

- Category `shopType` = currency  
- Merchant `tradeType` = buy  
- `money` = buy_vss（double）  
- `itemResult` = 物品 ×1  
- `itemA` / `itemB` 空  
- `stock` = 配置默认（99999）

## Merchant shape（item-for-item BUY，商品）

- Category `shopType` = item_for_item  
- `money` = 0  
- `itemA`/`itemB` = LC 高面值优先至多 2 档；余数抹零  
- `buy_vss < 10` → 1× `lightmanscurrency:coin_copper`  
- Upload 时 A/B 不可皆空

## Currency exchange category

- `.shop` 内名称固定：`货币兑换`  
- `shopType` = item_for_item  
- 空则播种阶梯兑换（铜↔铁↔金↔绿宝石币↔钻石币↔下界合金币，以及 `minecraft:emerald` ↔ 绿宝石币）；已有 merchant 不覆盖

## Settlement rules

- 粒度：分类  
- 缺分类：Suggest/新建默认 `item_for_item`  
- 同名异类型：拒绝 List  
- 切换类型：仅 `merchants.isEmpty()`

## Upload

- `ShopEditorUploads.uploadShopToServer(relativeId, nbt, reload=true)`  
- 服务端 owners（权限 4）  
- 本地 Save 与 Upload 解耦

## Price

- `buy_vss = max(min_vss, floor(ca_score * scale))`  
- 默认 scale=10，min_vss=1  
- Ladder（VSS 单位）：gold=1，copper=10，iron=100，gold_coin=1000，emerald=10000，diamond=100000，netherite=1000000

## i18n / feedback

- 资源：`assets/mctradingpartners/lang/en_us.json`、`zh_cn.json`  
- 操作反馈：编辑器打开时**不写聊天**（聊天在 GUI 背后不可见）；状态显示在底部**前景状态条**（不透明底），并写日志  
- 底栏按钮按屏宽等分排布（可多行），禁止固定坐标叠在一起

## Out of scope（本契约）

- SELL merchant  
- 浏览页内联改价  
- MCShopEditor `pricing_rules` 全量  

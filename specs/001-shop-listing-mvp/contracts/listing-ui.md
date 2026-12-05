# Contract: Listing UI ↔ ViScriptShop `.shop`

## Local filesystem

- Root: `{LDLib2.getAssetsDir()}/viscript_shop/shop/`
- File: `{relativeId}.shop` (gzip NBT, `version_num=7`)
- Serialize/deserialize via ViScriptShop `Shop.serializeRuntimeNBT` / `Shop.deserializeRuntimeInfo`

## Merchant shape (currency BUY)

- Category `shopType` = currency
- Merchant `tradeType` = buy
- `money` = buy_vss (double)
- `itemResult` = listed item count 1
- `itemA` / `itemB` empty
- `stock` = config default (99999)

## Upload

- Client calls `ShopEditorUploads.uploadShopToServer(relativeId, nbt, reload=true)`
- Server requires owners (permission 4)
- Optional reload of SavedData after write

## Price

- `buy_vss = max(min_vss, floor(ca_score * scale))`
- Defaults: scale=10, min_vss=1

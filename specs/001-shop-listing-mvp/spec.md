# Feature Specification: Local `.shop` Listing + Price Suggest MVP

**Feature Branch**: `001-shop-listing-mvp`  
**Created**: 2026-12-05  
**Status**: Draft  
**Input**: MCTradingPartners plan — local ViScriptShop `.shop` edit with JEI search and Complexity Analyzer pricing

## User Scenarios & Testing

### User Story 1 - List an item with suggested price (Priority: P1)

As a pack admin (cheats / OP), I open the listing helper, pick a local `.shop` file, search an item, accept a CA-based price and tag-based category, then save the file and upload it so the live shop matches ViScriptShop's edit→upload flow.

**Why this priority**: Core value of the MVP.

**Independent Test**: In `runClient` with ViScriptShop + JEI + CA installed, create or use a `.shop` under `ldlib2/assets/viscript_shop/shop/`, run `/mctp editor`, list one vanilla item, Save, Upload, `/viscript_shop reload` / open shop and see the offer.

**Acceptance Scenarios**:

1. **Given** a local `.shop` exists, **When** I search `diamond` and click Suggest, **Then** I see a buy_vss from CA×scale (default 10) and a non-empty category.
2. **Given** a selected item and price > 0, **When** I click List then Save, **Then** the `.shop` gzip NBT gains a currency BUY merchant for that item.
3. **Given** a dirty saved shop, **When** I click Upload as owners, **Then** ViScriptShop's upload pipeline writes the server runtime file and reloads.

### User Story 2 - Unlist an item (Priority: P1)

As a pack admin, I remove a previously listed currency BUY offer for an item from the local `.shop` and save.

**Why this priority**: Completes CRUD for catalog maintenance.

**Independent Test**: List an item, Unlist the same item, Save, confirm merchant removed.

**Acceptance Scenarios**:

1. **Given** an item is listed, **When** I Unlist and Save, **Then** no currency BUY merchant remains for that registry id.

### User Story 3 - Tag-based category suggestion (Priority: P2)

As a pack admin, suggested categories come from item tags (not whole-mod buckets), and missing categories are created as currency categories on list.

**Why this priority**: Required to avoid coarse MCShopEditor taxonomy.

**Independent Test**: Suggest on a food-tagged item lands in 食物 (or matching rule); listing creates the category if absent.

**Acceptance Scenarios**:

1. **Given** `data/mctradingpartners/shop_categories.json` rules, **When** an item matches a tag rule, **Then** that category name is suggested first-match.
2. **Given** no matching rule, **When** Suggest runs, **Then** fallback category `杂项` is used.

### Edge Cases

- CA not ready / invalid score: allow manual price; do not invent a score.
- JEI runtime missing: fall back to vanilla registry search with the same `@mod` / `#tag` / text parse.
- Duplicate list of same item: update existing BUY merchant price/stock instead of adding a second line.
- Upload without owners permission: ViScriptShop rejects; local file still saved.
- Empty shop directory: UI shows a clear status; no crash.

## Requirements

### Functional Requirements

- **FR-001**: Mod MUST hard-require ViScriptShop, LDLib2, JEI (client), and Complexity Analyzer at runtime.
- **FR-002**: Mod MUST read/write gzip NBT `.shop` files under `LDLib2.getAssetsDir()/viscript_shop/shop/` compatible with ViScriptShop schema version 7.
- **FR-003**: Mod MUST NOT mutate ViScriptShop SavedData directly for listing; Upload MUST use `ShopEditorUploads.uploadShopToServer`.
- **FR-004**: Listing MUST create currency-shop BUY merchants with VSS `money` and empty itemA/B.
- **FR-005**: Price suggestion MUST use `buy_vss = max(min_vss, floor(score * scale))` with configurable scale/min (defaults 10 / 1).
- **FR-006**: Category suggestion MUST be tag-driven via ordered rules in `shop_categories.json`.
- **FR-007**: Commands `/mctp editor [shop]` and client `/mctp_client editor` MUST open the listing UI.
- **FR-008**: Same registry id re-list MUST update rather than duplicate BUY offers.

### Key Entities

- **ShopHandle**: relative shop id + filesystem path to `.shop`
- **ShopInfo / CategoryInfo / MerchantInfo**: ViScriptShop model types
- **CostResult**: CA readiness/validity/score
- **Category Suggestion**: name + icon item id

## Success Criteria

- **SC-001**: `./gradlew build` and pricing unit tests pass.
- **SC-002**: `runClient` loads JEI, Complexity Analyzer, ViScriptShop, and MCTradingPartners together.
- **SC-003**: Admin can list and unlist at least one item in a local `.shop` and upload it through ViScriptShop without opening `ShopEditor`.

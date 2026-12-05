package pnnh.mctradingpartners.client.screen;

import java.util.Optional;
import java.util.UUID;

import pnnh.mctradingpartners.MCTradingPartners;
import pnnh.mctradingpartners.network.SaveShopPayload;
import pnnh.mctradingpartners.shop.ShopScope;
import pnnh.mctradingpartners.shop.codec.TshopCodec;
import pnnh.mctradingpartners.shop.model.ShopCategory;
import pnnh.mctradingpartners.shop.model.SystemShop;

/**
 * In-memory shop edit state filled from S2C open; Save sends C2S.
 */
public final class ShopEditorSession {
    private static ShopEditorSession active;

    private ShopScope scope = ShopScope.PERSONAL;
    private UUID ownerUuid;
    private String shopId = "";
    private SystemShop currentShop;
    private boolean dirty;
    private int selectedCategoryIndex = -1;
    private String listReturnScope = "personal";
    private String listReturnOwnerUuid = "";

    public static void clearDirtyIfActive() {
        if (active != null) {
            active.clearDirty();
        }
    }

    public void activate() {
        active = this;
    }

    public ShopScope scope() {
        return scope;
    }

    public UUID ownerUuid() {
        return ownerUuid;
    }

    public String shopId() {
        return shopId;
    }

    /** Display path label for status UI. */
    public String shopLabel() {
        if (scope == ShopScope.SYSTEM) {
            return "system/" + shopId;
        }
        String owner = ownerUuid == null ? "?" : ownerUuid.toString();
        return "personal/" + owner + "/" + shopId;
    }

    public SystemShop currentShop() {
        return currentShop;
    }

    public boolean dirty() {
        return dirty;
    }

    public void markDirty() {
        dirty = true;
    }

    public void clearDirty() {
        dirty = false;
    }

    public int selectedCategoryIndex() {
        return selectedCategoryIndex;
    }

    public void setSelectedCategoryIndex(int index) {
        this.selectedCategoryIndex = index;
    }

    public Optional<ShopCategory> selectedCategory() {
        if (currentShop == null || selectedCategoryIndex < 0
                || selectedCategoryIndex >= currentShop.categories().size()) {
            return Optional.empty();
        }
        return Optional.of(currentShop.categories().get(selectedCategoryIndex));
    }

    public void setListReturnContext(String scopeWire, String ownerUuidStr) {
        this.listReturnScope = scopeWire == null || scopeWire.isBlank() ? "personal" : scopeWire;
        this.listReturnOwnerUuid = ownerUuidStr == null ? "" : ownerUuidStr;
    }

    public String listReturnScope() {
        return listReturnScope;
    }

    public String listReturnOwnerUuid() {
        return listReturnOwnerUuid;
    }

    public void applyRemote(String scopeWire, String ownerUuidStr, String shopId, String tshopText) {
        this.scope = ShopScope.fromWire(scopeWire);
        this.shopId = shopId == null ? "" : shopId.trim();
        if (this.scope == ShopScope.PERSONAL) {
            try {
                this.ownerUuid = ownerUuidStr == null || ownerUuidStr.isBlank()
                        ? null
                        : UUID.fromString(ownerUuidStr.trim());
            } catch (IllegalArgumentException e) {
                this.ownerUuid = null;
            }
        } else {
            this.ownerUuid = null;
        }
        setListReturnContext(scopeWire, ownerUuidStr);
        this.currentShop = TshopCodec.parse(tshopText == null || tshopText.isBlank() ? "{}" : tshopText);
        if (this.currentShop.id() == null || this.currentShop.id().isBlank()) {
            this.currentShop.setId(this.shopId);
        }
        this.dirty = false;
        this.selectedCategoryIndex = currentShop.categories().isEmpty() ? -1 : 0;
        activate();
        MCTradingPartners.LOGGER.info(
                "Editor session remote scope={} owner={} shop={} cats={}",
                scope, ownerUuid, this.shopId, currentShop.categories().size());
    }

    public void saveToServer() {
        if (currentShop == null || shopId.isBlank()) {
            throw new IllegalStateException("no shop");
        }
        String text = TshopCodec.format(currentShop);
        SaveShopPayload.send(
                scope.wire(),
                ownerUuid == null ? "" : ownerUuid.toString(),
                shopId,
                text);
        MCTradingPartners.LOGGER.info("Save requested scope={} shop={}", scope, shopId);
    }
}

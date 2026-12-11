package pnnh.mctradingpartners.client.screen;

import pnnh.mctradingpartners.MCTradingPartners;
import pnnh.mctradingpartners.network.SaveShopPayload;
import pnnh.mctradingpartners.shop.codec.TshopCodec;
import pnnh.mctradingpartners.shop.model.ShopCategory;
import pnnh.mctradingpartners.shop.model.SystemShop;

import java.util.Optional;

/**
 * In-memory system-shop edit state filled from S2C open; Save sends C2S.
 */
public final class ShopEditorSession {
    private static ShopEditorSession active;

    private String shopId = "";
    private SystemShop currentShop;
    private boolean dirty;
    private int selectedCategoryIndex = -1;

    public static void clearDirtyIfActive() {
        if (active != null) {
            active.clearDirty();
        }
    }

    public void activate() {
        active = this;
    }

    public String shopId() {
        return shopId;
    }

    /** Display path label for status UI. */
    public String shopLabel() {
        return "system/" + shopId;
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

    public void applyRemote(String shopId, String tshopText) {
        this.shopId = shopId == null ? "" : shopId.trim();
        this.currentShop = TshopCodec.parse(tshopText == null || tshopText.isBlank() ? "{}" : tshopText);
        if (this.currentShop.id() == null || this.currentShop.id().isBlank()) {
            this.currentShop.setId(this.shopId);
        }
        this.dirty = false;
        this.selectedCategoryIndex = currentShop.categories().isEmpty() ? -1 : 0;
        activate();
        MCTradingPartners.LOGGER.info(
                "Editor session remote shop={} cats={}",
                this.shopId, currentShop.categories().size());
    }

    public void saveToServer() {
        if (currentShop == null || shopId.isBlank()) {
            throw new IllegalStateException("no shop");
        }
        String text = TshopCodec.format(currentShop);
        SaveShopPayload.send(shopId, text);
        MCTradingPartners.LOGGER.info("Save requested shop={}", shopId);
    }
}

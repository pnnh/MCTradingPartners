package pnnh.mctradingpartners.client.screen;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

import com.viscriptshop.gui.data.CategoryInfo;
import com.viscriptshop.gui.data.ShopInfo;

import pnnh.mctradingpartners.MCTradingPartners;
import pnnh.mctradingpartners.shop.ShopFileService;
import pnnh.mctradingpartners.shop.ShopListingService;
import pnnh.mctradingpartners.shop.ShopUploadHelper;

/**
 * Shared in-memory shop edit state for browse + listing screens.
 */
public final class ShopEditorSession {
    private List<ShopFileService.ShopHandle> shops = List.of();
    private int shopIndex = -1;
    private ShopFileService.ShopHandle currentHandle;
    private ShopInfo currentShop;
    private boolean dirty;
    private int selectedCategoryIndex = -1;

    public List<ShopFileService.ShopHandle> shops() {
        return shops;
    }

    public int shopIndex() {
        return shopIndex;
    }

    public ShopFileService.ShopHandle currentHandle() {
        return currentHandle;
    }

    public ShopInfo currentShop() {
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

    public Optional<CategoryInfo> selectedCategory() {
        if (currentShop == null || selectedCategoryIndex < 0
                || selectedCategoryIndex >= currentShop.getCategoryInfos().size()) {
            return Optional.empty();
        }
        return Optional.of(currentShop.getCategoryInfos().get(selectedCategoryIndex));
    }

    public void refreshShopList() {
        shops = ShopFileService.listShops();
    }

    public String loadInitial(String initialShopId) throws IOException {
        refreshShopList();
        if (initialShopId != null && !initialShopId.isBlank()) {
            Optional<ShopFileService.ShopHandle> handle = ShopFileService.find(initialShopId.trim());
            if (handle.isEmpty()) {
                return "mctradingpartners.status.shop_not_found";
            }
            selectShop(handle.get());
            return null;
        }
        if (!shops.isEmpty()) {
            shopIndex = 0;
            selectShop(shops.get(0));
            return null;
        }
        return "mctradingpartners.status.no_shops";
    }

    public void cycleShop(int delta) throws IOException {
        refreshShopList();
        if (shops.isEmpty()) {
            throw new IOException("no shops");
        }
        if (shopIndex < 0) {
            shopIndex = 0;
        } else {
            shopIndex = Math.floorMod(shopIndex + delta, shops.size());
        }
        selectShop(shops.get(shopIndex));
    }

    public void selectShop(ShopFileService.ShopHandle handle) throws IOException {
        currentHandle = handle;
        currentShop = ShopFileService.load(handle);
        dirty = false;
        int merchantsBefore = countMerchants(currentShop);
        int catsBefore = currentShop.getCategoryInfos().size();
        ShopListingService.ensureCurrencyExchangeCategory(currentShop);
        if (countMerchants(currentShop) != merchantsBefore
                || currentShop.getCategoryInfos().size() != catsBefore) {
            dirty = true;
        }
        selectedCategoryIndex = currentShop.getCategoryInfos().isEmpty() ? -1 : 0;
        for (int i = 0; i < shops.size(); i++) {
            if (shops.get(i).relativeId().equals(handle.relativeId())) {
                shopIndex = i;
                break;
            }
        }
        MCTradingPartners.LOGGER.info(
                "Editor session shop={} cats={} dirty={}",
                handle.relativeId(),
                currentShop.getCategoryInfos().size(),
                dirty);
    }

    public void reloadFromDisk() throws IOException {
        if (currentHandle == null) {
            throw new IOException("no shop");
        }
        selectShop(currentHandle);
    }

    public void saveLocal() throws IOException {
        if (currentShop == null || currentHandle == null) {
            throw new IOException("no shop");
        }
        ShopFileService.save(currentHandle, currentShop);
        dirty = false;
    }

    public void upload() throws IOException {
        if (currentShop == null || currentHandle == null) {
            throw new IOException("no shop");
        }
        if (dirty) {
            saveLocal();
        }
        ShopUploadHelper.upload(currentHandle.relativeId(), currentShop, true);
    }

    public void loadFromId(String id) throws IOException {
        Optional<ShopFileService.ShopHandle> handle = ShopFileService.find(id.trim());
        if (handle.isEmpty()) {
            throw new IOException("not found");
        }
        selectShop(handle.get());
    }

    private static int countMerchants(ShopInfo shop) {
        int n = 0;
        for (CategoryInfo category : shop.getCategoryInfos()) {
            if (category.getMerchants() != null) {
                n += category.getMerchants().size();
            }
        }
        return n;
    }
}

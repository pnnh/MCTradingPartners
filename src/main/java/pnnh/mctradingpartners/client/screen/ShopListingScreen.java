package pnnh.mctradingpartners.client.screen;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.viscriptshop.gui.data.ShopInfo;

import pnnh.mctradingpartners.MCTradingPartners;
import pnnh.mctradingpartners.category.TagCategoryRules;
import pnnh.mctradingpartners.config.TradingConfig;
import pnnh.mctradingpartners.jei.JeiItemSearch;
import pnnh.mctradingpartners.pricing.ComplexityBridge;
import pnnh.mctradingpartners.pricing.PricingService;
import pnnh.mctradingpartners.shop.ShopFileService;
import pnnh.mctradingpartners.shop.ShopListingService;
import pnnh.mctradingpartners.shop.ShopUploadHelper;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Minimal listing UI: pick shop, search items, suggest price/category, save, upload.
 */
public class ShopListingScreen extends Screen {
    private final String initialShopId;

    private EditBox shopBox;
    private EditBox searchBox;
    private EditBox priceBox;
    private EditBox categoryBox;
    private Button listButton;
    private Button unlistButton;
    private Button saveButton;
    private Button uploadButton;
    private Button searchButton;
    private Button prevShopButton;
    private Button nextShopButton;

    private List<ShopFileService.ShopHandle> shops = List.of();
    private int shopIndex = -1;
    private ShopFileService.ShopHandle currentHandle;
    private ShopInfo currentShop;
    private List<ItemStack> searchHits = List.of();
    private int selectedHit = -1;
    private ItemStack selectedStack = ItemStack.EMPTY;
    private String status = "";
    private boolean dirty;

    public ShopListingScreen(String initialShopId) {
        super(Component.literal("MCTradingPartners Listing"));
        this.initialShopId = initialShopId == null ? "" : initialShopId.trim();
    }

    @Override
    protected void init() {
        shops = ShopFileService.listShops();
        int cx = this.width / 2;
        shopBox = new EditBox(this.font, cx - 160, 20, 240, 20, Component.literal("shop"));
        shopBox.setMaxLength(256);
        searchBox = new EditBox(this.font, cx - 160, 48, 240, 20, Component.literal("search"));
        searchBox.setMaxLength(128);
        searchBox.setHint(Component.literal("query @mod #tag"));
        priceBox = new EditBox(this.font, cx - 160, 76, 100, 20, Component.literal("price"));
        priceBox.setMaxLength(32);
        categoryBox = new EditBox(this.font, cx - 50, 76, 210, 20, Component.literal("category"));
        categoryBox.setMaxLength(64);

        addRenderableWidget(shopBox);
        addRenderableWidget(searchBox);
        addRenderableWidget(priceBox);
        addRenderableWidget(categoryBox);

        prevShopButton = addRenderableWidget(Button.builder(Component.literal("<"), b -> cycleShop(-1))
                .bounds(cx - 200, 20, 30, 20).build());
        nextShopButton = addRenderableWidget(Button.builder(Component.literal(">"), b -> cycleShop(1))
                .bounds(cx + 90, 20, 30, 20).build());
        searchButton = addRenderableWidget(Button.builder(Component.literal("Search"), b -> runSearch())
                .bounds(cx + 90, 48, 70, 20).build());
        listButton = addRenderableWidget(Button.builder(Component.literal("List"), b -> listSelected())
                .bounds(cx - 160, this.height - 52, 70, 20).build());
        unlistButton = addRenderableWidget(Button.builder(Component.literal("Unlist"), b -> unlistSelected())
                .bounds(cx - 80, this.height - 52, 70, 20).build());
        saveButton = addRenderableWidget(Button.builder(Component.literal("Save"), b -> saveLocal())
                .bounds(cx, this.height - 52, 70, 20).build());
        uploadButton = addRenderableWidget(Button.builder(Component.literal("Upload"), b -> upload())
                .bounds(cx + 80, this.height - 52, 80, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Reload"), b -> reloadFromDisk())
                .bounds(cx + 170, this.height - 52, 60, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Suggest"), b -> refreshSuggestion())
                .bounds(cx + 90, 76, 70, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose())
                .bounds(this.width - 70, this.height - 28, 60, 20).build());

        MCTradingPartners.LOGGER.info(
                "ShopListingScreen open initialShopId='{}' shopRoot={}",
                initialShopId, ShopFileService.shopRoot().toAbsolutePath());

        if (!initialShopId.isEmpty()) {
            shopBox.setValue(initialShopId);
            loadShopFromBox();
        } else if (!shops.isEmpty()) {
            shopIndex = 0;
            selectShop(shops.get(0));
        } else {
            notifyStatus("No .shop files under ldlib2 assets/viscript_shop/shop");
        }
    }

    private void cycleShop(int delta) {
        if (shops.isEmpty()) {
            shops = ShopFileService.listShops();
        }
        if (shops.isEmpty()) {
            notifyStatus("No shops found");
            return;
        }
        if (shopIndex < 0) {
            shopIndex = 0;
        } else {
            shopIndex = Math.floorMod(shopIndex + delta, shops.size());
        }
        selectShop(shops.get(shopIndex));
    }

    private void selectShop(ShopFileService.ShopHandle handle) {
        try {
            currentHandle = handle;
            currentShop = ShopFileService.load(handle);
            shopBox.setValue(handle.relativeId());
            dirty = false;
            ShopFileService.ShopSnapshot snap = ShopFileService.snapshot(handle, currentShop);
            notifyStatus(String.format("Loaded %s (%d cats / %d merchants, %d bytes)",
                    handle.relativeId(), snap.categories(), snap.merchants(), snap.fileBytes()));
        } catch (IOException e) {
            MCTradingPartners.LOGGER.error("Failed to load shop {}", handle.relativeId(), e);
            notifyStatus("Load failed: " + e.getMessage());
        }
    }

    private void reloadFromDisk() {
        if (currentHandle == null) {
            loadShopFromBox();
            return;
        }
        MCTradingPartners.LOGGER.info("Reload requested for {}", currentHandle.file().toAbsolutePath());
        selectShop(currentHandle);
    }

    private void loadShopFromBox() {
        String id = shopBox.getValue().trim();
        Optional<ShopFileService.ShopHandle> handle = ShopFileService.find(id);
        if (handle.isEmpty()) {
            MCTradingPartners.LOGGER.warn("UI shop lookup missed id='{}' root={}", id,
                    ShopFileService.shopRoot().toAbsolutePath());
            notifyStatus("Shop not found: " + id);
            return;
        }
        for (int i = 0; i < shops.size(); i++) {
            if (shops.get(i).relativeId().equals(handle.get().relativeId())) {
                shopIndex = i;
                break;
            }
        }
        selectShop(handle.get());
    }

    private void runSearch() {
        searchHits = JeiItemSearch.search(searchBox.getValue());
        selectedHit = searchHits.isEmpty() ? -1 : 0;
        if (selectedHit >= 0) {
            selectHit(selectedHit);
        } else {
            selectedStack = ItemStack.EMPTY;
            notifyStatus("No items matched");
        }
    }

    private void selectHit(int index) {
        if (index < 0 || index >= searchHits.size()) {
            return;
        }
        String previousId = selectedStack.isEmpty()
                ? "(none)"
                : BuiltInRegistries.ITEM.getKey(selectedStack.getItem()).toString();
        selectedHit = index;
        selectedStack = searchHits.get(index).copy();
        String nextId = BuiltInRegistries.ITEM.getKey(selectedStack.getItem()).toString();
        MCTradingPartners.LOGGER.info(
                "Selected search hit row={} item={} (was {}) of {} results",
                index, nextId, previousId, searchHits.size());
        refreshSuggestion();
    }

    private void refreshSuggestion() {
        if (selectedStack.isEmpty()) {
            notifyStatus("Select an item first");
            return;
        }
        String itemId = BuiltInRegistries.ITEM.getKey(selectedStack.getItem()).toString();
        TagCategoryRules.Suggestion suggestion = TagCategoryRules.suggest(selectedStack);
        if (currentShop != null) {
            Optional<String> existing = TagCategoryRules.findExistingCategoryName(
                    ShopListingService.categoryNames(currentShop), suggestion.categoryName());
            categoryBox.setValue(existing.orElse(suggestion.categoryName()));
        } else {
            categoryBox.setValue(suggestion.categoryName());
        }

        ComplexityBridge.CostResult cost = ComplexityBridge.query(selectedStack);
        if (!cost.ready()) {
            priceBox.setValue("");
            notifyStatus(cost.error());
            MCTradingPartners.LOGGER.warn("Suggest skipped item={} ready=false err={}", itemId, cost.error());
            return;
        }
        if (!cost.valid()) {
            priceBox.setValue("");
            notifyStatus("No CA score: " + cost.error() + " — enter price manually");
            MCTradingPartners.LOGGER.warn("Suggest no CA score item={} err={}", itemId, cost.error());
            return;
        }
        int buy = PricingService.scoreToVss(cost.score(), TradingConfig.SCORE_TO_VSS_SCALE.get(),
                TradingConfig.MIN_VSS.get());
        priceBox.setValue(Integer.toString(buy));
        MCTradingPartners.LOGGER.info(
                "Suggest item={} CA={} buy_vss={} category={}",
                itemId, cost.score(), buy, categoryBox.getValue());
        notifyStatus(String.format("CA=%.2f → buy_vss=%d · category=%s",
                cost.score(), buy, categoryBox.getValue()));
    }

    private boolean ensureShopLoaded() {
        if (currentShop != null && currentHandle != null) {
            return true;
        }
        loadShopFromBox();
        return currentShop != null && currentHandle != null;
    }

    private void listSelected() {
        MCTradingPartners.LOGGER.info(
                "List clicked shopLoaded={} selectedEmpty={} priceText='{}' categoryText='{}'",
                currentShop != null && currentHandle != null, selectedStack.isEmpty(),
                priceBox.getValue(), categoryBox.getValue());
        if (!ensureShopLoaded()) {
            notifyStatus("Need a shop loaded first");
            MCTradingPartners.LOGGER.warn("List aborted: shop not loaded");
            return;
        }
        if (selectedStack.isEmpty()) {
            notifyStatus("Select a search result first (Search → click item → List → Save)");
            MCTradingPartners.LOGGER.warn("List aborted: no item selected (did you Search and click a result?)");
            return;
        }
        double money;
        try {
            money = Double.parseDouble(priceBox.getValue().trim());
        } catch (NumberFormatException e) {
            notifyStatus("Invalid price — click Suggest or type a number");
            MCTradingPartners.LOGGER.warn("List aborted: invalid price '{}'", priceBox.getValue());
            return;
        }
        if (money <= 0) {
            notifyStatus("Price must be > 0");
            MCTradingPartners.LOGGER.warn("List aborted: price <= 0 ({})", money);
            return;
        }
        TagCategoryRules.Suggestion suggestion = TagCategoryRules.suggest(selectedStack);
        String category = categoryBox.getValue().trim();
        if (category.isEmpty()) {
            category = suggestion.categoryName();
        }
        ShopListingService.ListResult result = ShopListingService.listBuy(
                currentShop, selectedStack, money, category, suggestion.iconItemId());
        dirty = true;
        MCTradingPartners.LOGGER.info(
                "Listed item={} money={} category={} updatedExisting={} shop={}",
                BuiltInRegistries.ITEM.getKey(selectedStack.getItem()), money,
                result.category() == null ? "?" : result.category().getName(),
                result.updatedExisting(), currentHandle.relativeId());
        notifyStatus((result.updatedExisting() ? "Updated " : "Listed ")
                + BuiltInRegistries.ITEM.getKey(selectedStack.getItem())
                + " @ " + money
                + " in " + result.category().getName()
                + " (memory only — click Save)");
    }

    private void unlistSelected() {
        if (!ensureShopLoaded() || selectedStack.isEmpty()) {
            notifyStatus("Need a shop and an item");
            return;
        }
        boolean removed = ShopListingService.unlistBuy(currentShop, selectedStack.getItem());
        dirty = removed || dirty;
        MCTradingPartners.LOGGER.info("Unlist item={} removed={} shop={}",
                BuiltInRegistries.ITEM.getKey(selectedStack.getItem()), removed, currentHandle.relativeId());
        notifyStatus(removed
                ? "Unlisted " + BuiltInRegistries.ITEM.getKey(selectedStack.getItem()) + " (memory only — click Save)"
                : "Item was not listed");
    }

    private void saveLocal() {
        MCTradingPartners.LOGGER.info("Save clicked dirty={} shopLoaded={}", dirty,
                currentShop != null && currentHandle != null);
        if (!ensureShopLoaded()) {
            notifyStatus("Need a shop loaded first");
            MCTradingPartners.LOGGER.warn("Save aborted: shop not loaded");
            return;
        }
        try {
            ShopFileService.save(currentHandle, currentShop);
            dirty = false;
            notifyStatus("Saved " + currentHandle.file().toAbsolutePath()
                    + " — reopen in VSS editor to refresh");
        } catch (IOException e) {
            MCTradingPartners.LOGGER.error("Save failed path={}", currentHandle.file().toAbsolutePath(), e);
            notifyStatus("Save failed: " + e.getMessage());
        }
    }

    private void upload() {
        if (!ensureShopLoaded()) {
            return;
        }
        if (dirty) {
            saveLocal();
            if (dirty) {
                return;
            }
        }
        MCTradingPartners.LOGGER.info("Upload requested relativeId={} path={}",
                currentHandle.relativeId(), currentHandle.file().toAbsolutePath());
        ShopUploadHelper.upload(currentHandle.relativeId(), currentShop, true);
        notifyStatus("Upload requested for " + currentHandle.relativeId() + " (requires owners)");
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        // Buttons must win: previous code treated the whole lower screen as result rows,
        // so List/Save clicks re-selected another search hit instead of firing the button.
        if (super.mouseClicked(mouseX, mouseY, button)) {
            MCTradingPartners.LOGGER.info(
                    "UI click handled by widget first x={} y={} button={} (List/Save/Search should log next)",
                    mouseX, mouseY, button);
            return true;
        }
        int listTop = 110;
        int listBottom = this.height - 60;
        double listLeft = this.width / 2.0 - 160;
        double listRight = this.width / 2.0 + 160;
        int row = ListingHitTest.resultRowAt(
                mouseX, mouseY, this.width, listTop, listBottom, 12, searchHits.size(),
                listLeft, listRight);
        MCTradingPartners.LOGGER.info(
                "UI click fell through to result list x={} y={} button={} row={} hits={} band=[{}..{})",
                mouseX, mouseY, button, row, searchHits.size(), listTop, listBottom);
        if (row >= 0) {
            selectHit(row);
            return true;
        }
        return false;
    }

    private void notifyStatus(String message) {
        this.status = message;
        if (this.minecraft != null && this.minecraft.player != null) {
            this.minecraft.player.displayClientMessage(Component.literal("[MCTP] " + message), false);
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (searchBox.isFocused() && (keyCode == 257 || keyCode == 335)) {
            runSearch();
            return true;
        }
        if (shopBox.isFocused() && (keyCode == 257 || keyCode == 335)) {
            loadShopFromBox();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 6, 0xFFFFFF);
        graphics.drawString(this.font, "Shop", this.width / 2 - 200, 24, 0xA0A0A0, false);
        graphics.drawString(this.font, dirty ? "dirty" : "clean", this.width / 2 + 130, 24, dirty ? 0xFFAA00 : 0x66FF66, false);

        int listTop = 110;
        graphics.drawString(this.font, "Results (" + searchHits.size() + ")", this.width / 2 - 160, listTop - 12, 0xA0A0A0, false);
        int maxRows = Math.min(searchHits.size(), (this.height - listTop - 70) / 12);
        for (int i = 0; i < maxRows; i++) {
            ItemStack stack = searchHits.get(i);
            int y = listTop + i * 12;
            int color = i == selectedHit ? 0xFFFF55 : 0xE0E0E0;
            String line = BuiltInRegistries.ITEM.getKey(stack.getItem()) + " — " + stack.getHoverName().getString();
            graphics.drawString(this.font, this.font.plainSubstrByWidth(line, 320), this.width / 2 - 160, y, color, false);
        }

        if (!selectedStack.isEmpty()) {
            graphics.renderItem(selectedStack, this.width / 2 + 170, 48);
        }
        graphics.drawString(this.font, this.font.plainSubstrByWidth(status, this.width - 20), 10, this.height - 28, 0xCCCCCC, false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

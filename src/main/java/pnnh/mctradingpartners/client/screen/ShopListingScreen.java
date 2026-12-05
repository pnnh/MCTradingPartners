package pnnh.mctradingpartners.client.screen;

import java.util.List;
import java.util.Optional;

import com.viscriptshop.gui.data.CategoryInfo;

import pnnh.mctradingpartners.MCTradingPartners;
import pnnh.mctradingpartners.category.TagCategoryRules;
import pnnh.mctradingpartners.config.TradingConfig;
import pnnh.mctradingpartners.jei.JeiItemSearch;
import pnnh.mctradingpartners.pricing.ComplexityBridge;
import pnnh.mctradingpartners.pricing.PaymentPacker;
import pnnh.mctradingpartners.pricing.PricingService;
import pnnh.mctradingpartners.pricing.SuggestedPayment;
import pnnh.mctradingpartners.shop.ShopListingService;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Secondary listing UI: search items, suggest payment for the target category type, List/Unlist.
 */
public class ShopListingScreen extends Screen {
    private static final int FOOTER_ROWS = 1;

    private final ShopBrowseScreen parent;
    private final ShopEditorSession session;
    private final String initialCategory;

    private EditBox searchBox;
    private EditBox priceBox;
    private EditBox categoryBox;
    private String status = "";
    private List<ItemStack> statusPaymentIcons = List.of();
    private List<ItemStack> searchHits = List.of();
    private int selectedHit = -1;
    private ItemStack selectedStack = ItemStack.EMPTY;
    private SuggestedPayment lastSuggestion;

    private final String legacyShopId;

    public ShopListingScreen(ShopBrowseScreen parent, ShopEditorSession session, String initialCategory) {
        this(parent, session, initialCategory, null);
    }

    /** Direct open with shop id (no browse parent). */
    public ShopListingScreen(String shopId) {
        this(null, new ShopEditorSession(), "", shopId);
    }

    private ShopListingScreen(
            ShopBrowseScreen parent,
            ShopEditorSession session,
            String initialCategory,
            String legacyShopId
    ) {
        super(Component.translatable("mctradingpartners.screen.listing.title"));
        this.parent = parent;
        this.session = session;
        this.initialCategory = initialCategory == null ? "" : initialCategory;
        this.legacyShopId = legacyShopId;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        searchBox = new EditBox(this.font, cx - 160, 48, 240, 20,
                Component.translatable("mctradingpartners.field.search"));
        searchBox.setMaxLength(128);
        searchBox.setHint(Component.translatable("mctradingpartners.field.search_hint"));
        priceBox = new EditBox(this.font, cx - 160, 76, 100, 20,
                Component.translatable("mctradingpartners.field.price"));
        priceBox.setMaxLength(32);
        categoryBox = new EditBox(this.font, cx - 50, 76, 210, 20,
                Component.translatable("mctradingpartners.field.category"));
        categoryBox.setMaxLength(64);
        if (!initialCategory.isBlank()) {
            categoryBox.setValue(initialCategory);
        }

        addRenderableWidget(searchBox);
        addRenderableWidget(priceBox);
        addRenderableWidget(categoryBox);

        addRenderableWidget(Button.builder(Component.translatable("mctradingpartners.button.back"), b -> goBack())
                .bounds(10, 8, 60, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("mctradingpartners.button.search"), b -> runSearch())
                .bounds(cx + 90, 48, 70, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("mctradingpartners.button.suggest"), b -> refreshSuggestion())
                .bounds(cx + 90, 76, 70, 20).build());
        EditorUiLayout.addEvenRow(this::addRenderableWidget, this.width,
                EditorUiLayout.buttonRowY(this.height, 0),
                List.of(
                        new EditorUiLayout.FooterButton(
                                Component.translatable("mctradingpartners.button.list"), b -> listSelected()),
                        new EditorUiLayout.FooterButton(
                                Component.translatable("mctradingpartners.button.unlist"), b -> unlistSelected()),
                        new EditorUiLayout.FooterButton(
                                Component.translatable("mctradingpartners.button.back"), b -> goBack())
                ));

        if (parent == null && legacyShopId != null) {
            try {
                String err = session.loadInitial(legacyShopId);
                if (err != null) {
                    notifyStatus(Component.translatable(err, legacyShopId));
                }
            } catch (Exception e) {
                notifyStatus(Component.translatable("mctradingpartners.status.load_failed", e.getMessage()));
            }
        }

    }

    private void goBack() {
        if (parent != null && this.minecraft != null) {
            this.minecraft.setScreen(parent);
        } else if (this.minecraft != null) {
            this.minecraft.setScreen(new ShopBrowseScreen(
                    session.currentHandle() == null ? "" : session.currentHandle().relativeId()));
        } else {
            onClose();
        }
    }

    private void runSearch() {
        searchHits = JeiItemSearch.search(searchBox.getValue());
        selectedHit = searchHits.isEmpty() ? -1 : 0;
        if (selectedHit >= 0) {
            selectHit(selectedHit);
        } else {
            selectedStack = ItemStack.EMPTY;
            notifyStatus(Component.translatable("mctradingpartners.status.no_items"));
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
        applySuggestedCategory();
        refreshSuggestion();
    }

    /** Always refresh category from tag rules for the selected item (Add is not category-scoped). */
    private void applySuggestedCategory() {
        if (selectedStack.isEmpty() || session.currentShop() == null) {
            return;
        }
        TagCategoryRules.Suggestion suggestion = TagCategoryRules.suggest(selectedStack);
        Optional<String> existing = TagCategoryRules.findExistingCategoryName(
                ShopListingService.categoryNames(session.currentShop()), suggestion.categoryName());
        categoryBox.setValue(existing.orElse(suggestion.categoryName()));
    }

    private CategoryInfo.ShopType targetShopType() {
        if (session.currentShop() == null) {
            return CategoryInfo.ShopType.ITEM_FOR_ITEM;
        }
        return ShopListingService.resolveTargetShopType(session.currentShop(), categoryBox.getValue().trim());
    }

    private void refreshSuggestion() {
        if (selectedStack.isEmpty()) {
            notifyStatus(Component.translatable("mctradingpartners.status.select_item_first"));
            return;
        }
        if (session.currentShop() == null) {
            notifyStatus(Component.translatable("mctradingpartners.status.need_shop"));
            return;
        }

        applySuggestedCategory();

        ComplexityBridge.CostResult cost = ComplexityBridge.query(selectedStack);
        String itemId = BuiltInRegistries.ITEM.getKey(selectedStack.getItem()).toString();
        if (!cost.ready()) {
            priceBox.setValue("");
            notifyStatus(Component.literal(cost.error()));
            return;
        }
        if (!cost.valid()) {
            priceBox.setValue("");
            notifyStatus(Component.translatable("mctradingpartners.status.no_ca_score", cost.error()));
            return;
        }

        int buy = PricingService.scoreToVss(cost.score(), TradingConfig.SCORE_TO_VSS_SCALE.get(),
                TradingConfig.MIN_VSS.get());
        CategoryInfo.ShopType type = targetShopType();
        if (type == CategoryInfo.ShopType.CURRENCY) {
            lastSuggestion = SuggestedPayment.currency(buy, cost.score());
            priceBox.setValue(Integer.toString(buy));
        } else {
            PaymentPacker.PackedPayment packed = PaymentPacker.packBarter(buy);
            lastSuggestion = SuggestedPayment.barter(buy, cost.score(), packed);
            priceBox.setValue(Integer.toString(packed.paidVss()));
        }
        MCTradingPartners.LOGGER.info(
                "Suggest item={} type={} CA={} buy_vss={}",
                itemId, type.getSerializedName(), cost.score(), buy);
        if (type == CategoryInfo.ShopType.ITEM_FOR_ITEM && lastSuggestion.barter() != null) {
            statusPaymentIcons = PaymentRender.stacksFromPacked(lastSuggestion.barter());
        } else {
            statusPaymentIcons = List.of();
        }
        notifyStatus(Component.translatable(lastSuggestion.summaryKey(), lastSuggestion.summaryArgs()));
    }

    private void listSelected() {
        MCTradingPartners.LOGGER.info(
                "List clicked shopLoaded={} selectedEmpty={} priceText='{}' categoryText='{}'",
                session.currentShop() != null, selectedStack.isEmpty(),
                priceBox.getValue(), categoryBox.getValue());
        if (session.currentShop() == null || session.currentHandle() == null) {
            notifyStatus(Component.translatable("mctradingpartners.status.need_shop"));
            return;
        }
        if (selectedStack.isEmpty()) {
            notifyStatus(Component.translatable("mctradingpartners.status.select_item_first"));
            return;
        }

        String category = categoryBox.getValue().trim();
        if (category.isEmpty()) {
            category = TagCategoryRules.suggest(selectedStack).categoryName();
        }

        CategoryInfo.ShopType type = ShopListingService.resolveTargetShopType(session.currentShop(), category);
        int buyVss;
        PaymentPacker.PackedPayment barter = null;
        try {
            buyVss = Integer.parseInt(priceBox.getValue().trim());
        } catch (NumberFormatException e) {
            // Fall back to CA suggestion
            refreshSuggestion();
            if (lastSuggestion == null) {
                notifyStatus(Component.translatable("mctradingpartners.status.invalid_price"));
                return;
            }
            buyVss = lastSuggestion.buyVss();
        }
        if (buyVss <= 0 && type == CategoryInfo.ShopType.CURRENCY) {
            notifyStatus(Component.translatable("mctradingpartners.status.invalid_price"));
            return;
        }
        if (type == CategoryInfo.ShopType.ITEM_FOR_ITEM) {
            barter = PaymentPacker.packBarter(buyVss);
            if (barter.tiers().isEmpty()) {
                notifyStatus(Component.translatable("mctradingpartners.status.barter_empty"));
                return;
            }
        }

        try {
            TagCategoryRules.Suggestion suggestion = TagCategoryRules.suggest(selectedStack);
            ShopListingService.ListResult result = ShopListingService.listBuy(
                    session.currentShop(),
                    selectedStack,
                    category,
                    suggestion.iconItemId(),
                    buyVss,
                    barter);
            session.markDirty();
            // Keep browse selection on the listed category
            for (int i = 0; i < session.currentShop().getCategoryInfos().size(); i++) {
                if (session.currentShop().getCategoryInfos().get(i) == result.category()) {
                    session.setSelectedCategoryIndex(i);
                    break;
                }
            }
            MCTradingPartners.LOGGER.info(
                    "Listed item={} type={} buy_vss={} updated={} shop={}",
                    BuiltInRegistries.ITEM.getKey(selectedStack.getItem()),
                    type.getSerializedName(), buyVss, result.updatedExisting(),
                    session.currentHandle().relativeId());
            statusPaymentIcons = type == CategoryInfo.ShopType.ITEM_FOR_ITEM
                    ? PaymentRender.paymentStacks(result.merchant(), type)
                    : List.of();
            notifyStatus(Component.translatable(
                    result.updatedExisting()
                            ? "mctradingpartners.status.updated"
                            : "mctradingpartners.status.listed",
                    BuiltInRegistries.ITEM.getKey(selectedStack.getItem()).toString(),
                    PaymentRender.shortSummary(result.merchant(), type),
                    result.category().getName()));
        } catch (ShopListingService.ListingException e) {
            statusPaymentIcons = List.of();
            notifyStatus(Component.translatable(e.messageKey, e.args));
            MCTradingPartners.LOGGER.warn("List rejected: {}", e.messageKey);
        }
    }

    private void unlistSelected() {
        if (session.currentShop() == null || selectedStack.isEmpty()) {
            notifyStatus(Component.translatable("mctradingpartners.status.need_shop_and_item"));
            return;
        }
        boolean removed = ShopListingService.unlistBuy(session.currentShop(), selectedStack.getItem());
        if (removed) {
            session.markDirty();
        }
        notifyStatus(Component.translatable(removed
                ? "mctradingpartners.status.unlisted"
                : "mctradingpartners.status.not_listed",
                BuiltInRegistries.ITEM.getKey(selectedStack.getItem()).toString()));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            MCTradingPartners.LOGGER.info(
                    "UI click handled by widget first x={} y={} button={}", mouseX, mouseY, button);
            return true;
        }
        int listTop = 110;
        int listBottom = EditorUiLayout.statusTop(this.height, FOOTER_ROWS) - 4;
        double listLeft = this.width / 2.0 - 160;
        double listRight = this.width / 2.0 + 200;
        int rowHeight = 18;
        int row = ListingHitTest.resultRowAt(
                mouseX, mouseY, this.width, listTop, listBottom, rowHeight, searchHits.size(),
                listLeft, listRight);
        MCTradingPartners.LOGGER.info(
                "UI click fell through to result list x={} y={} button={} row={} hits={}",
                mouseX, mouseY, button, row, searchHits.size());
        if (row >= 0) {
            selectHit(row);
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (searchBox.isFocused() && (keyCode == 257 || keyCode == 335)) {
            runSearch();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 6, 0xFFFFFF);

        CategoryInfo.ShopType type = targetShopType();
        graphics.drawString(this.font,
                Component.translatable("mctradingpartners.label.target_type",
                        type == CategoryInfo.ShopType.CURRENCY
                                ? Component.translatable("mctradingpartners.type.currency")
                                : Component.translatable("mctradingpartners.type.barter")),
                this.width / 2 - 160, 32, 0xA0A0A0, false);

        graphics.drawString(this.font,
                session.dirty()
                        ? Component.translatable("mctradingpartners.label.dirty")
                        : Component.translatable("mctradingpartners.label.clean"),
                this.width / 2 + 130, 24, session.dirty() ? 0xFFAA00 : 0x66FF66, false);

        int listTop = 110;
        int listBottom = EditorUiLayout.statusTop(this.height, FOOTER_ROWS) - 4;
        graphics.drawString(this.font,
                Component.translatable("mctradingpartners.label.results", searchHits.size()),
                this.width / 2 - 160, listTop - 12, 0xA0A0A0, false);
        int rowHeight = 18;
        int maxRows = Math.min(searchHits.size(), Math.max(0, (listBottom - listTop) / rowHeight));
        for (int i = 0; i < maxRows; i++) {
            ItemStack stack = searchHits.get(i);
            int y = listTop + i * rowHeight;
            int color = i == selectedHit ? 0xFFFF55 : 0xE0E0E0;
            graphics.renderItem(stack, this.width / 2 - 160, y);
            String name = stack.getHoverName().getString();
            String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            graphics.drawString(this.font, this.font.plainSubstrByWidth(name, 200),
                    this.width / 2 - 140, y + 1, color, false);
            graphics.drawString(this.font, this.font.plainSubstrByWidth(id, 200),
                    this.width / 2 - 140, y + 10, 0x808080, false);
        }

        if (!selectedStack.isEmpty()) {
            graphics.renderItem(selectedStack, this.width / 2 + 170, 48);
        }
        // Preview suggested/listed LC payment icons beside the price field.
        if (lastSuggestion != null
                && lastSuggestion.shopType() == CategoryInfo.ShopType.ITEM_FOR_ITEM
                && lastSuggestion.barter() != null) {
            PaymentRender.renderStacks(
                    graphics, this.font,
                    PaymentRender.stacksFromPacked(lastSuggestion.barter()),
                    this.width / 2 + 170, 76);
        }
        EditorUiLayout.drawStatusBand(
                graphics, this.font, this.width, this.height, FOOTER_ROWS, status, statusPaymentIcons);
    }

    private void notifyStatus(Component message) {
        this.status = message.getString();
        MCTradingPartners.LOGGER.info("UI status: {}", this.status);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

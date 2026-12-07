package pnnh.mctradingpartners.client.screen;

import java.util.List;
import java.util.Optional;

import pnnh.mctradingpartners.MCTradingPartners;
import pnnh.mctradingpartners.category.TagCategoryRules;
import pnnh.mctradingpartners.config.TradingConfig;
import pnnh.mctradingpartners.jei.JeiItemSearch;
import pnnh.mctradingpartners.pricing.ComplexityBridge;
import pnnh.mctradingpartners.pricing.PaymentPacker;
import pnnh.mctradingpartners.pricing.PricingService;
import pnnh.mctradingpartners.pricing.SuggestedPayment;
import pnnh.mctradingpartners.shop.ShopListingService;
import pnnh.mctradingpartners.shop.ShopScope;
import pnnh.mctradingpartners.shop.model.SupplyMode;
import pnnh.mctradingpartners.shop.model.TradeSide;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Listing UI: searchable category combo, dual sell/buyback prices, List Sell / List Buyback.
 */
public class ShopListingScreen extends Screen {
    private static final int FOOTER_ROWS = 1;

    private final ShopBrowseScreen parent;
    private final ShopEditorSession session;
    private final String initialCategory;

    private EditBox searchBox;
    private EditBox sellPriceBox;
    private EditBox buybackPriceBox;
    private CategoryComboBox categoryCombo;
    private String status = "";
    private List<ItemStack> statusPaymentIcons = List.of();
    private List<ItemStack> searchHits = List.of();
    private int selectedHit = -1;
    private ItemStack selectedStack = ItemStack.EMPTY;
    private SuggestedPayment lastSuggestion;
    private PaymentPacker.PackedPayment previewSellPacked;
    private PaymentPacker.PackedPayment previewBuybackPacked;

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

    private static final int SEARCH_Y = 48;
    private static final int FORM_LABEL_Y = 74;
    private static final int FORM_FIELD_Y = 86;
    private static final int LIST_TOP = 122;

    @Override
    protected void init() {
        int cx = this.width / 2;
        searchBox = new EditBox(this.font, cx - 160, SEARCH_Y, 240, 20,
                Component.translatable("mctradingpartners.field.search"));
        searchBox.setMaxLength(128);
        searchBox.setHint(Component.translatable("mctradingpartners.field.search_hint"));

        categoryCombo = new CategoryComboBox(this.font, cx - 160, FORM_FIELD_Y, 130, 20,
                Component.translatable("mctradingpartners.field.category"));
        categoryCombo.field().setTooltip(Tooltip.create(
                Component.translatable("mctradingpartners.tooltip.category")));
        if (!initialCategory.isBlank()) {
            categoryCombo.setValue(initialCategory);
        }
        refreshCategoryCandidates();

        sellPriceBox = new EditBox(this.font, cx - 24, FORM_FIELD_Y, 72, 20,
                Component.translatable("mctradingpartners.field.sell_price"));
        sellPriceBox.setMaxLength(32);
        sellPriceBox.setTooltip(Tooltip.create(
                Component.translatable("mctradingpartners.tooltip.sell_price")));

        buybackPriceBox = new EditBox(this.font, cx + 54, FORM_FIELD_Y, 72, 20,
                Component.translatable("mctradingpartners.field.buyback_price"));
        buybackPriceBox.setMaxLength(32);
        buybackPriceBox.setTooltip(Tooltip.create(
                Component.translatable("mctradingpartners.tooltip.buyback_price")));

        addRenderableWidget(searchBox);
        addRenderableWidget(categoryCombo.field());
        addRenderableWidget(sellPriceBox);
        addRenderableWidget(buybackPriceBox);

        addRenderableWidget(Button.builder(Component.translatable("mctradingpartners.button.back"), b -> goBack())
                .bounds(10, 8, 60, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("mctradingpartners.button.search"), b -> runSearch())
                .bounds(cx + 90, SEARCH_Y, 70, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("mctradingpartners.button.suggest"), b -> refreshSuggestion())
                .bounds(cx + 132, FORM_FIELD_Y, 70, 20).build());
        EditorUiLayout.addEvenRow(this::addRenderableWidget, this.width,
                EditorUiLayout.buttonRowY(this.height, 0),
                List.of(
                        new EditorUiLayout.FooterButton(
                                Component.translatable("mctradingpartners.button.list_sell"),
                                b -> listSelected(TradeSide.SELL_TO_PLAYER)),
                        new EditorUiLayout.FooterButton(
                                Component.translatable("mctradingpartners.button.list_buyback"),
                                b -> listSelected(TradeSide.BUYBACK)),
                        new EditorUiLayout.FooterButton(
                                Component.translatable("mctradingpartners.button.back"), b -> goBack())
                ));

        if (parent == null && legacyShopId != null && !legacyShopId.isBlank()) {
            notifyStatus(Component.translatable("mctradingpartners.status.use_mctp_editor"));
        }
        refreshCategoryCandidates();
    }

    private void refreshCategoryCandidates() {
        if (categoryCombo == null) {
            return;
        }
        List<String> shopNames = session.currentShop() == null
                ? List.of()
                : ShopListingService.categoryNames(session.currentShop());
        categoryCombo.setCandidates(CategorySuggestions.mergeCandidates(
                shopNames, TagCategoryRules.listRuleCategoryNames()));
    }

    private void goBack() {
        if (parent != null && this.minecraft != null) {
            this.minecraft.setScreen(parent);
        } else if (this.minecraft != null && session.currentShop() != null) {
            this.minecraft.setScreen(new ShopBrowseScreen(session));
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

    private void applySuggestedCategory() {
        if (selectedStack.isEmpty() || session.currentShop() == null) {
            return;
        }
        TagCategoryRules.Suggestion suggestion = TagCategoryRules.suggest(selectedStack);
        Optional<String> existing = TagCategoryRules.findExistingCategoryName(
                ShopListingService.categoryNames(session.currentShop()), suggestion.categoryName());
        categoryCombo.setValue(existing.orElse(suggestion.categoryName()));
        refreshCategoryCandidates();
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
            sellPriceBox.setValue("");
            buybackPriceBox.setValue("");
            previewSellPacked = null;
            previewBuybackPacked = null;
            notifyStatus(Component.literal(cost.error()));
            return;
        }
        if (!cost.valid()) {
            sellPriceBox.setValue("");
            buybackPriceBox.setValue("");
            previewSellPacked = null;
            previewBuybackPacked = null;
            notifyStatus(Component.translatable("mctradingpartners.status.no_ca_score", cost.error()));
            return;
        }

        int sellUnits = PricingService.scoreToVss(
                cost.score(),
                TradingConfig.SCORE_TO_PRICE_SCALE.get(),
                TradingConfig.MIN_PRICE_UNITS.get());
        int buybackUnits = PricingService.buyToSellVss(sellUnits, TradingConfig.SELL_FEE.get());
        PaymentPacker.PackedPayment sellPacked = PaymentPacker.packBarter(sellUnits);
        PaymentPacker.PackedPayment buybackPacked = PaymentPacker.packSell(buybackUnits);
        lastSuggestion = SuggestedPayment.lc(sellUnits, buybackUnits, cost.score(), sellPacked, buybackPacked);
        sellPriceBox.setValue(Integer.toString(sellPacked.paidVss() > 0 ? sellPacked.paidVss() : sellUnits));
        buybackPriceBox.setValue(Integer.toString(
                buybackPacked.paidVss() > 0 ? buybackPacked.paidVss() : buybackUnits));
        previewSellPacked = sellPacked;
        previewBuybackPacked = buybackPacked;
        statusPaymentIcons = List.of();
        MCTradingPartners.LOGGER.info(
                "Suggest item={} CA={} sell_units={} buyback_units={}",
                itemId, cost.score(), sellUnits, buybackUnits);
        notifyStatus(Component.translatable(lastSuggestion.summaryKey(), lastSuggestion.summaryArgs()));
    }

    private void listSelected(TradeSide side) {
        boolean buyback = side == TradeSide.BUYBACK;
        EditBox priceBox = buyback ? buybackPriceBox : sellPriceBox;
        MCTradingPartners.LOGGER.info(
                "List clicked side={} shopLoaded={} selectedEmpty={} priceText='{}' categoryText='{}'",
                side, session.currentShop() != null, selectedStack.isEmpty(),
                priceBox.getValue(), categoryCombo.getValue());
        if (session.currentShop() == null || session.shopId() == null || session.shopId().isBlank()) {
            notifyStatus(Component.translatable("mctradingpartners.status.need_shop"));
            return;
        }
        if (selectedStack.isEmpty()) {
            notifyStatus(Component.translatable("mctradingpartners.status.select_item_first"));
            return;
        }

        String category = categoryCombo.getValue().trim();
        if (category.isEmpty()) {
            category = TagCategoryRules.suggest(selectedStack).categoryName();
        }

        int units;
        try {
            units = Integer.parseInt(priceBox.getValue().trim());
        } catch (NumberFormatException e) {
            refreshSuggestion();
            if (lastSuggestion == null) {
                notifyStatus(Component.translatable("mctradingpartners.status.invalid_price"));
                return;
            }
            units = buyback ? lastSuggestion.buybackUnits() : lastSuggestion.sellUnits();
        }
        PaymentPacker.PackedPayment packed = buyback ? PaymentPacker.packSell(units) : PaymentPacker.packBarter(units);
        if (packed.tiers().isEmpty()) {
            notifyStatus(Component.translatable("mctradingpartners.status.barter_empty"));
            return;
        }

        try {
            TagCategoryRules.Suggestion suggestion = TagCategoryRules.suggest(selectedStack);
            ShopListingService.ListResult result = buyback
                    ? ShopListingService.listBuyback(
                            session.currentShop(), selectedStack, category,
                            suggestion.iconItemId(), units, packed)
                    : ShopListingService.listSell(
                            session.currentShop(), selectedStack, category,
                            suggestion.iconItemId(), units, packed);
            if (session.scope() == ShopScope.SYSTEM
                    && !buyback
                    && result.offer().supply() == SupplyMode.PHYSICAL) {
                result.offer().setSupply(SupplyMode.STATIC);
            }
            session.markDirty();
            for (int i = 0; i < session.currentShop().categories().size(); i++) {
                if (session.currentShop().categories().get(i) == result.category()) {
                    session.setSelectedCategoryIndex(i);
                    break;
                }
            }
            refreshCategoryCandidates();
            MCTradingPartners.LOGGER.info(
                    "Listed item={} side={} units={} updated={} shop={}",
                    BuiltInRegistries.ITEM.getKey(selectedStack.getItem()),
                    side, units, result.updatedExisting(),
                    session.shopLabel());
            statusPaymentIcons = PaymentRender.paymentStacks(result.offer());
            String statusKey = result.updatedExisting()
                    ? (buyback
                            ? "mctradingpartners.status.updated_buyback"
                            : "mctradingpartners.status.updated_sell")
                    : (buyback
                            ? "mctradingpartners.status.listed_buyback"
                            : "mctradingpartners.status.listed_sell");
            notifyStatus(Component.translatable(
                    statusKey,
                    BuiltInRegistries.ITEM.getKey(selectedStack.getItem()).toString(),
                    PaymentRender.shortSummary(result.offer()),
                    result.category().name()));
        } catch (ShopListingService.ListingException e) {
            statusPaymentIcons = List.of();
            notifyStatus(Component.translatable(e.messageKey, e.args));
            MCTradingPartners.LOGGER.warn("List rejected: {}", e.messageKey);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (categoryCombo != null && categoryCombo.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (super.mouseClicked(mouseX, mouseY, button)) {
            MCTradingPartners.LOGGER.info(
                    "UI click handled by widget first x={} y={} button={}", mouseX, mouseY, button);
            return true;
        }
        if (categoryCombo != null && categoryCombo.isOpen()) {
            return false;
        }
        int listTop = LIST_TOP;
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
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (categoryCombo != null && categoryCombo.mouseScrolled(mouseX, mouseY, scrollY)) {
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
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

        graphics.drawString(this.font,
                Component.translatable("mctradingpartners.label.target_type",
                        Component.translatable("mctradingpartners.type.lc")),
                this.width / 2 - 160, 32, 0xA0A0A0, false);

        graphics.drawString(this.font,
                session.dirty()
                        ? Component.translatable("mctradingpartners.label.dirty")
                        : Component.translatable("mctradingpartners.label.clean"),
                this.width / 2 + 130, 24, session.dirty() ? 0xFFAA00 : 0x66FF66, false);

        int cx = this.width / 2;
        graphics.drawString(this.font, Component.translatable("mctradingpartners.field.category"),
                cx - 160, FORM_LABEL_Y, 0x808080, false);
        graphics.drawString(this.font, Component.translatable("mctradingpartners.field.sell_price"),
                cx - 24, FORM_LABEL_Y, 0x808080, false);
        graphics.drawString(this.font, Component.translatable("mctradingpartners.field.buyback_price"),
                cx + 54, FORM_LABEL_Y, 0x808080, false);

        int listTop = LIST_TOP;
        int listBottom = EditorUiLayout.statusTop(this.height, FOOTER_ROWS) - 4;
        graphics.drawString(this.font,
                Component.translatable("mctradingpartners.label.results", searchHits.size()),
                this.width / 2 - 160, listTop - 12, 0xA0A0A0, false);
        int rowHeight = 18;
        int listLeft = this.width / 2 - 160;
        int maxRows = Math.min(searchHits.size(), Math.max(0, (listBottom - listTop) / rowHeight));
        boolean comboOpen = categoryCombo != null && categoryCombo.isOpen();
        int hoveredRow = -1;
        for (int i = 0; i < maxRows; i++) {
            ItemStack stack = searchHits.get(i);
            int y = listTop + i * rowHeight;
            if (comboOpen && categoryCombo.overlapsDropdown(listLeft, y, 300, rowHeight)) {
                continue;
            }
            int color = i == selectedHit ? 0xFFFF55 : 0xE0E0E0;
            graphics.renderItem(stack, listLeft, y);
            String name = stack.getHoverName().getString();
            graphics.drawString(this.font, this.font.plainSubstrByWidth(name, 280),
                    listLeft + 20, y + 5, color, false);
            if (!comboOpen
                    && mouseX >= listLeft && mouseX <= listLeft + 300
                    && mouseY >= y && mouseY < y + rowHeight) {
                hoveredRow = i;
            }
        }
        if (hoveredRow >= 0 && hoveredRow < searchHits.size()) {
            String id = BuiltInRegistries.ITEM.getKey(searchHits.get(hoveredRow).getItem()).toString();
            graphics.renderTooltip(this.font, Component.literal(id), mouseX, mouseY);
        }

        if (!selectedStack.isEmpty()) {
            graphics.renderItem(selectedStack, this.width / 2 + 210, SEARCH_Y);
        }
        if (previewSellPacked != null || previewBuybackPacked != null) {
            PaymentRender.renderDualPacked(
                    graphics, this.font, previewSellPacked, previewBuybackPacked,
                    this.width / 2 + 132, FORM_FIELD_Y + 22);
        }

        if (categoryCombo != null) {
            graphics.pose().pushPose();
            graphics.pose().translate(0.0F, 0.0F, 400.0F);
            categoryCombo.renderDropdown(graphics, mouseX, mouseY);
            graphics.pose().popPose();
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

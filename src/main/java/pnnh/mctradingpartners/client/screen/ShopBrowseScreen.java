package pnnh.mctradingpartners.client.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import pnnh.mctradingpartners.MCTradingPartners;
import pnnh.mctradingpartners.network.RequestShopListPayload;
import pnnh.mctradingpartners.shop.ShopListingService;
import pnnh.mctradingpartners.shop.model.QuotaMode;
import pnnh.mctradingpartners.shop.model.ShopCategory;
import pnnh.mctradingpartners.shop.model.ShopOffer;
import pnnh.mctradingpartners.shop.model.SupplyMode;
import pnnh.mctradingpartners.shop.model.TradeSide;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Primary shop browser: categories and LC offers, then Add → listing screen.
 * Shop body comes from server open payload (no local file authority).
 */
public class ShopBrowseScreen extends Screen {
    private static final int FOOTER_ROWS = EditorUiLayout.DEFAULT_ROWS;
    private static final int OFFER_ROW_H = 20;
    private static final int FIELD_ROW_H = 22;

    private final ShopEditorSession session;
    private final List<BoundField> boundFields = new ArrayList<>();

    private EditBox shopBox;
    private String status = "";
    private int offerScroll;
    private boolean shopBootstrapped;
    private boolean suppressFieldWrite;

    /** Left-click selection. Cycle and number boxes bind only to this id. */
    private String selectedOfferId;

    private String contextOfferId;
    private int contextMenuX;
    private int contextMenuY;
    private boolean contextMenuOpen;

    public ShopBrowseScreen(ShopEditorSession session) {
        super(Component.translatable("mctradingpartners.screen.browse.title"));
        this.session = session;
    }

    public ShopEditorSession session() {
        return session;
    }

    @Override
    protected void init() {
        boundFields.clear();
        int cx = this.width / 2;
        int shopBoxWidth = Math.min(280, Math.max(120, this.width - 200));
        shopBox = new EditBox(this.font, cx - shopBoxWidth / 2, 20, shopBoxWidth, 20,
                Component.translatable("mctradingpartners.field.shop"));
        shopBox.setMaxLength(256);
        shopBox.setEditable(false);
        addRenderableWidget(shopBox);

        addRenderableWidget(net.minecraft.client.gui.components.Button.builder(
                        Component.translatable("mctradingpartners.button.add"), b -> openAdd())
                .bounds(this.width - 86, 8, 76, 20).build());

        java.util.ArrayList<EditorUiLayout.FooterButton> mid = new java.util.ArrayList<>();
        mid.add(new EditorUiLayout.FooterButton(
                Component.translatable("mctradingpartners.button.clear_category"),
                b -> confirm(
                        Component.translatable("mctradingpartners.confirm.clear_category.title"),
                        Component.translatable("mctradingpartners.confirm.clear_category.body"),
                        this::clearCategory)));
        mid.add(new EditorUiLayout.FooterButton(
                Component.translatable("mctradingpartners.button.cycle_supply"),
                b -> cycleSelectedSupply()));
        EditorUiLayout.addEvenRow(this::addRenderableWidget, this.width,
                EditorUiLayout.buttonRowY(this.height, 1), mid);
        EditorUiLayout.addEvenRow(this::addRenderableWidget, this.width,
                EditorUiLayout.buttonRowY(this.height, 0),
                List.of(
                        new EditorUiLayout.FooterButton(
                                Component.translatable("mctradingpartners.button.save"),
                                b -> confirm(
                                        Component.translatable("mctradingpartners.confirm.save.title"),
                                        Component.translatable("mctradingpartners.confirm.save.body"),
                                        this::save)),
                        new EditorUiLayout.FooterButton(
                                Component.translatable("mctradingpartners.button.close"), b -> onClose())
                ));
        addNumberFields();

        if (!shopBootstrapped) {
            shopBootstrapped = true;
            if (session.currentShop() != null) {
                shopBox.setValue(session.shopLabel());
                int offers = session.currentShop().categories().stream().mapToInt(c -> c.offers().size()).sum();
                notifyStatus(Component.translatable(
                        "mctradingpartners.status.loaded",
                        session.shopLabel(),
                        session.currentShop().categories().size(),
                        offers));
            } else {
                notifyStatus(Component.translatable("mctradingpartners.status.need_shop"));
            }
        } else if (session.currentShop() != null) {
            shopBox.setValue(session.shopLabel());
            if (session.dirty()) {
                notifyStatus(Component.translatable("mctradingpartners.status.memory_dirty_hint"));
            }
        }
    }

    private void confirm(Component title, Component body, Runnable action) {
        if (this.minecraft == null) {
            action.run();
            return;
        }
        this.minecraft.setScreen(new ConfirmScreen(
                ok -> {
                    this.minecraft.setScreen(this);
                    if (ok) {
                        action.run();
                    }
                },
                title,
                body));
    }

    private int fieldRowY() {
        return EditorUiLayout.statusTop(this.height, FOOTER_ROWS) - FIELD_ROW_H - 2;
    }

    private int contentBottom() {
        return fieldRowY() - 4;
    }

    private void openAdd() {
        if (session.currentShop() == null) {
            notifyStatus(Component.translatable("mctradingpartners.status.need_shop"));
            return;
        }
        this.minecraft.setScreen(new ShopListingScreen(this, session, ""));
    }

    private void cycleSelectedSupply() {
        if (session.currentShop() == null) {
            return;
        }
        unfocusNumberFields();
        ShopOffer offer = selectedOffer();
        if (offer == null) {
            notifyStatus(Component.translatable("mctradingpartners.status.select_offer"));
            return;
        }
        if (offer.side() == TradeSide.SELL_TO_PLAYER) {
            SupplyMode next = switch (offer.supply()) {
                case STATIC -> SupplyMode.TIMED;
                case TIMED -> SupplyMode.UNLIMITED;
                case UNLIMITED -> SupplyMode.STATIC;
            };
            offer.setSupply(next);
            if (next == SupplyMode.TIMED && offer.stockCap() < 1) {
                offer.setStockCap(Math.max(1, offer.stock()));
                offer.setRestockPerDay(offer.stockCap());
            }
            if (next == SupplyMode.STATIC && offer.stock() < 0) {
                offer.setStock(0);
            }
            session.markDirty();
            notifyStatus(Component.translatable(
                    "mctradingpartners.status.supply_set",
                    Component.translatable(ShopOfferFieldPlan.modeLangKey(offer))));
        } else {
            QuotaMode next = switch (offer.quotaMode()) {
                case STATIC -> QuotaMode.TIMED;
                case TIMED -> QuotaMode.UNLIMITED;
                case UNLIMITED -> QuotaMode.STATIC;
            };
            offer.setQuotaMode(next);
            if (next == QuotaMode.TIMED && offer.quotaCap() < 1) {
                offer.setQuotaCap(Math.max(1, offer.quota()));
                offer.setRestockPerDay(offer.quotaCap());
            }
            session.markDirty();
            notifyStatus(Component.translatable(
                    "mctradingpartners.status.quota_mode_set",
                    Component.translatable(ShopOfferFieldPlan.modeLangKey(offer))));
        }
        rebuildNumberFields();
    }

    private void clearCategory() {
        Optional<ShopCategory> cat = session.selectedCategory();
        if (cat.isEmpty()) {
            notifyStatus(Component.translatable("mctradingpartners.status.select_category"));
            return;
        }
        if (ShopListingService.clearCategory(cat.get())) {
            unfocusNumberFields();
            selectedOfferId = null;
            session.markDirty();
            notifyStatus(Component.translatable("mctradingpartners.status.category_cleared", cat.get().name()));
            replaceNumberFields();
        } else {
            notifyStatus(Component.translatable("mctradingpartners.status.category_already_empty"));
        }
    }

    private void save() {
        flushNumberFields();
        try {
            session.saveToServer();
            notifyStatus(Component.translatable("mctradingpartners.status.save_requested", session.shopLabel()));
        } catch (Exception e) {
            notifyStatus(Component.translatable("mctradingpartners.status.save_failed", e.getMessage()));
        }
    }

    private ShopOffer selectedOffer() {
        if (selectedOfferId == null || session.currentShop() == null) {
            return null;
        }
        for (ShopCategory category : session.currentShop().categories()) {
            for (ShopOffer candidate : category.offers()) {
                if (selectedOfferId.equals(candidate.id())) {
                    return candidate;
                }
            }
        }
        return null;
    }

    private void selectOffer(ShopOffer offer) {
        unfocusNumberFields();
        selectedOfferId = offer == null ? null : offer.id();
        replaceNumberFields();
    }

    /** Commit the focused box into the offer that is still selected, then drop focus. */
    private void unfocusNumberFields() {
        GuiEventListener focused = this.getFocused();
        if (focused instanceof EditBox && boundFields.stream().anyMatch(bound -> bound.box == focused)) {
            this.setFocused(null);
        }
    }

    /**
     * Drop and recreate number boxes only. The cycle button is still handling the click,
     * so this does not call {@code rebuildWidgets()}.
     */
    private void rebuildNumberFields() {
        unfocusNumberFields();
        replaceNumberFields();
    }

    private void replaceNumberFields() {
        for (BoundField bound : List.copyOf(boundFields)) {
            this.removeWidget(bound.box);
        }
        boundFields.clear();
        addNumberFields();
    }

    private void addNumberFields() {
        ShopOffer offer = selectedOffer();
        if (offer == null) {
            return;
        }
        List<ShopOfferFieldPlan.Field> fields = ShopOfferFieldPlan.fieldsFor(offer);
        if (fields.isEmpty()) {
            return;
        }
        int y = fieldRowY();
        int x = editorFieldsStartX(offer);
        int right = this.width - 8;
        int each = Math.max(40, (right - x) / fields.size());
        for (ShopOfferFieldPlan.Field field : fields) {
            Component label = Component.translatable(field.langKey());
            int labelW = this.font.width(label) + 4;
            int boxW = Math.max(28, Math.min(56, each - labelW - 6));
            OfferNumberBox box = new OfferNumberBox(this.font, x + labelW, y, boxW, 20, label, field);
            box.setMaxLength(9);
            box.setFilter(ShopOfferFieldPlan::isEditableText);
            box.setValue(ShopOfferFieldPlan.displayText(offer, field));
            box.setHint(Component.translatable(field.hintKey()));
            box.setResponder(text -> commitNumberField(field, text, false));
            addRenderableWidget(box);
            boundFields.add(new BoundField(field, box, x));
            x += labelW + boxW + 8;
            if (x >= right) {
                break;
            }
        }
    }

    private int editorFieldsStartX(ShopOffer offer) {
        return 10 + this.font.width(modeLine(offer)) + 8;
    }

    private static Component modeLine(ShopOffer offer) {
        return Component.translatable(
                "mctradingpartners.label.offer_mode",
                Component.translatable(ShopOfferFieldPlan.modeLangKey(offer)));
    }

    private void commitNumberField(ShopOfferFieldPlan.Field field, String text, boolean revertInvalid) {
        if (suppressFieldWrite) {
            return;
        }
        ShopOffer offer = selectedOffer();
        if (offer == null) {
            return;
        }
        ShopOfferFieldPlan.ApplyResult result = ShopOfferFieldPlan.apply(offer, field, text);
        if (result == ShopOfferFieldPlan.ApplyResult.APPLIED) {
            session.markDirty();
        }
        if (!revertInvalid) {
            return;
        }
        String canonical = ShopOfferFieldPlan.displayText(offer, field);
        if (result == ShopOfferFieldPlan.ApplyResult.REJECTED || !canonical.equals(text == null ? "" : text.trim())) {
            restoreField(field, canonical);
        }
    }

    private void restoreField(ShopOfferFieldPlan.Field field, String canonical) {
        for (BoundField bound : boundFields) {
            if (bound.field == field) {
                suppressFieldWrite = true;
                bound.box.setValue(canonical);
                suppressFieldWrite = false;
                return;
            }
        }
    }

    private void flushNumberFields() {
        for (BoundField bound : boundFields) {
            commitNumberField(bound.field, bound.box.getValue(), true);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (contextMenuOpen) {
            if (button == 0 && hitContextRemove(mouseX, mouseY)) {
                String offerId = contextOfferId;
                contextMenuOpen = false;
                contextOfferId = null;
                confirm(
                        Component.translatable("mctradingpartners.confirm.remove.title"),
                        Component.translatable("mctradingpartners.confirm.remove.body"),
                        () -> removeOfferById(offerId));
                return true;
            }
            contextMenuOpen = false;
            contextOfferId = null;
        }
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (session.currentShop() == null) {
            return false;
        }
        int listTop = 55;
        int catWidth = 160;
        int catLeft = 10;
        int cats = session.currentShop().categories().size();
        int maxCatRows = Math.min(cats, Math.max(0, (contentBottom() - listTop) / 14));
        for (int i = 0; i < maxCatRows; i++) {
            int y = listTop + i * 14;
            if (mouseX >= catLeft && mouseX <= catLeft + catWidth && mouseY >= y && mouseY < y + 14) {
                boolean changed = session.selectedCategoryIndex() != i;
                session.setSelectedCategoryIndex(i);
                offerScroll = 0;
                contextMenuOpen = false;
                if (changed) {
                    unfocusNumberFields();
                    selectedOfferId = null;
                    replaceNumberFields();
                }
                return true;
            }
        }
        Optional<ShopOffer> hit = offerAt(mouseX, mouseY);
        if (hit.isPresent() && button == 1) {
            contextOfferId = hit.get().id();
            contextMenuX = (int) mouseX;
            contextMenuY = (int) mouseY;
            contextMenuOpen = true;
            return true;
        }
        if (hit.isPresent() && button == 0) {
            selectOffer(hit.get());
            return true;
        }
        return false;
    }

    private Optional<ShopOffer> offerAt(double mouseX, double mouseY) {
        Optional<ShopCategory> selected = session.selectedCategory();
        if (selected.isEmpty()) {
            return Optional.empty();
        }
        int listTop = 55;
        int bottom = contentBottom();
        int maxRows = Math.max(0, (bottom - listTop) / OFFER_ROW_H);
        var offers = selected.get().offers();
        int start = Math.min(offerScroll, Math.max(0, offers.size() - maxRows));
        for (int i = 0; i < maxRows && start + i < offers.size(); i++) {
            int y = listTop + i * OFFER_ROW_H;
            if (mouseX >= 180 && mouseX <= this.width - 10 && mouseY >= y && mouseY < y + OFFER_ROW_H) {
                return Optional.of(offers.get(start + i));
            }
        }
        return Optional.empty();
    }

    private boolean hitContextRemove(double mouseX, double mouseY) {
        int w = 72;
        int h = 16;
        return mouseX >= contextMenuX && mouseX <= contextMenuX + w
                && mouseY >= contextMenuY && mouseY <= contextMenuY + h;
    }

    private void removeOfferById(String offerId) {
        if (session.currentShop() == null || offerId == null) {
            return;
        }
        unfocusNumberFields();
        boolean removed = ShopListingService.removeByOfferId(session.currentShop(), offerId);
        if (removed) {
            if (offerId.equals(selectedOfferId)) {
                selectedOfferId = null;
            }
            session.markDirty();
            notifyStatus(Component.translatable("mctradingpartners.status.removed_merchant"));
            replaceNumberFields();
        } else {
            notifyStatus(Component.translatable("mctradingpartners.status.not_listed", offerId));
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0) {
            offerScroll = Math.max(0, offerScroll - (int) Math.signum(scrollY));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 6, 0xFFFFFF);
        graphics.drawString(this.font, Component.translatable("mctradingpartners.label.shop"),
                Math.max(8, this.width / 2 - 200), 24, 0xA0A0A0, false);
        graphics.drawString(this.font,
                session.dirty()
                        ? Component.translatable("mctradingpartners.label.dirty")
                        : Component.translatable("mctradingpartners.label.clean"),
                Math.min(this.width - 50, this.width / 2 + 150), 24,
                session.dirty() ? 0xFFAA00 : 0x66FF66, false);

        int listTop = 55;
        int bottom = contentBottom();
        graphics.drawString(this.font, Component.translatable("mctradingpartners.label.categories"),
                10, listTop - 12, 0xA0A0A0, false);
        graphics.drawString(this.font, Component.translatable("mctradingpartners.label.merchants"),
                180, listTop - 12, 0xA0A0A0, false);

        if (session.currentShop() != null) {
            var cats = session.currentShop().categories();
            int maxCatRows = Math.min(cats.size(), Math.max(0, (bottom - listTop) / 14));
            for (int i = 0; i < maxCatRows; i++) {
                ShopCategory cat = cats.get(i);
                int y = listTop + i * 14;
                int color = i == session.selectedCategoryIndex() ? 0xFFFF55 : 0xE0E0E0;
                String line = cat.name() + " [LC] (" + cat.offers().size() + ")";
                graphics.drawString(this.font, this.font.plainSubstrByWidth(line, 160), 10, y, color, false);
            }

            Optional<ShopCategory> selected = session.selectedCategory();
            if (selected.isPresent()) {
                var offers = selected.get().offers();
                int maxRows = Math.max(0, (bottom - listTop) / OFFER_ROW_H);
                int start = Math.min(offerScroll, Math.max(0, offers.size() - maxRows));
                offerScroll = start;
                int nameMax = Math.max(60, Math.min(160, this.width - 360));
                for (int i = 0; i < maxRows && start + i < offers.size(); i++) {
                    ShopOffer offer = offers.get(start + i);
                    int y = listTop + i * OFFER_ROW_H;
                    boolean rowSelected = offer.id().equals(selectedOfferId);
                    if (rowSelected) {
                        graphics.fill(176, y, this.width - 8, y + OFFER_ROW_H - 1, 0x80505020);
                    }
                    ItemStack result = PaymentRender.stackOf(offer.itemId(), offer.count());
                    if (!result.isEmpty()) {
                        graphics.renderItem(result, 180, y + 1);
                    }
                    String sideTag = tradeSideLabel(offer.side());
                    int tagColor = offer.side() == TradeSide.BUYBACK ? 0x66CCFF : 0xFFCC66;
                    graphics.drawString(this.font, sideTag, 200, y + 6, tagColor, false);
                    String name = result.isEmpty() ? offer.itemId() : result.getHoverName().getString();
                    String mode = Component.translatable(ShopOfferFieldPlan.modeLangKey(offer)).getString();
                    name = name + " [" + mode + "]";
                    int nameX = 220;
                    graphics.drawString(this.font, this.font.plainSubstrByWidth(name, nameMax),
                            nameX, y + 6, rowSelected ? 0xFFFF55 : 0xE0E0E0, false);
                    int payX = nameX + nameMax + 12;
                    graphics.drawString(this.font, "→", payX, y + 6, 0x808080, false);
                    PaymentRender.renderOfferPayment(graphics, this.font, offer, payX + 14, y + 1);
                }
            }
        }

        renderOfferEditor(graphics);

        if (contextMenuOpen) {
            int w = 72;
            int h = 16;
            graphics.fill(contextMenuX - 1, contextMenuY - 1, contextMenuX + w + 1, contextMenuY + h + 1, 0xFF404050);
            graphics.fill(contextMenuX, contextMenuY, contextMenuX + w, contextMenuY + h, 0xEE181820);
            graphics.drawString(this.font,
                    Component.translatable("mctradingpartners.menu.remove").getString(),
                    contextMenuX + 6, contextMenuY + 4, 0xFFFFFF, false);
        }

        EditorUiLayout.drawStatusBand(graphics, this.font, this.width, this.height, FOOTER_ROWS, status);
    }

    private void renderOfferEditor(GuiGraphics graphics) {
        int y = fieldRowY() + 6;
        ShopOffer offer = selectedOffer();
        if (offer == null) {
            graphics.drawString(this.font,
                    Component.translatable("mctradingpartners.label.select_offer_fields"),
                    10, y, 0xA0A0A0, false);
            return;
        }
        graphics.drawString(this.font, modeLine(offer), 10, y, 0xFFFFFF, false);
        for (BoundField bound : boundFields) {
            graphics.drawString(this.font,
                    Component.translatable(bound.field.langKey()),
                    bound.labelX, y, 0xC0C0C0, false);
        }
    }

    private static String tradeSideLabel(TradeSide side) {
        return side == TradeSide.BUYBACK
                ? Component.translatable("mctradingpartners.label.trade_buyback").getString()
                : Component.translatable("mctradingpartners.label.trade_sell").getString();
    }

    private void notifyStatus(Component message) {
        this.status = message.getString();
        MCTradingPartners.LOGGER.info("UI status: {}", this.status);
    }

    @Override
    public void onClose() {
        RequestShopListPayload.send();
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private final class OfferNumberBox extends EditBox {
        private final ShopOfferFieldPlan.Field field;

        private OfferNumberBox(
                Font font,
                int x,
                int y,
                int width,
                int height,
                Component message,
                ShopOfferFieldPlan.Field field
        ) {
            super(font, x, y, width, height, message);
            this.field = field;
        }

        @Override
        public void setFocused(boolean focused) {
            boolean was = this.isFocused();
            super.setFocused(focused);
            if (was && !focused) {
                commitNumberField(this.field, this.getValue(), true);
            }
        }
    }

    private record BoundField(ShopOfferFieldPlan.Field field, EditBox box, int labelX) {
    }
}

package pnnh.mctradingpartners.client.screen;

import java.util.List;
import java.util.Optional;

import pnnh.mctradingpartners.MCTradingPartners;
import pnnh.mctradingpartners.network.RequestShopListPayload;
import pnnh.mctradingpartners.shop.ShopListingService;
import pnnh.mctradingpartners.shop.ShopScope;
import pnnh.mctradingpartners.shop.model.QuotaMode;
import pnnh.mctradingpartners.shop.model.ShopCategory;
import pnnh.mctradingpartners.shop.model.ShopOffer;
import pnnh.mctradingpartners.shop.model.SupplyMode;
import pnnh.mctradingpartners.shop.model.TradeSide;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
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

    private final ShopEditorSession session;

    private EditBox shopBox;
    private String status = "";
    private int offerScroll;
    private boolean shopBootstrapped;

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
        if (session.scope() == ShopScope.SYSTEM) {
            mid.add(new EditorUiLayout.FooterButton(
                    Component.translatable("mctradingpartners.button.cycle_supply"),
                    b -> cycleSelectedSupply()));
        }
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

        if (!shopBootstrapped) {
            shopBootstrapped = true;
            if (session.currentShop() != null) {
                shopBox.setValue(session.shopLabel());
                int offers = session.currentShop().categories().stream().mapToInt(c -> c.offers().size()).sum();
                notifyStatus(Component.translatable(
                        "mctradingpartners.status.loaded",
                        session.shopLabel(),
                        session.currentShop().categories().size(),
                        offers,
                        session.scope().wire()));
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

    private int contentBottom() {
        return EditorUiLayout.statusTop(this.height, FOOTER_ROWS) - 4;
    }

    private void openAdd() {
        if (session.currentShop() == null) {
            notifyStatus(Component.translatable("mctradingpartners.status.need_shop"));
            return;
        }
        this.minecraft.setScreen(new ShopListingScreen(this, session, ""));
    }

    private void cycleSelectedSupply() {
        if (session.scope() != ShopScope.SYSTEM || session.currentShop() == null) {
            return;
        }
        ShopOffer offer = null;
        if (contextOfferId != null) {
            for (ShopCategory category : session.currentShop().categories()) {
                for (ShopOffer candidate : category.offers()) {
                    if (candidate.id().equals(contextOfferId)) {
                        offer = candidate;
                        break;
                    }
                }
            }
        }
        if (offer == null) {
            Optional<ShopCategory> selected = session.selectedCategory();
            if (selected.isPresent() && !selected.get().offers().isEmpty()) {
                offer = selected.get().offers().get(0);
            }
        }
        if (offer == null) {
            notifyStatus(Component.translatable("mctradingpartners.status.select_offer"));
            return;
        }
        if (offer.side() == TradeSide.SELL_TO_PLAYER) {
            if (!offer.stacks().isEmpty()) {
                notifyStatus(Component.translatable("mctradingpartners.status.physical_stock_must_clear"));
                return;
            }
            SupplyMode next = switch (offer.supply()) {
                case STATIC -> SupplyMode.TIMED;
                case TIMED -> SupplyMode.UNLIMITED;
                case UNLIMITED, PHYSICAL -> SupplyMode.STATIC;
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
            notifyStatus(Component.translatable("mctradingpartners.status.supply_set", next.wire()));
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
            notifyStatus(Component.translatable("mctradingpartners.status.quota_mode_set", next.wire()));
        }
    }

    private void clearCategory() {
        Optional<ShopCategory> cat = session.selectedCategory();
        if (cat.isEmpty()) {
            notifyStatus(Component.translatable("mctradingpartners.status.select_category"));
            return;
        }
        if (ShopListingService.clearCategory(cat.get())) {
            session.markDirty();
            notifyStatus(Component.translatable("mctradingpartners.status.category_cleared", cat.get().name()));
        } else {
            notifyStatus(Component.translatable("mctradingpartners.status.category_already_empty"));
        }
    }

    private void save() {
        try {
            session.saveToServer();
            notifyStatus(Component.translatable("mctradingpartners.status.save_requested", session.shopLabel()));
        } catch (Exception e) {
            notifyStatus(Component.translatable("mctradingpartners.status.save_failed", e.getMessage()));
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
            if (button == 0 && super.mouseClicked(mouseX, mouseY, button)) {
                return true;
            }
        } else if (super.mouseClicked(mouseX, mouseY, button)) {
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
                session.setSelectedCategoryIndex(i);
                offerScroll = 0;
                contextMenuOpen = false;
                return true;
            }
        }
        if (button == 1) {
            Optional<ShopOffer> hit = offerAt(mouseX, mouseY);
            if (hit.isPresent()) {
                contextOfferId = hit.get().id();
                contextMenuX = (int) mouseX;
                contextMenuY = (int) mouseY;
                contextMenuOpen = true;
                return true;
            }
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
        boolean removed = ShopListingService.removeByOfferId(session.currentShop(), offerId);
        if (removed) {
            session.markDirty();
            notifyStatus(Component.translatable("mctradingpartners.status.removed_merchant"));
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
                    ItemStack result = PaymentRender.stackOf(offer.itemId(), offer.count());
                    if (!result.isEmpty()) {
                        graphics.renderItem(result, 180, y + 1);
                    }
                    String sideTag = tradeSideLabel(offer.side());
                    int tagColor = offer.side() == TradeSide.BUYBACK ? 0x66CCFF : 0xFFCC66;
                    graphics.drawString(this.font, sideTag, 200, y + 6, tagColor, false);
                    String name = result.isEmpty() ? offer.itemId() : result.getHoverName().getString();
                    if (session.scope() == ShopScope.SYSTEM) {
                        String mode = offer.side() == TradeSide.BUYBACK
                                ? offer.quotaMode().wire()
                                : offer.supply().wire();
                        name = name + " [" + mode + "]";
                    }
                    int nameX = 220;
                    graphics.drawString(this.font, this.font.plainSubstrByWidth(name, nameMax),
                            nameX, y + 6, 0xE0E0E0, false);
                    int payX = nameX + nameMax + 12;
                    graphics.drawString(this.font, "→", payX, y + 6, 0x808080, false);
                    PaymentRender.renderOfferPayment(graphics, this.font, offer, payX + 14, y + 1);
                }
            }
        }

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
        RequestShopListPayload.send(session.listReturnScope(), session.listReturnOwnerUuid());
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

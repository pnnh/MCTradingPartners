package pnnh.mctradingpartners.client.screen;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import com.viscriptshop.gui.data.CategoryInfo;
import com.viscriptshop.gui.data.MerchantInfo;

import pnnh.mctradingpartners.MCTradingPartners;
import pnnh.mctradingpartners.shop.ShopFileService;
import pnnh.mctradingpartners.shop.ShopListingService;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Primary shop browser: categories, merchants, settlement type, then Add → listing screen.
 */
public class ShopBrowseScreen extends Screen {
    private static final int FOOTER_ROWS = EditorUiLayout.DEFAULT_ROWS;
    private static final int MERCHANT_ROW_H = 20;

    private final String initialShopId;
    private final ShopEditorSession session = new ShopEditorSession();

    private EditBox shopBox;
    private String status = "";
    private int merchantScroll;
    /** Avoid reloading .shop from disk when returning from the listing screen (would wipe in-memory List). */
    private boolean shopBootstrapped;

    private String contextMerchantId;
    private int contextMenuX;
    private int contextMenuY;
    private boolean contextMenuOpen;

    public ShopBrowseScreen(String initialShopId) {
        super(Component.translatable("mctradingpartners.screen.browse.title"));
        this.initialShopId = initialShopId == null ? "" : initialShopId.trim();
    }

    public ShopEditorSession session() {
        return session;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int shopBoxWidth = Math.min(240, Math.max(120, this.width - 280));
        shopBox = new EditBox(this.font, cx - shopBoxWidth / 2, 20, shopBoxWidth, 20,
                Component.translatable("mctradingpartners.field.shop"));
        shopBox.setMaxLength(256);
        addRenderableWidget(shopBox);

        addRenderableWidget(net.minecraft.client.gui.components.Button.builder(Component.literal("<"), b -> cycleShop(-1))
                .bounds(cx - shopBoxWidth / 2 - 40, 20, 30, 20).build());
        addRenderableWidget(net.minecraft.client.gui.components.Button.builder(Component.literal(">"), b -> cycleShop(1))
                .bounds(cx + shopBoxWidth / 2 + 10, 20, 30, 20).build());
        addRenderableWidget(net.minecraft.client.gui.components.Button.builder(
                        Component.translatable("mctradingpartners.button.add"), b -> openAdd())
                .bounds(this.width - 86, 8, 76, 20).build());

        EditorUiLayout.addEvenRow(this::addRenderableWidget, this.width,
                EditorUiLayout.buttonRowY(this.height, 1),
                List.of(
                        new EditorUiLayout.FooterButton(
                                Component.translatable("mctradingpartners.button.toggle_type"),
                                b -> confirm(
                                        Component.translatable("mctradingpartners.confirm.toggle_type.title"),
                                        Component.translatable("mctradingpartners.confirm.toggle_type.body"),
                                        this::toggleType)),
                        new EditorUiLayout.FooterButton(
                                Component.translatable("mctradingpartners.button.clear_category"),
                                b -> confirm(
                                        Component.translatable("mctradingpartners.confirm.clear_category.title"),
                                        Component.translatable("mctradingpartners.confirm.clear_category.body"),
                                        this::clearCategory))
                ));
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
                                Component.translatable("mctradingpartners.button.upload"),
                                b -> confirm(
                                        Component.translatable("mctradingpartners.confirm.upload.title"),
                                        Component.translatable("mctradingpartners.confirm.upload.body"),
                                        this::upload)),
                        new EditorUiLayout.FooterButton(
                                Component.translatable("mctradingpartners.button.reload"),
                                b -> confirm(
                                        Component.translatable("mctradingpartners.confirm.reload.title"),
                                        Component.translatable("mctradingpartners.confirm.reload.body"),
                                        this::reload)),
                        new EditorUiLayout.FooterButton(
                                Component.translatable("mctradingpartners.button.close"), b -> onClose())
                ));

        if (!shopBootstrapped) {
            MCTradingPartners.LOGGER.info(
                    "ShopBrowseScreen open initialShopId='{}' shopRoot={}",
                    initialShopId, ShopFileService.shopRoot().toAbsolutePath());
            try {
                String err = session.loadInitial(initialShopId);
                shopBootstrapped = true;
                if (err != null) {
                    notifyStatus(Component.translatable(err, initialShopId));
                } else if (session.currentHandle() != null) {
                    shopBox.setValue(session.currentHandle().relativeId());
                    ShopFileService.ShopSnapshot snap = ShopFileService.snapshot(
                            session.currentHandle(), session.currentShop());
                    if (session.dirty()) {
                        notifyStatus(Component.translatable("mctradingpartners.status.exchange_stripped"));
                    } else {
                        notifyStatus(Component.translatable(
                                "mctradingpartners.status.loaded",
                                session.currentHandle().relativeId(),
                                snap.categories(), snap.merchants(), snap.fileBytes()));
                    }
                }
            } catch (IOException e) {
                MCTradingPartners.LOGGER.error("Failed to open shop browser", e);
                notifyStatus(Component.translatable("mctradingpartners.status.load_failed", e.getMessage()));
            }
        } else if (session.currentHandle() != null) {
            shopBox.setValue(session.currentHandle().relativeId());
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

    private void cycleShop(int delta) {
        Runnable go = () -> {
            try {
                session.cycleShop(delta);
                shopBox.setValue(session.currentHandle().relativeId());
                merchantScroll = 0;
                if (session.dirty()) {
                    notifyStatus(Component.translatable("mctradingpartners.status.exchange_stripped"));
                } else {
                    notifyStatus(Component.translatable("mctradingpartners.status.loaded_short",
                            session.currentHandle().relativeId()));
                }
            } catch (IOException e) {
                notifyStatus(Component.translatable("mctradingpartners.status.no_shops"));
            }
        };
        if (session.dirty()) {
            confirm(
                    Component.translatable("mctradingpartners.confirm.discard.title"),
                    Component.translatable("mctradingpartners.confirm.discard.body"),
                    go);
        } else {
            go.run();
        }
    }

    private void toggleType() {
        Optional<CategoryInfo> cat = session.selectedCategory();
        if (cat.isEmpty()) {
            notifyStatus(Component.translatable("mctradingpartners.status.select_category"));
            return;
        }
        CategoryInfo.ShopType next = cat.get().getShopType() == CategoryInfo.ShopType.CURRENCY
                ? CategoryInfo.ShopType.ITEM_FOR_ITEM
                : CategoryInfo.ShopType.CURRENCY;
        try {
            ShopListingService.setCategoryShopType(cat.get(), next);
            session.markDirty();
            notifyStatus(Component.translatable(
                    "mctradingpartners.status.type_switched",
                    cat.get().getName(),
                    typeLabel(next)));
        } catch (ShopListingService.ListingException e) {
            notifyStatus(Component.translatable(e.messageKey, e.args));
        }
    }

    private void clearCategory() {
        Optional<CategoryInfo> cat = session.selectedCategory();
        if (cat.isEmpty()) {
            notifyStatus(Component.translatable("mctradingpartners.status.select_category"));
            return;
        }
        if (ShopListingService.clearCategory(cat.get())) {
            session.markDirty();
            notifyStatus(Component.translatable("mctradingpartners.status.category_cleared", cat.get().getName()));
        } else {
            notifyStatus(Component.translatable("mctradingpartners.status.category_already_empty"));
        }
    }

    private void save() {
        try {
            session.saveLocal();
            notifyStatus(Component.translatable(
                    "mctradingpartners.status.saved",
                    session.currentHandle().file().toAbsolutePath().toString()));
        } catch (IOException e) {
            notifyStatus(Component.translatable("mctradingpartners.status.save_failed", e.getMessage()));
        }
    }

    private void upload() {
        try {
            session.upload();
            notifyStatus(Component.translatable(
                    "mctradingpartners.status.upload_requested",
                    session.currentHandle().relativeId()));
        } catch (IOException e) {
            notifyStatus(Component.translatable("mctradingpartners.status.need_shop"));
        }
    }

    private void reload() {
        try {
            if (session.currentHandle() == null) {
                session.loadFromId(shopBox.getValue());
            } else {
                session.reloadFromDisk();
            }
            shopBox.setValue(session.currentHandle().relativeId());
            if (session.dirty()) {
                notifyStatus(Component.translatable("mctradingpartners.status.exchange_stripped"));
            } else {
                notifyStatus(Component.translatable("mctradingpartners.status.reloaded"));
            }
        } catch (IOException e) {
            notifyStatus(Component.translatable("mctradingpartners.status.load_failed", e.getMessage()));
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (contextMenuOpen) {
            if (button == 0 && hitContextRemove(mouseX, mouseY)) {
                String merchantId = contextMerchantId;
                contextMenuOpen = false;
                contextMerchantId = null;
                confirm(
                        Component.translatable("mctradingpartners.confirm.remove.title"),
                        Component.translatable("mctradingpartners.confirm.remove.body"),
                        () -> removeMerchantById(merchantId));
                return true;
            }
            contextMenuOpen = false;
            contextMerchantId = null;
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
        int cats = session.currentShop().getCategoryInfos().size();
        int maxCatRows = Math.min(cats, Math.max(0, (contentBottom() - listTop) / 14));
        for (int i = 0; i < maxCatRows; i++) {
            int y = listTop + i * 14;
            if (mouseX >= catLeft && mouseX <= catLeft + catWidth && mouseY >= y && mouseY < y + 14) {
                session.setSelectedCategoryIndex(i);
                merchantScroll = 0;
                contextMenuOpen = false;
                return true;
            }
        }
        if (button == 1) {
            Optional<MerchantInfo> hit = merchantAt(mouseX, mouseY);
            if (hit.isPresent()) {
                contextMerchantId = hit.get().getId();
                contextMenuX = (int) mouseX;
                contextMenuY = (int) mouseY;
                contextMenuOpen = true;
                return true;
            }
        }
        return false;
    }

    private Optional<MerchantInfo> merchantAt(double mouseX, double mouseY) {
        Optional<CategoryInfo> selected = session.selectedCategory();
        if (selected.isEmpty()) {
            return Optional.empty();
        }
        int listTop = 55;
        int bottom = contentBottom();
        int maxRows = Math.max(0, (bottom - listTop) / MERCHANT_ROW_H);
        var merchants = selected.get().getMerchants();
        int start = Math.min(merchantScroll, Math.max(0, merchants.size() - maxRows));
        for (int i = 0; i < maxRows && start + i < merchants.size(); i++) {
            int y = listTop + i * MERCHANT_ROW_H;
            if (mouseX >= 180 && mouseX <= this.width - 10 && mouseY >= y && mouseY < y + MERCHANT_ROW_H) {
                return Optional.of(merchants.get(start + i));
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

    private void removeMerchantById(String merchantId) {
        if (session.currentShop() == null || merchantId == null) {
            return;
        }
        boolean removed = ShopListingService.removeByMerchantId(session.currentShop(), merchantId);
        if (removed) {
            session.markDirty();
            notifyStatus(Component.translatable("mctradingpartners.status.removed_merchant"));
        } else {
            notifyStatus(Component.translatable("mctradingpartners.status.not_listed", merchantId));
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0) {
            merchantScroll = Math.max(0, merchantScroll - (int) Math.signum(scrollY));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (shopBox.isFocused() && (keyCode == 257 || keyCode == 335)) {
            Consumer<Void> load = ignored -> {
                try {
                    session.loadFromId(shopBox.getValue());
                    if (session.dirty()) {
                        notifyStatus(Component.translatable("mctradingpartners.status.exchange_stripped"));
                    } else {
                        notifyStatus(Component.translatable("mctradingpartners.status.loaded_short",
                                session.currentHandle().relativeId()));
                    }
                } catch (IOException e) {
                    notifyStatus(Component.translatable("mctradingpartners.status.shop_not_found", shopBox.getValue()));
                }
            };
            if (session.dirty()) {
                confirm(
                        Component.translatable("mctradingpartners.confirm.discard.title"),
                        Component.translatable("mctradingpartners.confirm.discard.body"),
                        () -> load.accept(null));
            } else {
                load.accept(null);
            }
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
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
                Math.min(this.width - 50, this.width / 2 + 130), 24,
                session.dirty() ? 0xFFAA00 : 0x66FF66, false);

        int listTop = 55;
        int bottom = contentBottom();
        graphics.drawString(this.font, Component.translatable("mctradingpartners.label.categories"),
                10, listTop - 12, 0xA0A0A0, false);
        graphics.drawString(this.font, Component.translatable("mctradingpartners.label.merchants"),
                180, listTop - 12, 0xA0A0A0, false);

        if (session.currentShop() != null) {
            var cats = session.currentShop().getCategoryInfos();
            int maxCatRows = Math.min(cats.size(), Math.max(0, (bottom - listTop) / 14));
            for (int i = 0; i < maxCatRows; i++) {
                CategoryInfo cat = cats.get(i);
                int y = listTop + i * 14;
                int color = i == session.selectedCategoryIndex() ? 0xFFFF55 : 0xE0E0E0;
                String line = cat.getName() + " [" + shortType(cat.getShopType()) + "] ("
                        + cat.getMerchants().size() + ")";
                graphics.drawString(this.font, this.font.plainSubstrByWidth(line, 160), 10, y, color, false);
            }

            Optional<CategoryInfo> selected = session.selectedCategory();
            if (selected.isPresent()) {
                var merchants = selected.get().getMerchants();
                int maxRows = Math.max(0, (bottom - listTop) / MERCHANT_ROW_H);
                int start = Math.min(merchantScroll, Math.max(0, merchants.size() - maxRows));
                merchantScroll = start;
                int nameMax = Math.max(60, Math.min(160, this.width - 360));
                for (int i = 0; i < maxRows && start + i < merchants.size(); i++) {
                    MerchantInfo merchant = merchants.get(start + i);
                    int y = listTop + i * MERCHANT_ROW_H;
                    ItemStack result = merchant.getItemResult();
                    if (!result.isEmpty()) {
                        graphics.renderItem(result, 180, y + 1);
                    }
                    String sideTag = tradeSideLabel(merchant.getTradeType());
                    int tagColor = merchant.getTradeType() == MerchantInfo.TradeType.SELL
                            ? 0x66CCFF : 0xFFCC66;
                    graphics.drawString(this.font, sideTag, 200, y + 6, tagColor, false);
                    String name = result.isEmpty() ? "?" : result.getHoverName().getString();
                    int nameX = 220;
                    graphics.drawString(this.font, this.font.plainSubstrByWidth(name, nameMax),
                            nameX, y + 6, 0xE0E0E0, false);
                    int payX = nameX + nameMax + 12;
                    graphics.drawString(this.font, "→", payX, y + 6, 0x808080, false);
                    PaymentRender.renderMerchantPayment(
                            graphics, this.font, merchant, selected.get().getShopType(),
                            payX + 14, y + 1);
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

    private static String tradeSideLabel(MerchantInfo.TradeType tradeType) {
        return tradeType == MerchantInfo.TradeType.SELL
                ? Component.translatable("mctradingpartners.label.trade_buyback").getString()
                : Component.translatable("mctradingpartners.label.trade_sell").getString();
    }

    private static String shortType(CategoryInfo.ShopType type) {
        return type == CategoryInfo.ShopType.CURRENCY ? "VSS" : "LC";
    }

    private static Component typeLabel(CategoryInfo.ShopType type) {
        return type == CategoryInfo.ShopType.CURRENCY
                ? Component.translatable("mctradingpartners.type.currency")
                : Component.translatable("mctradingpartners.type.barter");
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

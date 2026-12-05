package pnnh.mctradingpartners.client.screen;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

import com.viscriptshop.gui.data.CategoryInfo;
import com.viscriptshop.gui.data.MerchantInfo;

import pnnh.mctradingpartners.MCTradingPartners;
import pnnh.mctradingpartners.shop.ShopFileService;
import pnnh.mctradingpartners.shop.ShopListingService;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Primary shop browser: categories, merchants, settlement type, then Add → listing screen.
 */
public class ShopBrowseScreen extends Screen {
    private static final int FOOTER_ROWS = EditorUiLayout.DEFAULT_ROWS;

    private final String initialShopId;
    private final ShopEditorSession session = new ShopEditorSession();

    private EditBox shopBox;
    private String status = "";
    private int merchantScroll;
    /** Avoid reloading .shop from disk when returning from the listing screen (would wipe in-memory List). */
    private boolean shopBootstrapped;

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

        // Bottom: status band, then category ops, then file ops (equal-width, no overlap).
        EditorUiLayout.addEvenRow(this::addRenderableWidget, this.width,
                EditorUiLayout.buttonRowY(this.height, 1),
                List.of(
                        new EditorUiLayout.FooterButton(
                                Component.translatable("mctradingpartners.button.toggle_type"), b -> toggleType()),
                        new EditorUiLayout.FooterButton(
                                Component.translatable("mctradingpartners.button.clear_category"), b -> clearCategory()),
                        new EditorUiLayout.FooterButton(
                                Component.translatable("mctradingpartners.button.ensure_exchange"), b -> ensureExchange())
                ));
        EditorUiLayout.addEvenRow(this::addRenderableWidget, this.width,
                EditorUiLayout.buttonRowY(this.height, 0),
                List.of(
                        new EditorUiLayout.FooterButton(
                                Component.translatable("mctradingpartners.button.save"), b -> save()),
                        new EditorUiLayout.FooterButton(
                                Component.translatable("mctradingpartners.button.upload"), b -> upload()),
                        new EditorUiLayout.FooterButton(
                                Component.translatable("mctradingpartners.button.reload"), b -> reload()),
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
                    notifyStatus(Component.translatable(
                            "mctradingpartners.status.loaded",
                            session.currentHandle().relativeId(),
                            snap.categories(), snap.merchants(), snap.fileBytes()));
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

    private int contentBottom() {
        return EditorUiLayout.statusTop(this.height, FOOTER_ROWS) - 4;
    }

    private void openAdd() {
        if (session.currentShop() == null) {
            notifyStatus(Component.translatable("mctradingpartners.status.need_shop"));
            return;
        }
        // Add is shop-wide: do not lock the listing form to the browse selection.
        this.minecraft.setScreen(new ShopListingScreen(this, session, ""));
    }

    private void cycleShop(int delta) {
        try {
            session.cycleShop(delta);
            shopBox.setValue(session.currentHandle().relativeId());
            merchantScroll = 0;
            notifyStatus(Component.translatable("mctradingpartners.status.loaded_short",
                    session.currentHandle().relativeId()));
        } catch (IOException e) {
            notifyStatus(Component.translatable("mctradingpartners.status.no_shops"));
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

    private void ensureExchange() {
        if (session.currentShop() == null) {
            notifyStatus(Component.translatable("mctradingpartners.status.need_shop"));
            return;
        }
        int before = session.currentShop().getCategoryInfos().stream()
                .mapToInt(c -> c.getMerchants().size()).sum();
        ShopListingService.ensureCurrencyExchangeCategory(session.currentShop());
        int after = session.currentShop().getCategoryInfos().stream()
                .mapToInt(c -> c.getMerchants().size()).sum();
        if (after != before) {
            session.markDirty();
        }
        for (int i = 0; i < session.currentShop().getCategoryInfos().size(); i++) {
            if (ShopListingService.CURRENCY_EXCHANGE_NAME.equals(
                    session.currentShop().getCategoryInfos().get(i).getName())) {
                session.setSelectedCategoryIndex(i);
                break;
            }
        }
        notifyStatus(Component.translatable("mctradingpartners.status.exchange_ready"));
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
            notifyStatus(Component.translatable("mctradingpartners.status.reloaded"));
        } catch (IOException e) {
            notifyStatus(Component.translatable("mctradingpartners.status.load_failed", e.getMessage()));
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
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
                return true;
            }
        }
        return false;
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
            try {
                session.loadFromId(shopBox.getValue());
                notifyStatus(Component.translatable("mctradingpartners.status.loaded_short",
                        session.currentHandle().relativeId()));
            } catch (IOException e) {
                notifyStatus(Component.translatable("mctradingpartners.status.shop_not_found", shopBox.getValue()));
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
                int rowH = 18;
                int maxRows = Math.max(0, (bottom - listTop) / rowH);
                int start = Math.min(merchantScroll, Math.max(0, merchants.size() - maxRows));
                merchantScroll = start;
                for (int i = 0; i < maxRows && start + i < merchants.size(); i++) {
                    MerchantInfo merchant = merchants.get(start + i);
                    int y = listTop + i * rowH;
                    ItemStack result = merchant.getItemResult();
                    if (!result.isEmpty()) {
                        graphics.renderItem(result, 180, y - 1);
                    }
                    String name = result.isEmpty() ? "?" : result.getHoverName().getString();
                    int nameX = 200;
                    graphics.drawString(this.font, this.font.plainSubstrByWidth(name, 140),
                            nameX, y + 4, 0xE0E0E0, false);
                    int payX = nameX + 148;
                    graphics.drawString(this.font, "→", payX - 12, y + 4, 0x808080, false);
                    PaymentRender.renderMerchantPayment(
                            graphics, this.font, merchant, selected.get().getShopType(), payX, y - 1);
                }
            }
        }

        // Draw after widgets so the status stays in the foreground.
        EditorUiLayout.drawStatusBand(graphics, this.font, this.width, this.height, FOOTER_ROWS, status);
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
        // Do not mirror to chat while the editor is open — chat sits behind the screen.
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

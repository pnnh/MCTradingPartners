package pnnh.mctradingpartners.client.screen;

import java.util.ArrayList;
import java.util.List;

import pnnh.mctradingpartners.MCTradingPartners;
import pnnh.mctradingpartners.network.CreateShopPayload;
import pnnh.mctradingpartners.network.DeleteShopPayload;
import pnnh.mctradingpartners.network.OpenShopFromListPayload;
import pnnh.mctradingpartners.network.OpenShopListPayload;
import pnnh.mctradingpartners.network.RequestShopListPayload;
import pnnh.mctradingpartners.network.TradeActionPayload;
import pnnh.mctradingpartners.shop.ShopIdRules;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Shop list: create / open / delete empty shops for a scope+owner context.
 */
public class ShopListScreen extends Screen {
    private static final int ROW_H = 18;

    private final String scope;
    private final String ownerUuid;
    private List<OpenShopListPayload.Entry> entries;

    private EditBox createBox;
    private String status = "";
    private int scroll;
    private int selected = -1;

    private final boolean trade;

    public boolean isTrade() {
        return trade;
    }

    public ShopListScreen(String scope, String ownerUuid, List<OpenShopListPayload.Entry> entries) {
        this(scope, ownerUuid, entries, false);
    }

    public ShopListScreen(String scope, String ownerUuid, List<OpenShopListPayload.Entry> entries, boolean trade) {
        super(Component.translatable(trade
                ? "mctradingpartners.screen.trade_list.title"
                : "mctradingpartners.screen.list.title"));
        this.scope = scope == null ? "personal" : scope;
        this.ownerUuid = ownerUuid == null ? "" : ownerUuid;
        this.entries = new ArrayList<>(entries == null ? List.of() : entries);
        this.trade = trade;
    }

    public void replaceEntries(List<OpenShopListPayload.Entry> next) {
        this.entries = new ArrayList<>(next == null ? List.of() : next);
        this.selected = -1;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        if (!trade) {
            createBox = new EditBox(this.font, cx - 160, this.height - 52, 160, 20,
                    Component.translatable("mctradingpartners.field.new_shop_id"));
            createBox.setMaxLength(64);
            createBox.setHint(Component.translatable("mctradingpartners.field.new_shop_id_hint"));
            addRenderableWidget(createBox);
            addRenderableWidget(Button.builder(Component.translatable("mctradingpartners.button.create_shop"), b -> createShop())
                    .bounds(cx + 8, this.height - 52, 80, 20).build());
            addRenderableWidget(Button.builder(Component.translatable("mctradingpartners.button.delete_shop"), b -> deleteSelected())
                    .bounds(cx - 84, this.height - 28, 70, 20).build());
        }
        addRenderableWidget(Button.builder(Component.translatable("mctradingpartners.button.open_shop"), b -> openSelected())
                .bounds(cx - 160, this.height - 28, 70, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("mctradingpartners.button.refresh"), b -> refresh())
                .bounds(cx - 8, this.height - 28, 70, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("mctradingpartners.button.close"), b -> onClose())
                .bounds(cx + 68, this.height - 28, 70, 20).build());

        String label = "system".equalsIgnoreCase(scope)
                ? "system"
                : "personal/" + (ownerUuid.isBlank() ? "?" : ownerUuid);
        notifyStatus(Component.translatable("mctradingpartners.status.list_loaded", label, entries.size()));
    }

    private void createShop() {
        String id = createBox.getValue().trim();
        if (!ShopIdRules.isValid(id)) {
            notifyStatus(Component.translatable("mctradingpartners.status.invalid_shop_id"));
            return;
        }
        CreateShopPayload.send(scope, ownerUuid, id);
        notifyStatus(Component.translatable("mctradingpartners.status.create_requested", id));
    }

    private void openSelected() {
        if (selected < 0 || selected >= entries.size()) {
            notifyStatus(Component.translatable("mctradingpartners.status.select_shop_first"));
            return;
        }
        if (trade) {
            TradeActionPayload.send("open", ownerUuid, entries.get(selected).shopId(), "", 1, "");
            return;
        }
        OpenShopFromListPayload.send(scope, ownerUuid, entries.get(selected).shopId());
    }

    private void deleteSelected() {
        if (selected < 0 || selected >= entries.size()) {
            notifyStatus(Component.translatable("mctradingpartners.status.select_shop_first"));
            return;
        }
        OpenShopListPayload.Entry entry = entries.get(selected);
        if (entry.offerCount() > 0) {
            notifyStatus(Component.translatable("mctradingpartners.status.delete_not_empty", entry.shopId()));
            return;
        }
        if (this.minecraft == null) {
            return;
        }
        this.minecraft.setScreen(new ConfirmScreen(
                ok -> {
                    this.minecraft.setScreen(this);
                    if (ok) {
                        DeleteShopPayload.send(scope, ownerUuid, entry.shopId());
                        notifyStatus(Component.translatable(
                                "mctradingpartners.status.delete_requested", entry.shopId()));
                    }
                },
                Component.translatable("mctradingpartners.confirm.delete_shop.title"),
                Component.translatable("mctradingpartners.confirm.delete_shop.body", entry.shopId())));
    }

    private void refresh() {
        if (trade) {
            TradeActionPayload.send("list", ownerUuid, "", "", 0, "");
            return;
        }
        RequestShopListPayload.send(scope, ownerUuid);
    }

    private int listTop() {
        return 40;
    }

    private int listBottom() {
        return this.height - 64;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        int top = listTop();
        int bottom = listBottom();
        int maxRows = Math.max(0, (bottom - top) / ROW_H);
        int start = Math.min(scroll, Math.max(0, entries.size() - maxRows));
        for (int i = 0; i < maxRows && start + i < entries.size(); i++) {
            int y = top + i * ROW_H;
            if (mouseX >= 20 && mouseX <= this.width - 20 && mouseY >= y && mouseY < y + ROW_H) {
                selected = start + i;
                if (button == 0) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0) {
            scroll = Math.max(0, scroll - (int) Math.signum(scrollY));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (createBox != null && createBox.isFocused() && (keyCode == 257 || keyCode == 335)) {
            createShop();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 8, 0xFFFFFF);
        String ctx = "system".equalsIgnoreCase(scope)
                ? "system"
                : "personal " + (ownerUuid.length() > 8 ? ownerUuid.substring(0, 8) + "…" : ownerUuid);
        graphics.drawString(this.font, ctx, 20, 24, 0xA0A0A0, false);

        int top = listTop();
        int bottom = listBottom();
        int maxRows = Math.max(0, (bottom - top) / ROW_H);
        int start = Math.min(scroll, Math.max(0, entries.size() - maxRows));
        scroll = start;
        for (int i = 0; i < maxRows && start + i < entries.size(); i++) {
            OpenShopListPayload.Entry e = entries.get(start + i);
            int y = top + i * ROW_H;
            int idx = start + i;
            int color = idx == selected ? 0xFFFF55 : 0xE0E0E0;
            String deletable = e.offerCount() == 0 ? "OK" : "LOCKED";
            String line = e.shopId() + "  ·  offers=" + e.offerCount() + "  [" + deletable + "]";
            graphics.drawString(this.font, this.font.plainSubstrByWidth(line, this.width - 50), 24, y + 4, color, false);
        }
        if (entries.isEmpty()) {
            graphics.drawString(this.font,
                    Component.translatable("mctradingpartners.status.list_empty").getString(),
                    24, top + 4, 0xA0A0A0, false);
        }
        graphics.drawString(this.font, status, 20, this.height - 66, 0xC0C0C0, false);
    }

    private void notifyStatus(Component message) {
        this.status = message.getString();
        MCTradingPartners.LOGGER.info("List UI: {}", this.status);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

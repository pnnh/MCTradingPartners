package pnnh.mctradingpartners.client.screen;

import java.util.ArrayList;
import java.util.List;

import pnnh.mctradingpartners.network.TradeActionPayload;
import pnnh.mctradingpartners.pricing.PaymentPacker;
import pnnh.mctradingpartners.shop.ShopPriceRules;
import pnnh.mctradingpartners.shop.codec.TshopCodec;
import pnnh.mctradingpartners.shop.model.PayStack;
import pnnh.mctradingpartners.shop.model.ShopOffer;
import pnnh.mctradingpartners.shop.model.SystemShop;
import pnnh.mctradingpartners.shop.model.TradeSide;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Buy and sell against one system shop. Sell offers and buyback offers are separate sections.
 */
public class ShopTradeScreen extends Screen {
    private final String shopId;
    private final SystemShop shop;
    private static final int ROW_H = 20;
    private static final int LIST_TOP = 52;

    private EditBox qtyBox;
    private Button buyButton;
    private Button sellButton;
    /** Id of the selected real offer. Section headers are never stored here. */
    private String selectedOfferId;
    private int scroll;

    public ShopTradeScreen(String shopId, String tshopText) {
        super(Component.translatable("mctradingpartners.screen.trade.title"));
        this.shopId = shopId == null ? "" : shopId;
        this.shop = TshopCodec.parse(tshopText == null || tshopText.isBlank() ? "{}" : tshopText);
    }

    @Override
    protected void init() {
        int y = actionY();
        qtyBox = new EditBox(this.font, this.width / 2 - 160, y, 40, 20,
                Component.translatable("mctradingpartners.field.quantity"));
        qtyBox.setValue("1");
        addRenderableWidget(qtyBox);
        buyButton = Button.builder(Component.translatable("mctradingpartners.button.buy"), b -> act("buy"))
                .bounds(this.width / 2 - 110, y, 60, 20).build();
        sellButton = Button.builder(Component.translatable("mctradingpartners.button.sell_to_shop"), b -> act("sell"))
                .bounds(this.width / 2 - 44, y, 80, 20).build();
        addRenderableWidget(buyButton);
        addRenderableWidget(sellButton);
        addRenderableWidget(Button.builder(Component.translatable("mctradingpartners.button.close"), b -> onClose())
                .bounds(this.width / 2 + 44, y, 50, 20).build());
        syncActionButtons();
    }

    private int actionY() {
        return this.height - 26;
    }

    private int summaryY() {
        return actionY() - 14;
    }

    private int listBottom() {
        return summaryY() - 4;
    }

    private void act(String action) {
        ShopOffer offer = selectedOffer();
        String qtyText = qtyBox == null ? "" : qtyBox.getValue();
        if ("buy".equals(action) && !ShopTradeLayout.buyEnabled(
                offer, shop.cashierCopper(), shop.cashierCapCopper(), qtyText)) {
            return;
        }
        if ("sell".equals(action) && !ShopTradeLayout.sellToShopEnabled(
                offer, shop.cashierCopper(), qtyText)) {
            return;
        }
        Integer qty = ShopTradeLayout.parseQty(qtyText);
        if (offer == null || qty == null) {
            return;
        }
        String target = "sell".equals(action) ? offer.itemId() : offer.id();
        TradeActionPayload.send(action, shopId, target, qty);
    }

    private ShopOffer selectedOffer() {
        if (selectedOfferId == null) {
            return null;
        }
        for (ShopTradeLayout.Row row : ShopTradeLayout.rows(shop)) {
            if (row.selectable() && selectedOfferId.equals(row.offer().id())) {
                return row.offer();
            }
        }
        return null;
    }

    private void syncActionButtons() {
        ShopOffer offer = selectedOffer();
        String qtyText = qtyBox == null ? "" : qtyBox.getValue();
        if (buyButton != null) {
            buyButton.active = ShopTradeLayout.buyEnabled(
                    offer, shop.cashierCopper(), shop.cashierCapCopper(), qtyText);
        }
        if (sellButton != null) {
            sellButton.active = ShopTradeLayout.sellToShopEnabled(offer, shop.cashierCopper(), qtyText);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int bottom = listBottom();
        if (mouseX > 12 && mouseX < this.width - 12 && mouseY >= LIST_TOP && mouseY < bottom) {
            List<ShopTradeLayout.Row> rows = ShopTradeLayout.rows(shop);
            int display = ((int) mouseY - LIST_TOP) / ROW_H + scroll;
            if (ShopTradeLayout.realOfferIndex(rows, display) >= 0) {
                selectedOfferId = rows.get(display).offer().id();
                syncActionButtons();
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0) {
            int visible = Math.max(1, (listBottom() - LIST_TOP) / ROW_H);
            int maxScroll = Math.max(0, ShopTradeLayout.rows(shop).size() - visible);
            scroll = Math.max(0, Math.min(maxScroll, scroll - (int) Math.signum(scrollY)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        syncActionButtons();
        int cashierMax = this.width - 12;
        Component cashierLabel = Component.translatable("mctradingpartners.status.cashier_line");
        graphics.drawString(this.font, cashierLabel, 12, 22, 0xFFFFFF, false);
        PaymentRender.renderCoinCounts(
                graphics, this.font, PaymentPacker.packExact(shop.cashierCopper()),
                16 + this.font.width(cashierLabel), 16, true, cashierMax);
        graphics.drawString(this.font, Component.translatable("mctradingpartners.tooltip.price_is_value"),
                12, 38, 0xAAAAAA, false);

        List<ShopTradeLayout.Row> rows = ShopTradeLayout.rows(shop);
        int bottom = listBottom();
        int visible = Math.max(1, (bottom - LIST_TOP) / ROW_H);
        scroll = Math.max(0, Math.min(Math.max(0, rows.size() - visible), scroll));
        int nameMax = Math.max(72, Math.min(200, this.width / 3));
        for (int i = 0; i < visible && scroll + i < rows.size(); i++) {
            ShopTradeLayout.Row row = rows.get(scroll + i);
            int y = LIST_TOP + i * ROW_H;
            if (!row.selectable()) {
                graphics.fill(12, y, this.width - 12, y + ROW_H - 1, 0x80303048);
                int headerColor = row.kind() == ShopTradeLayout.Kind.BUYBACK_HEADER ? 0x66CCFF : 0xFFCC66;
                graphics.drawString(this.font,
                        Component.translatable(row.headerLangKey()),
                        16, y + 6, headerColor, false);
                continue;
            }
            ShopOffer offer = row.offer();
            boolean isSelected = offer.id().equals(selectedOfferId);
            graphics.fill(12, y, this.width - 12, y + ROW_H - 1, isSelected ? 0x80505070 : 0x40101018);
            ItemStack item = PaymentRender.stackOf(offer.itemId(), 1);
            if (!item.isEmpty()) {
                graphics.renderItem(item, 16, y + 1);
            }
            String sideTag = offer.side() == TradeSide.BUYBACK
                    ? Component.translatable("mctradingpartners.label.trade_buyback").getString()
                    : Component.translatable("mctradingpartners.label.trade_sell").getString();
            int tagColor = offer.side() == TradeSide.BUYBACK ? 0x66CCFF : 0xFFCC66;
            graphics.drawString(this.font, sideTag, 36, y + 6, tagColor, false);
            String name = item.isEmpty() ? offer.itemId() : item.getHoverName().getString();
            graphics.drawString(this.font, this.font.plainSubstrByWidth(name, nameMax), 72, y + 6,
                    isSelected ? 0xFFFFFF : 0xE0E0E0, false);
            int payX = 80 + nameMax;
            graphics.drawString(this.font, "→", payX, y + 6, 0x808080, false);
            PaymentRender.renderCoinCounts(
                    graphics, this.font, priceCoins(offer), payX + 12, y + 1, false, this.width - 16);
        }
        renderSummary(graphics);
        renderEstimate(graphics);
    }

    private void renderSummary(GuiGraphics graphics) {
        ShopOffer offer = selectedOffer();
        String qtyText = qtyBox == null ? "" : qtyBox.getValue();
        String blockKey = ShopTradeLayout.cashierBlockKey(
                offer, shop.cashierCopper(), shop.cashierCapCopper(), qtyText);
        if (!blockKey.isEmpty()) {
            Component tip = Component.translatable(blockKey);
            graphics.drawString(this.font,
                    this.font.plainSubstrByWidth(tip.getString(), this.width - 24),
                    12, summaryY(), 0xFF6666, false);
            return;
        }
        Component summary = summaryLine(offer);
        Component warn = null;
        if (offer != null) {
            ShopOffer sell = ShopPriceRules.findSell(shop, offer.itemId());
            ShopOffer buyback = ShopPriceRules.findBuyback(shop, offer.itemId());
            if (sell != null && buyback != null && buyback.priceUnits() > sell.priceUnits()) {
                warn = Component.translatable("mctradingpartners.status.buyback_above_sell");
            }
        }
        int warnW = warn == null ? 0 : this.font.width(warn) + 10;
        int summaryMax = Math.max(16, this.width - 24 - warnW);
        graphics.drawString(this.font,
                this.font.plainSubstrByWidth(summary.getString(), summaryMax),
                12, summaryY(), 0xE0E0E0, false);
        if (warn != null) {
            graphics.drawString(this.font, warn, this.width - 12 - this.font.width(warn), summaryY(), 0xFF6666, false);
        }
    }

    private void renderEstimate(GuiGraphics graphics) {
        if (qtyBox == null) {
            return;
        }
        int qtyX = qtyBox.getX();
        int y = qtyBox.getY();
        long units = ShopTradeLayout.estimateCopper(selectedOffer(), qtyBox.getValue());
        if (units < 0) {
            String dash = Component.translatable("mctradingpartners.trade.estimate_none").getString();
            graphics.drawString(this.font, dash, qtyX - 6 - this.font.width(dash), y + 6, 0xA0A0A0, false);
            return;
        }
        List<PaymentPacker.CoinCount> coins = PaymentPacker.packExact(units);
        int width = measureCoins(coins);
        int x = Math.max(8, qtyX - 6 - width);
        PaymentRender.renderCoinCounts(graphics, this.font, coins, x, y, false, qtyX - 4);
    }

    private int measureCoins(List<PaymentPacker.CoinCount> coins) {
        int width = 0;
        if (coins == null) {
            return 0;
        }
        for (PaymentPacker.CoinCount coin : coins) {
            if (coin == null) {
                continue;
            }
            ItemStack stack = PaymentRender.stackOf(coin.itemId(), 1);
            if (!stack.isEmpty()) {
                width += 18;
            }
            width += this.font.width("×" + coin.count()) + 8;
        }
        return width;
    }

    private Component summaryLine(ShopOffer offer) {
        if (offer == null) {
            return Component.translatable("mctradingpartners.trade.summary_none");
        }
        ItemStack item = PaymentRender.stackOf(offer.itemId(), 1);
        String name = item.isEmpty() ? offer.itemId() : item.getHoverName().getString();
        Component side = Component.translatable(offer.side() == TradeSide.BUYBACK
                ? "mctradingpartners.section.buyback"
                : "mctradingpartners.section.sell");
        return Component.translatable(
                "mctradingpartners.trade.summary",
                name,
                side,
                offer.priceUnits());
    }

    private static List<PaymentPacker.CoinCount> priceCoins(ShopOffer offer) {
        if (offer.pay() != null && !offer.pay().isEmpty()) {
            List<PaymentPacker.CoinCount> coins = new ArrayList<>();
            for (PayStack pay : offer.pay()) {
                coins.add(new PaymentPacker.CoinCount(pay.itemId(), pay.count()));
            }
            return coins;
        }
        return PaymentPacker.packExact(offer.priceUnits());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

package pnnh.mctradingpartners.client.screen;

import java.util.List;

import pnnh.mctradingpartners.network.ExchangeActionPayload;
import pnnh.mctradingpartners.pricing.PaymentPacker;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Free equal-value LC coin exchange. Does not show or edit shops.
 */
public class CurrencyExchangeScreen extends Screen {
    private long availableCopper;

    public CurrencyExchangeScreen(long availableCopper) {
        super(Component.translatable("mctradingpartners.screen.exchange.title"));
        this.availableCopper = Math.max(0L, availableCopper);
    }

    public void setAvailableCopper(long copper) {
        this.availableCopper = Math.max(0L, copper);
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(
                        Component.translatable("mctradingpartners.button.exchange_high_first"),
                        b -> ExchangeActionPayload.send(true, java.util.Map.of()))
                .bounds(this.width / 2 - 100, this.height - 52, 120, 20)
                .build());
        addRenderableWidget(Button.builder(
                        Component.translatable("mctradingpartners.button.close"),
                        b -> onClose())
                .bounds(this.width / 2 + 28, this.height - 52, 72, 20)
                .build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 18, 0xFFFFFF);
        Component available = Component.translatable(
                "mctradingpartners.status.exchange_available", Long.toString(availableCopper));
        graphics.drawString(this.font, available, 20, 40, 0xFFFFFF, false);
        graphics.drawString(this.font,
                Component.translatable("mctradingpartners.tooltip.exchange_no_fee"),
                20, 56, 0xAAAAAA, false);
        List<PaymentPacker.CoinCount> coins = PaymentPacker.packExact(availableCopper);
        PaymentRender.renderCoinCounts(graphics, this.font, coins, 20, 80, true, this.width - 20);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

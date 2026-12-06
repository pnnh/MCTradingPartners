package pnnh.mctradingpartners.client.screen;

import pnnh.mctradingpartners.shop.ShopStockMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Shift-click items into the open personal shop. */
public class ShopStockScreen extends AbstractContainerScreen<ShopStockMenu> {
    public ShopStockScreen(ShopStockMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageHeight = 166;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(this.leftPos, this.topPos, this.leftPos + this.imageWidth, this.topPos + this.imageHeight, 0xFF202020);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawString(this.font, Component.translatable("mctradingpartners.tooltip.shift_deposit"),
                this.leftPos + 8, this.topPos + 8, 0xFFFFFF);
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}

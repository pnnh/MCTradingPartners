package pnnh.mctradingpartners.client;

import pnnh.mctradingpartners.MCTradingPartners;
import pnnh.mctradingpartners.client.screen.ShopListScreen;
import pnnh.mctradingpartners.client.screen.ShopStockScreen;
import pnnh.mctradingpartners.client.screen.ShopTradeScreen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * Shop open screens paint a translucent background after the HUD, so system-chat
 * errors (sell with nothing in the inventory, stock denials)
 * sit underneath the UI. Draw the chat again once those screens finish.
 */
@EventBusSubscriber(modid = MCTradingPartners.MOD_ID, value = Dist.CLIENT)
public final class OpenScreenChatOverlay {
    private OpenScreenChatOverlay() {
    }

    @SubscribeEvent
    public static void renderChatAboveScreen(ScreenEvent.Render.Post event) {
        if (!coversChat(event.getScreen())) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.gui.getChat().render(
                event.getGuiGraphics(),
                minecraft.gui.getGuiTicks(),
                event.getMouseX(),
                event.getMouseY(),
                false);
    }

    static boolean coversChat(Screen screen) {
        if (screen instanceof ShopTradeScreen || screen instanceof ShopStockScreen) {
            return true;
        }
        return screen instanceof ShopListScreen list && list.isTrade();
    }
}

package pnnh.mctradingpartners.client;

import pnnh.mctradingpartners.MCTradingPartners;
import pnnh.mctradingpartners.client.screen.ShopStockScreen;
import pnnh.mctradingpartners.shop.ModMenus;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/**
 * Client mod-bus events. Menu screens must be registered here.
 */
@EventBusSubscriber(modid = MCTradingPartners.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class ClientModEvents {
    private ClientModEvents() {
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.STOCK.get(), ShopStockScreen::new);
    }
}

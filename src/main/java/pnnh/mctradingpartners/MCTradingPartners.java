package pnnh.mctradingpartners;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import pnnh.mctradingpartners.command.TradingPartnersCommands;
import pnnh.mctradingpartners.config.TradingConfig;
import pnnh.mctradingpartners.network.ModNetwork;
import pnnh.mctradingpartners.shop.ModMenus;
import pnnh.mctradingpartners.shop.ServerShopCatalog;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;

/**
 * Shop editor: authoritative {@code .tshop} under mcstorage + JEI/CA suggestions.
 */
@Mod(MCTradingPartners.MOD_ID)
public class MCTradingPartners {
    public static final String MOD_ID = "mctradingpartners";
    public static final Logger LOGGER = LogUtils.getLogger();

    public MCTradingPartners(IEventBus modEventBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, TradingConfig.SPEC);
        ModMenus.MENUS.register(modEventBus);
        ModNetwork.register(modEventBus);
        modEventBus.addListener(this::onCommonSetup);
        NeoForge.EVENT_BUS.addListener(this::onRegisterCommands);
        NeoForge.EVENT_BUS.addListener(this::onServerStarting);
        LOGGER.info("MCTradingPartners loading");
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        LOGGER.info("MCTradingPartners common setup");
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        TradingPartnersCommands.register(event.getDispatcher());
    }

    private void onServerStarting(ServerStartingEvent event) {
        int count = ServerShopCatalog.reload();
        LOGGER.info("Server shops loaded on start: {} root={}", count, ServerShopCatalog.root());
    }
}

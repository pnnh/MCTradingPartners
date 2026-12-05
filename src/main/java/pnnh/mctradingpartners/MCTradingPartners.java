package pnnh.mctradingpartners;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import pnnh.mctradingpartners.command.TradingPartnersCommands;
import pnnh.mctradingpartners.config.TradingConfig;
import pnnh.mctradingpartners.network.ModNetwork;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * ViScriptShop listing helper: local {@code .shop} edit + JEI/CA price suggestions.
 */
@Mod(MCTradingPartners.MOD_ID)
public class MCTradingPartners {
    public static final String MOD_ID = "mctradingpartners";
    public static final Logger LOGGER = LogUtils.getLogger();

    public MCTradingPartners(IEventBus modEventBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, TradingConfig.SPEC);
        ModNetwork.register(modEventBus);
        NeoForge.EVENT_BUS.addListener(this::onRegisterCommands);
        LOGGER.info("MCTradingPartners loading");
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        TradingPartnersCommands.register(event.getDispatcher());
    }
}

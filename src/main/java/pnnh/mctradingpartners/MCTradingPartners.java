package pnnh.mctradingpartners;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

/**
 * Empty NeoForge 1.21.1 scaffold. Replace this class body with trading-partner
 * feature logic as the mod grows.
 */
@Mod(MCTradingPartners.MOD_ID)
public class MCTradingPartners {
    public static final String MOD_ID = "mctradingpartners";
    public static final Logger LOGGER = LogUtils.getLogger();

    public MCTradingPartners(IEventBus modEventBus, ModContainer container) {
        LOGGER.info("MCTradingPartners loading");
    }
}

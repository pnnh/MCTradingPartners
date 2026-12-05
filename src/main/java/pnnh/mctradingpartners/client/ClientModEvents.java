package pnnh.mctradingpartners.client;

import pnnh.mctradingpartners.MCTradingPartners;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.EventBusSubscriber;

/**
 * Client event subscriber. {@code /mctp_client} removed — use {@code /mctp editor}.
 */
@EventBusSubscriber(modid = MCTradingPartners.MOD_ID, value = Dist.CLIENT)
public final class ClientModEvents {
    private ClientModEvents() {
    }
}

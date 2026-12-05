package pnnh.mctradingpartners.network;

import pnnh.mctradingpartners.client.ClientScreens;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * Isolates client screen open so dedicated servers do not load client classes via ModNetwork.
 */
public final class ClientOpenEditor {
    private ClientOpenEditor() {
    }

    @OnlyIn(Dist.CLIENT)
    public static void open(String scope, String ownerUuid, String shopId, String tshopText) {
        ClientScreens.openEditor(scope, ownerUuid, shopId, tshopText);
    }
}

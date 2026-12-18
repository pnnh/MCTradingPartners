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
    public static void open(String shopId, String tshopText) {
        ClientScreens.openEditor(shopId, tshopText);
    }

    @OnlyIn(Dist.CLIENT)
    public static void openTrade(String shopId, String tshopText) {
        ClientScreens.openTrade(shopId, tshopText);
    }

    @OnlyIn(Dist.CLIENT)
    public static void openDeleteConfirm(String shopId, int offerCount) {
        ClientScreens.openDeleteConfirm(shopId, offerCount);
    }
}

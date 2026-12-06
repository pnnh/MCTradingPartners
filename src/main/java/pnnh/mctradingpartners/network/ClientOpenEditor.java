package pnnh.mctradingpartners.network;

import java.util.List;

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

    @OnlyIn(Dist.CLIENT)
    public static void openList(String scope, String ownerUuid, List<OpenShopListPayload.Entry> entries, boolean trade) {
        ClientScreens.openShopList(scope, ownerUuid, entries, trade);
    }

    @OnlyIn(Dist.CLIENT)
    public static void openTrade(String ownerUuid, String shopId, String tshopText, boolean ownerView) {
        ClientScreens.openTrade(ownerUuid, shopId, tshopText, ownerView);
    }

    @OnlyIn(Dist.CLIENT)
    public static void openExchange(long availableCopper) {
        ClientScreens.openExchange(availableCopper);
    }
}

package pnnh.mctradingpartners.client;

import java.util.List;

import pnnh.mctradingpartners.client.screen.ShopBrowseScreen;
import pnnh.mctradingpartners.client.screen.ShopEditorSession;
import pnnh.mctradingpartners.client.screen.ShopListScreen;
import pnnh.mctradingpartners.network.OpenShopListPayload;

import net.minecraft.client.Minecraft;

public final class ClientScreens {
    private ClientScreens() {
    }

    public static void openEditor(String scope, String ownerUuid, String shopId, String tshopText) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.execute(() -> {
            ShopEditorSession session = new ShopEditorSession();
            session.applyRemote(scope, ownerUuid, shopId, tshopText);
            session.setListReturnContext(scope, ownerUuid);
            minecraft.setScreen(new ShopBrowseScreen(session));
        });
    }

    public static void openShopList(String scope, String ownerUuid, List<OpenShopListPayload.Entry> entries) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.execute(() -> minecraft.setScreen(new ShopListScreen(scope, ownerUuid, entries)));
    }
}

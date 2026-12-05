package pnnh.mctradingpartners.client;

import pnnh.mctradingpartners.client.screen.ShopBrowseScreen;
import pnnh.mctradingpartners.client.screen.ShopEditorSession;

import net.minecraft.client.Minecraft;

public final class ClientScreens {
    private ClientScreens() {
    }

    public static void openEditor(String scope, String ownerUuid, String shopId, String tshopText) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.execute(() -> {
            ShopEditorSession session = new ShopEditorSession();
            session.applyRemote(scope, ownerUuid, shopId, tshopText);
            minecraft.setScreen(new ShopBrowseScreen(session));
        });
    }
}

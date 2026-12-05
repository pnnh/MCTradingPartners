package pnnh.mctradingpartners.client;

import pnnh.mctradingpartners.client.screen.ShopListingScreen;

import net.minecraft.client.Minecraft;

public final class ClientScreens {
    private ClientScreens() {
    }

    public static void openListing(String shopId) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.execute(() -> minecraft.setScreen(new ShopListingScreen(shopId)));
    }
}

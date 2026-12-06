package pnnh.mctradingpartners.client;

import java.util.List;

import pnnh.mctradingpartners.client.screen.ShopBrowseScreen;
import pnnh.mctradingpartners.client.screen.ShopEditorSession;
import pnnh.mctradingpartners.client.screen.ShopListScreen;
import pnnh.mctradingpartners.network.OpenShopListPayload;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.GameType;

public final class ClientScreens {
    private ClientScreens() {
    }

    public static boolean survival() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.gameMode != null && minecraft.gameMode.getPlayerMode() == GameType.SURVIVAL;
    }

    public static void openEditor(String scope, String ownerUuid, String shopId, String tshopText) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.execute(() -> {
            if (!survival()) {
                if (minecraft.player != null) {
                    minecraft.player.displayClientMessage(
                            net.minecraft.network.chat.Component.translatable("mctradingpartners.status.survival_only"),
                            false);
                }
                return;
            }
            ShopEditorSession session = new ShopEditorSession();
            session.applyRemote(scope, ownerUuid, shopId, tshopText);
            session.setListReturnContext(scope, ownerUuid);
            minecraft.setScreen(new ShopBrowseScreen(session));
        });
    }

    public static void openShopList(String scope, String ownerUuid, List<OpenShopListPayload.Entry> entries, boolean trade) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.execute(() -> {
            if (!survival()) {
                return;
            }
            minecraft.setScreen(new ShopListScreen(scope, ownerUuid, entries, trade));
        });
    }

    public static void openTrade(String ownerUuid, String shopId, String tshopText, boolean ownerView) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.execute(() -> {
            if (!survival()) {
                return;
            }
            minecraft.setScreen(new pnnh.mctradingpartners.client.screen.ShopTradeScreen(
                    ownerUuid, shopId, tshopText, ownerView));
        });
    }

    public static void openExchange(long availableCopper) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.execute(() -> {
            if (!survival()) {
                if (minecraft.player != null) {
                    minecraft.player.displayClientMessage(
                            net.minecraft.network.chat.Component.translatable("mctradingpartners.status.survival_only"),
                            false);
                }
                return;
            }
            if (minecraft.screen instanceof pnnh.mctradingpartners.client.screen.CurrencyExchangeScreen existing) {
                existing.setAvailableCopper(availableCopper);
                return;
            }
            minecraft.setScreen(new pnnh.mctradingpartners.client.screen.CurrencyExchangeScreen(availableCopper));
        });
    }
}

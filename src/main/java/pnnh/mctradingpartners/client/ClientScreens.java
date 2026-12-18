package pnnh.mctradingpartners.client;

import pnnh.mctradingpartners.client.screen.ShopBrowseScreen;
import pnnh.mctradingpartners.client.screen.ShopEditorSession;
import pnnh.mctradingpartners.network.ConfirmDeletePayload;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.GameType;

public final class ClientScreens {
    private ClientScreens() {
    }

    public static boolean survival() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.gameMode != null && minecraft.gameMode.getPlayerMode() == GameType.SURVIVAL;
    }

    public static void openEditor(String shopId, String tshopText) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.execute(() -> {
            if (!survival()) {
                if (minecraft.player != null) {
                    minecraft.player.displayClientMessage(
                            Component.translatable("mctradingpartners.status.survival_only"),
                            false);
                }
                return;
            }
            ShopEditorSession session = new ShopEditorSession();
            session.applyRemote(shopId, tshopText);
            minecraft.setScreen(new ShopBrowseScreen(session));
        });
    }

    public static void openTrade(String shopId, String tshopText) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.execute(() -> {
            if (!survival()) {
                return;
            }
            minecraft.setScreen(new pnnh.mctradingpartners.client.screen.ShopTradeScreen(shopId, tshopText));
        });
    }

    public static void openDeleteConfirm(String shopId, int offerCount) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.execute(() -> {
            if (!survival()) {
                return;
            }
            var parent = minecraft.screen;
            minecraft.setScreen(new ConfirmScreen(
                    ok -> {
                        minecraft.setScreen(parent);
                        if (ok) {
                            ConfirmDeletePayload.send(shopId);
                        }
                    },
                    Component.translatable("mctradingpartners.confirm.delete_shop.title", shopId),
                    Component.translatable("mctradingpartners.confirm.delete_shop.body", shopId, offerCount)));
        });
    }
}

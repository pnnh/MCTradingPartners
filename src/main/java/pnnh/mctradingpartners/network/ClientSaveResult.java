package pnnh.mctradingpartners.network;

import pnnh.mctradingpartners.MCTradingPartners;
import pnnh.mctradingpartners.client.screen.ShopEditorSession;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class ClientSaveResult {
    private ClientSaveResult() {
    }

    public static void apply(boolean ok, String message) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && message != null && !message.isBlank()) {
            mc.player.displayClientMessage(Component.literal(message), false);
        }
        if (ok) {
            ShopEditorSession.clearDirtyIfActive();
        }
        MCTradingPartners.LOGGER.info("Save result ok={} msg={}", ok, message);
    }
}

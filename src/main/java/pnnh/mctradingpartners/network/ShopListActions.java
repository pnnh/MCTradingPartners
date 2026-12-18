package pnnh.mctradingpartners.network;

import java.io.IOException;

import pnnh.mctradingpartners.config.TradingConfig;
import pnnh.mctradingpartners.shop.ServerShopCatalog;
import pnnh.mctradingpartners.shop.ServerShopStore;
import pnnh.mctradingpartners.shop.ShopAccess;
import pnnh.mctradingpartners.shop.ShopDeleteGuard;
import pnnh.mctradingpartners.shop.ShopIdRules;
import pnnh.mctradingpartners.shop.ShopPaths;
import pnnh.mctradingpartners.shop.SurvivalGate;
import pnnh.mctradingpartners.shop.codec.TshopCodec;
import pnnh.mctradingpartners.shop.model.SystemShop;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Server helpers for opening a system shop editor or trade screen, and deleting a shop file.
 */
public final class ShopListActions {
    private ShopListActions() {
    }

    public static boolean hasManage(ServerPlayer player) {
        return player.hasPermissions(TradingConfig.MANAGE_PERMISSION_LEVEL.get());
    }

    /** @return true when the editor screen was sent */
    public static boolean openEditor(ServerPlayer player, String shopId) throws Exception {
        String id = ShopPaths.normalizeId(shopId);
        if (!ShopIdRules.isValid(id)) {
            player.sendSystemMessage(Component.translatable("mctradingpartners.status.invalid_shop_id"));
            return false;
        }
        if (!ShopAccess.canEdit(player.getUUID(), hasManage(player))) {
            player.sendSystemMessage(Component.translatable("mctradingpartners.status.open_denied"));
            return false;
        }
        SystemShop shop = ServerShopStore.exists(id) ? ServerShopStore.load(id) : ServerShopStore.draft(id);
        OpenEditorPayload.sendTo(player, id, TshopCodec.format(shop));
        return true;
    }

    /** @return true when the trade screen was sent */
    public static boolean openTrade(ServerPlayer player, String shopId) throws Exception {
        String id = ShopPaths.normalizeId(shopId);
        if (!ShopIdRules.isValid(id) || !ServerShopStore.exists(id)) {
            player.sendSystemMessage(Component.translatable("mctradingpartners.status.shop_not_found", id));
            return false;
        }
        SystemShop shop = ServerShopStore.load(id);
        OpenTradePayload.sendTo(player, id, TshopCodec.format(shop));
        return true;
    }

    /** Ask the client to confirm deletion. Does not remove the file. */
    public static void openDeleteConfirm(ServerPlayer player, String shopId) throws IOException {
        String id = ShopPaths.normalizeId(shopId);
        if (!ShopIdRules.isValid(id)) {
            player.sendSystemMessage(Component.translatable("mctradingpartners.status.invalid_shop_id"));
            return;
        }
        if (!SurvivalGate.allowed(player)) {
            player.sendSystemMessage(Component.translatable("mctradingpartners.status.survival_only"));
            return;
        }
        if (!ShopAccess.canEdit(player.getUUID(), hasManage(player))) {
            player.sendSystemMessage(Component.translatable("mctradingpartners.status.open_denied"));
            return;
        }
        if (!ServerShopStore.exists(id)) {
            player.sendSystemMessage(Component.translatable("mctradingpartners.status.shop_not_found", id));
            return;
        }
        int offers = 0;
        try {
            offers = ShopDeleteGuard.offerCount(ServerShopStore.load(id));
        } catch (IOException ignored) {
            offers = 0;
        }
        OpenDeleteConfirmPayload.sendTo(player, id, offers);
    }

    /**
     * @return empty on success, otherwise a translation key
     */
    public static String deleteShop(ServerPlayer player, String shopId) {
        String id = ShopPaths.normalizeId(shopId);
        if (!ShopIdRules.isValid(id)) {
            return "mctradingpartners.status.invalid_shop_id";
        }
        if (!SurvivalGate.allowed(player)) {
            return "mctradingpartners.status.survival_only";
        }
        if (!ShopAccess.canEdit(player.getUUID(), hasManage(player))) {
            return "mctradingpartners.status.open_denied";
        }
        try {
            if (!ServerShopStore.delete(id)) {
                return "mctradingpartners.status.shop_not_found";
            }
            ServerShopCatalog.reload();
            return "";
        } catch (IOException e) {
            return "mctradingpartners.status.delete_failed";
        }
    }
}

package pnnh.mctradingpartners.network;

import java.util.ArrayList;
import java.util.List;

import pnnh.mctradingpartners.MCTradingPartners;
import pnnh.mctradingpartners.config.TradingConfig;
import pnnh.mctradingpartners.shop.ServerShopCatalog;
import pnnh.mctradingpartners.shop.ServerShopStore;
import pnnh.mctradingpartners.shop.ShopAccess;
import pnnh.mctradingpartners.shop.ShopIdRules;
import pnnh.mctradingpartners.shop.ShopPaths;
import pnnh.mctradingpartners.shop.SystemRestock;
import pnnh.mctradingpartners.shop.codec.TshopCodec;
import pnnh.mctradingpartners.shop.model.SystemShop;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Shared server helpers for system shop list / create / delete / open.
 */
public final class ShopListActions {
    private ShopListActions() {
    }

    public static boolean hasManage(ServerPlayer player) {
        return player.hasPermissions(TradingConfig.MANAGE_PERMISSION_LEVEL.get());
    }

    public static void sendList(ServerPlayer player) throws Exception {
        if (!ShopAccess.canEdit(player.getUUID(), hasManage(player))) {
            player.sendSystemMessage(Component.translatable("mctradingpartners.status.open_denied"));
            return;
        }
        List<ServerShopStore.ListEntry> raw = ServerShopStore.listEntries();
        List<OpenShopListPayload.Entry> entries = new ArrayList<>(raw.size());
        for (ServerShopStore.ListEntry e : raw) {
            entries.add(new OpenShopListPayload.Entry(e.shopId(), e.offerCount()));
        }
        OpenShopListPayload.sendTo(player, entries, false);
    }

    public static void openEditor(ServerPlayer player, String shopId) throws Exception {
        String id = ShopPaths.normalizeId(shopId);
        if (!ShopIdRules.isValid(id)) {
            player.sendSystemMessage(Component.translatable("mctradingpartners.status.invalid_shop_id"));
            return;
        }
        if (!ShopAccess.canEdit(player.getUUID(), hasManage(player))) {
            player.sendSystemMessage(Component.translatable("mctradingpartners.status.open_denied"));
            return;
        }
        SystemShop shop = ServerShopStore.loadOrCreate(id);
        OpenEditorPayload.sendTo(player, id, TshopCodec.format(shop));
    }

    public static void createAndOpen(ServerPlayer player, String shopId) throws Exception {
        String id = ShopPaths.normalizeId(shopId);
        if (!ShopIdRules.isValid(id)) {
            player.sendSystemMessage(Component.translatable("mctradingpartners.status.invalid_shop_id"));
            return;
        }
        if (!ShopAccess.canEdit(player.getUUID(), hasManage(player))) {
            player.sendSystemMessage(Component.translatable("mctradingpartners.status.open_denied"));
            return;
        }
        if (ServerShopStore.exists(id)) {
            player.sendSystemMessage(Component.translatable("mctradingpartners.status.shop_exists", id));
            return;
        }
        SystemShop shop = ServerShopStore.createNew(id);
        ServerShopCatalog.reload();
        MCTradingPartners.LOGGER.info("Created system shop via list id={}", id);
        OpenEditorPayload.sendTo(player, id, TshopCodec.format(shop));
    }

    public static void deleteAndRefresh(ServerPlayer player, String shopId) throws Exception {
        String id = ShopPaths.normalizeId(shopId);
        if (!ShopIdRules.isValid(id)) {
            player.sendSystemMessage(Component.translatable("mctradingpartners.status.invalid_shop_id"));
            return;
        }
        if (!ShopAccess.canEdit(player.getUUID(), hasManage(player))) {
            player.sendSystemMessage(Component.translatable("mctradingpartners.status.open_denied"));
            return;
        }
        try {
            boolean deleted = ServerShopStore.deleteIfEmpty(id);
            if (!deleted) {
                player.sendSystemMessage(Component.translatable("mctradingpartners.status.shop_not_found", id));
                return;
            }
            ServerShopCatalog.reload();
            player.sendSystemMessage(Component.translatable("mctradingpartners.status.shop_deleted", id));
            sendList(player);
        } catch (java.io.IOException e) {
            if (e.getMessage() != null && e.getMessage().startsWith("shop not empty")) {
                player.sendSystemMessage(Component.translatable(
                        "mctradingpartners.status.delete_not_empty", id));
            } else {
                throw e;
            }
        }
    }

    public static void sendTradeList(ServerPlayer player) throws Exception {
        List<ServerShopStore.ListEntry> raw = ServerShopStore.listEntries();
        List<OpenShopListPayload.Entry> entries = new ArrayList<>(raw.size());
        for (ServerShopStore.ListEntry entry : raw) {
            entries.add(new OpenShopListPayload.Entry(entry.shopId(), entry.offerCount()));
        }
        OpenShopListPayload.sendTo(player, entries, true);
    }

    public static void openTrade(ServerPlayer player, String shopId) throws Exception {
        String id = ShopPaths.normalizeId(shopId);
        if (!ShopIdRules.isValid(id) || !ServerShopStore.exists(id)) {
            player.sendSystemMessage(Component.translatable("mctradingpartners.status.shop_not_found", id));
            return;
        }
        SystemShop shop = ServerShopStore.loadOrCreate(id);
        long day = player.server.overworld().getDayTime() / 24000L;
        SystemRestock.apply(shop, day);
        ServerShopStore.save(id, shop);
        OpenTradePayload.sendTo(player, id, TshopCodec.format(shop));
    }
}

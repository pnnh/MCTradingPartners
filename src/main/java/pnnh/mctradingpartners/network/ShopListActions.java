package pnnh.mctradingpartners.network;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import pnnh.mctradingpartners.MCTradingPartners;
import pnnh.mctradingpartners.config.TradingConfig;
import pnnh.mctradingpartners.shop.ServerShopCatalog;
import pnnh.mctradingpartners.shop.ServerShopStore;
import pnnh.mctradingpartners.shop.ShopAccess;
import pnnh.mctradingpartners.shop.ShopIdRules;
import pnnh.mctradingpartners.shop.ShopPaths;
import pnnh.mctradingpartners.shop.ShopScope;
import pnnh.mctradingpartners.shop.SystemRestock;
import pnnh.mctradingpartners.shop.codec.TshopCodec;
import pnnh.mctradingpartners.shop.model.SystemShop;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Shared server helpers for shop list / create / delete / open.
 */
public final class ShopListActions {
    private ShopListActions() {
    }

    public static boolean hasManage(ServerPlayer player) {
        return player.hasPermissions(TradingConfig.MANAGE_PERMISSION_LEVEL.get());
    }

    public static UUID resolveOwnerForWrite(ServerPlayer player, ShopScope scope, String ownerUuidStr) {
        if (scope != ShopScope.PERSONAL) {
            return null;
        }
        if (!hasManage(player)) {
            return player.getUUID();
        }
        if (ownerUuidStr == null || ownerUuidStr.isBlank()) {
            return player.getUUID();
        }
        return UUID.fromString(ownerUuidStr.trim());
    }

    public static void sendList(ServerPlayer player, ShopScope scope, UUID ownerUuid) throws Exception {
        if (!ShopAccess.canEdit(player.getUUID(), hasManage(player), scope, ownerUuid)) {
            player.sendSystemMessage(Component.translatable("mctradingpartners.status.open_denied"));
            return;
        }
        List<ServerShopStore.ListEntry> raw = ServerShopStore.listEntries(scope, ownerUuid);
        List<OpenShopListPayload.Entry> entries = new ArrayList<>(raw.size());
        for (ServerShopStore.ListEntry e : raw) {
            entries.add(new OpenShopListPayload.Entry(e.shopId(), e.offerCount()));
        }
        OpenShopListPayload.sendTo(
                player,
                scope.wire(),
                ownerUuid == null ? "" : ownerUuid.toString(),
                entries,
                false);
    }

    public static void openEditor(ServerPlayer player, ShopScope scope, UUID ownerUuid, String shopId)
            throws Exception {
        String id = ShopPaths.normalizeId(shopId);
        if (!ShopIdRules.isValid(id)) {
            player.sendSystemMessage(Component.translatable("mctradingpartners.status.invalid_shop_id"));
            return;
        }
        if (!ShopAccess.canEdit(player.getUUID(), hasManage(player), scope, ownerUuid)) {
            player.sendSystemMessage(Component.translatable("mctradingpartners.status.open_denied"));
            return;
        }
        SystemShop shop = ServerShopStore.loadOrCreate(scope, ownerUuid, id);
        OpenEditorPayload.sendTo(
                player,
                scope.wire(),
                ownerUuid == null ? "" : ownerUuid.toString(),
                id,
                TshopCodec.format(shop));
    }

    public static void createAndOpen(ServerPlayer player, ShopScope scope, UUID ownerUuid, String shopId)
            throws Exception {
        String id = ShopPaths.normalizeId(shopId);
        if (!ShopIdRules.isValid(id)) {
            player.sendSystemMessage(Component.translatable("mctradingpartners.status.invalid_shop_id"));
            return;
        }
        if (!ShopAccess.canEdit(player.getUUID(), hasManage(player), scope, ownerUuid)) {
            player.sendSystemMessage(Component.translatable("mctradingpartners.status.open_denied"));
            return;
        }
        if (ServerShopStore.exists(scope, ownerUuid, id)) {
            player.sendSystemMessage(Component.translatable("mctradingpartners.status.shop_exists", id));
            return;
        }
        SystemShop shop = ServerShopStore.createNew(scope, ownerUuid, id);
        ServerShopCatalog.reload();
        MCTradingPartners.LOGGER.info("Created shop via list scope={} owner={} id={}", scope, ownerUuid, id);
        OpenEditorPayload.sendTo(
                player,
                scope.wire(),
                ownerUuid == null ? "" : ownerUuid.toString(),
                id,
                TshopCodec.format(shop));
    }

    public static void deleteAndRefresh(ServerPlayer player, ShopScope scope, UUID ownerUuid, String shopId)
            throws Exception {
        String id = ShopPaths.normalizeId(shopId);
        if (!ShopIdRules.isValid(id)) {
            player.sendSystemMessage(Component.translatable("mctradingpartners.status.invalid_shop_id"));
            return;
        }
        if (!ShopAccess.canEdit(player.getUUID(), hasManage(player), scope, ownerUuid)) {
            player.sendSystemMessage(Component.translatable("mctradingpartners.status.open_denied"));
            return;
        }
        try {
            boolean deleted = ServerShopStore.deleteIfEmpty(scope, ownerUuid, id);
            if (!deleted) {
                player.sendSystemMessage(Component.translatable("mctradingpartners.status.shop_not_found", id));
                return;
            }
            ServerShopCatalog.reload();
            player.sendSystemMessage(Component.translatable("mctradingpartners.status.shop_deleted", id));
            sendList(player, scope, ownerUuid);
        } catch (java.io.IOException e) {
            if (e.getMessage() != null && e.getMessage().startsWith("shop not empty")) {
                player.sendSystemMessage(Component.translatable(
                        "mctradingpartners.status.delete_not_empty", id));
            } else {
                throw e;
            }
        }
    }

    public static void sendTradeList(ServerPlayer player, UUID ownerUuid) throws Exception {
        List<ServerShopStore.ListEntry> raw = ServerShopStore.listEntries(ShopScope.PERSONAL, ownerUuid);
        List<OpenShopListPayload.Entry> entries = new ArrayList<>(raw.size());
        for (ServerShopStore.ListEntry entry : raw) {
            entries.add(new OpenShopListPayload.Entry(entry.shopId(), entry.offerCount()));
        }
        OpenShopListPayload.sendTo(player, ShopScope.PERSONAL.wire(), ownerUuid.toString(), entries, true);
    }

    public static void sendSystemTradeList(ServerPlayer player) throws Exception {
        List<ServerShopStore.ListEntry> raw = ServerShopStore.listEntries(ShopScope.SYSTEM, null);
        List<OpenShopListPayload.Entry> entries = new ArrayList<>(raw.size());
        for (ServerShopStore.ListEntry entry : raw) {
            entries.add(new OpenShopListPayload.Entry(entry.shopId(), entry.offerCount()));
        }
        OpenShopListPayload.sendTo(player, ShopScope.SYSTEM.wire(), "system", entries, true);
    }

    public static void openTrade(ServerPlayer player, UUID ownerUuid, String shopId) throws Exception {
        openTrade(player, ShopScope.PERSONAL, ownerUuid, shopId);
    }

    public static void openTrade(ServerPlayer player, ShopScope scope, UUID ownerUuid, String shopId) throws Exception {
        String id = ShopPaths.normalizeId(shopId);
        if (scope == ShopScope.SYSTEM) {
            if (!ShopIdRules.isValid(id) || !ServerShopStore.exists(ShopScope.SYSTEM, null, id)) {
                player.sendSystemMessage(Component.translatable("mctradingpartners.status.shop_not_found", id));
                return;
            }
            SystemShop shop = ServerShopStore.loadOrCreate(ShopScope.SYSTEM, null, id);
            long day = player.server.overworld().getDayTime() / 24000L;
            SystemRestock.apply(shop, day);
            ServerShopStore.save(ShopScope.SYSTEM, null, id, shop);
            OpenTradePayload.sendTo(player, "system", id, TshopCodec.format(shop), hasManage(player));
            return;
        }
        if (!ShopIdRules.isValid(id) || ownerUuid == null
                || !ServerShopStore.exists(ShopScope.PERSONAL, ownerUuid, id)) {
            player.sendSystemMessage(Component.translatable("mctradingpartners.status.shop_not_found", id));
            return;
        }
        SystemShop shop = ServerShopStore.loadOrCreate(ShopScope.PERSONAL, ownerUuid, id);
        OpenTradePayload.sendTo(
                player,
                ownerUuid.toString(),
                id,
                TshopCodec.format(shop),
                player.getUUID().equals(ownerUuid));
    }
}

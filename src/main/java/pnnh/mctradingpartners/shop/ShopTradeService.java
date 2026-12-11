package pnnh.mctradingpartners.shop;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

import pnnh.mctradingpartners.shop.model.StoredStack;
import pnnh.mctradingpartners.shop.model.SystemShop;

import net.minecraft.server.level.ServerPlayer;

/**
 * System shop trades. One lock per shop file.
 */
public final class ShopTradeService {
    private static final ConcurrentHashMap<String, Object> LOCKS = new ConcurrentHashMap<>();

    private ShopTradeService() {
    }

    public static String buy(ServerPlayer player, String shopId, String offerId, int qty) {
        ShopTradeRules.Take[] held = new ShopTradeRules.Take[1];
        String error = withShop(player, shopId, shop -> {
            ShopTradeRules.Take take = ShopTradeRules.buy(shop, offerId, qty);
            if (take.fail() != ShopTradeRules.Fail.OK) {
                return key(take.fail());
            }
            if (!LcMoney.extract(player, take.copper())) {
                return "mctradingpartners.status.cannot_afford";
            }
            held[0] = take;
            return "";
        });
        if (held[0] == null) {
            return error;
        }
        if (!error.isEmpty()) {
            LcMoney.insertOrDrop(player, held[0].copper());
            return error;
        }
        for (StoredStack stack : held[0].moved()) {
            ShopItems.give(player, ShopItems.toStack(stack, player.registryAccess()));
        }
        return "";
    }

    public static String sell(ServerPlayer player, String shopId, String itemId, int qty) {
        List<StoredStack> taken = ShopItems.removeByItemId(player, itemId, qty);
        if (taken.isEmpty()) {
            return "mctradingpartners.status.missing_items";
        }
        ShopTradeRules.Take[] held = new ShopTradeRules.Take[1];
        String error = withShop(player, shopId, shop -> {
            ShopTradeRules.Take take = ShopTradeRules.sellToShop(shop, itemId, taken);
            if (take.fail() != ShopTradeRules.Fail.OK) {
                return key(take.fail());
            }
            held[0] = take;
            return "";
        });
        if (held[0] == null || !error.isEmpty()) {
            returnItems(player, taken);
            return error.isEmpty() ? "mctradingpartners.status.save_failed" : error;
        }
        LcMoney.insertOrDrop(player, held[0].copper());
        return "";
    }

    private static String withShop(ServerPlayer player, String shopId, ShopWork work) {
        String id = ShopPaths.normalizeId(shopId);
        if (!ShopIdRules.isValid(id)) {
            return "mctradingpartners.status.load_failed";
        }
        if (!ServerShopStore.exists(id)) {
            return "mctradingpartners.status.load_failed";
        }
        Path file = ShopPaths.fileFor(id);
        synchronized (LOCKS.computeIfAbsent(file.toString(), key -> new Object())) {
            try {
                SystemShop shop = ServerShopStore.loadOrCreate(id);
                long day = player.server.overworld().getDayTime() / 24000L;
                SystemRestock.apply(shop, day);
                String error = work.apply(shop);
                if (!error.isEmpty()) {
                    return error;
                }
                ServerShopStore.save(id, shop);
                ServerShopCatalog.reload();
                return "";
            } catch (IOException e) {
                return "mctradingpartners.status.save_failed";
            }
        }
    }

    private static void returnItems(ServerPlayer player, List<StoredStack> taken) {
        for (StoredStack stack : taken) {
            ShopItems.give(player, ShopItems.toStack(stack, player.registryAccess()));
        }
    }

    private static String key(ShopTradeRules.Fail fail) {
        return switch (fail) {
            case OK -> "";
            case BAD_QTY -> "mctradingpartners.status.bad_quantity";
            case NO_STOCK -> "mctradingpartners.status.no_stock";
            case BAD_PRICE -> "mctradingpartners.status.price_out_of_range";
            case CASHIER -> "mctradingpartners.status.cashier_short";
            case CASHIER_FULL -> "mctradingpartners.status.cashier_full";
            case QUOTA -> "mctradingpartners.status.quota_short";
            case MISSING -> "mctradingpartners.status.missing_offer";
        };
    }

    @FunctionalInterface
    private interface ShopWork {
        String apply(SystemShop shop) throws IOException;
    }
}

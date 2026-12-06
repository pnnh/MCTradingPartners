package pnnh.mctradingpartners.shop;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import pnnh.mctradingpartners.shop.model.ShopOffer;
import pnnh.mctradingpartners.shop.model.StoredStack;
import pnnh.mctradingpartners.shop.model.SystemShop;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Personal-shop trades. One lock per shop file.
 */
public final class ShopTradeService {
    private static final ConcurrentHashMap<String, Object> LOCKS = new ConcurrentHashMap<>();

    private ShopTradeService() {
    }

    public static String buy(ServerPlayer player, UUID owner, String shopId, String offerId, int qty) {
        ShopTradeRules.Take[] held = new ShopTradeRules.Take[1];
        String error = withShop(owner, shopId, shop -> {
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

    public static String sell(ServerPlayer player, UUID owner, String shopId, String itemId, int qty) {
        List<StoredStack> taken = ShopItems.removeByItemId(player, itemId, qty);
        if (taken.isEmpty()) {
            return "mctradingpartners.status.missing_items";
        }
        ShopTradeRules.Take[] held = new ShopTradeRules.Take[1];
        String error = withShop(owner, shopId, shop -> {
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

    public static String depositMoney(ServerPlayer player, UUID owner, String shopId, long copper) {
        if (!player.getUUID().equals(owner)) {
            return "mctradingpartners.status.save_denied";
        }
        if (copper < 1) {
            return "mctradingpartners.status.bad_quantity";
        }
        boolean[] paid = {false};
        String error = withShop(owner, shopId, shop -> {
            if (!LcMoney.extract(player, copper)) {
                return "mctradingpartners.status.cannot_afford";
            }
            paid[0] = true;
            shop.setCashierCopper(shop.cashierCopper() + copper);
            shop.setSchemaVersion(SystemShop.LEDGER_VERSION);
            return "";
        });
        if (paid[0] && !error.isEmpty()) {
            LcMoney.insertOrDrop(player, copper);
        }
        return error;
    }

    public static String withdrawMoney(ServerPlayer player, UUID owner, String shopId, long copper) {
        if (!player.getUUID().equals(owner)) {
            return "mctradingpartners.status.save_denied";
        }
        long[] amount = {0L};
        String error = withShop(owner, shopId, shop -> {
            long take = copper < 0 ? shop.cashierCopper() : copper;
            if (take < 1 || take > shop.cashierCopper()) {
                return "mctradingpartners.status.cashier_short";
            }
            shop.setCashierCopper(shop.cashierCopper() - take);
            shop.setSchemaVersion(SystemShop.LEDGER_VERSION);
            amount[0] = take;
            return "";
        });
        if (error.isEmpty() && amount[0] > 0) {
            LcMoney.insertOrDrop(player, amount[0]);
        }
        return error;
    }

    public static String withdrawItems(ServerPlayer player, UUID owner, String shopId, String itemId, int count) {
        if (!player.getUUID().equals(owner)) {
            return "mctradingpartners.status.save_denied";
        }
        java.util.ArrayList<StoredStack> held = new java.util.ArrayList<>();
        String error = withShop(owner, shopId, shop -> {
            int need = count < 0 ? shop.receivedCount(itemId) : count;
            if (need < 1) {
                return "mctradingpartners.status.bad_quantity";
            }
            List<StoredStack> taken = ShopTradeRules.takeMatching(shop.received(), itemId, need);
            if (ShopTradeRules.countOf(taken) < need) {
                shop.received().addAll(taken);
                return "mctradingpartners.status.no_stock";
            }
            shop.setSchemaVersion(SystemShop.LEDGER_VERSION);
            held.addAll(taken);
            return "";
        });
        if (error.isEmpty()) {
            for (StoredStack stack : held) {
                ShopItems.give(player, ShopItems.toStack(stack, player.registryAccess()));
            }
        }
        return error;
    }

    public static String toggleAutoList(ServerPlayer player, UUID owner, String shopId, String offerId) {
        if (!player.getUUID().equals(owner)) {
            return "mctradingpartners.status.save_denied";
        }
        return withShop(owner, shopId, shop -> {
            ShopOffer offer = ShopPriceRules.findById(shop, offerId);
            if (offer == null || offer.side() != pnnh.mctradingpartners.shop.model.TradeSide.BUYBACK) {
                return "mctradingpartners.status.missing_offer";
            }
            offer.setAutoList(!offer.autoList());
            shop.setSchemaVersion(SystemShop.LEDGER_VERSION);
            return "";
        });
    }

    public static String depositStack(ServerPlayer player, UUID owner, String shopId, ItemStack stack) {
        if (!player.getUUID().equals(owner) || stack.isEmpty()) {
            return "mctradingpartners.status.bad_quantity";
        }
        StoredStack stored = ShopItems.fromStack(stack, player.registryAccess());
        String error = withShop(owner, shopId, shop -> {
            ShopTradeRules.deposit(shop, stored);
            return "";
        });
        if (error.isEmpty()) {
            stack.setCount(0);
        }
        return error;
    }

    private static String withShop(UUID owner, String shopId, ShopWork work) {
        String id = ShopPaths.normalizeId(shopId);
        if (!ShopIdRules.isValid(id) || !ServerShopStore.exists(ShopScope.PERSONAL, owner, id)) {
            return "mctradingpartners.status.load_failed";
        }
        Path file = ShopPaths.fileFor(ShopScope.PERSONAL, owner, id);
        synchronized (LOCKS.computeIfAbsent(file.toString(), key -> new Object())) {
            try {
                SystemShop shop = ServerShopStore.loadOrCreate(ShopScope.PERSONAL, owner, id);
                String error = work.apply(shop);
                if (!error.isEmpty()) {
                    return error;
                }
                ServerShopStore.save(ShopScope.PERSONAL, owner, id, shop);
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
            case QUOTA -> "mctradingpartners.status.quota_short";
            case RECEIVED_FULL -> "mctradingpartners.status.received_full";
            case MISSING -> "mctradingpartners.status.missing_offer";
        };
    }

    @FunctionalInterface
    private interface ShopWork {
        String apply(SystemShop shop) throws IOException;
    }
}

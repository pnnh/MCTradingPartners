package pnnh.mctradingpartners.shop;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import pnnh.mctradingpartners.config.TradingConfig;
import pnnh.mctradingpartners.shop.model.ShopOffer;
import pnnh.mctradingpartners.shop.model.StoredStack;
import pnnh.mctradingpartners.shop.model.SystemShop;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Personal and system shop trades. One lock per shop file.
 */
public final class ShopTradeService {
    private static final ConcurrentHashMap<String, Object> LOCKS = new ConcurrentHashMap<>();

    private ShopTradeService() {
    }

    public static String buy(ServerPlayer player, ShopScope scope, UUID owner, String shopId, String offerId, int qty) {
        ShopTradeRules.Take[] held = new ShopTradeRules.Take[1];
        String error = withShop(player, scope, owner, shopId, shop -> {
            ShopTradeRules.Take take = ShopTradeRules.buy(shop, offerId, qty, scope);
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

    /** Personal-shop overload. */
    public static String buy(ServerPlayer player, UUID owner, String shopId, String offerId, int qty) {
        return buy(player, ShopScope.PERSONAL, owner, shopId, offerId, qty);
    }

    public static String sell(ServerPlayer player, ShopScope scope, UUID owner, String shopId, String itemId, int qty) {
        List<StoredStack> taken = ShopItems.removeByItemId(player, itemId, qty);
        if (taken.isEmpty()) {
            return "mctradingpartners.status.missing_items";
        }
        ShopTradeRules.Take[] held = new ShopTradeRules.Take[1];
        String error = withShop(player, scope, owner, shopId, shop -> {
            ShopTradeRules.Take take = ShopTradeRules.sellToShop(shop, itemId, taken, scope);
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

    public static String sell(ServerPlayer player, UUID owner, String shopId, String itemId, int qty) {
        return sell(player, ShopScope.PERSONAL, owner, shopId, itemId, qty);
    }

    public static String depositMoney(ServerPlayer player, ShopScope scope, UUID owner, String shopId, long copper) {
        if (scope == ShopScope.SYSTEM) {
            return "mctradingpartners.status.save_denied";
        }
        if (!canManageLedger(player, scope, owner)) {
            return "mctradingpartners.status.save_denied";
        }
        if (copper < 1) {
            return "mctradingpartners.status.bad_quantity";
        }
        boolean[] paid = {false};
        String error = withShop(player, scope, owner, shopId, shop -> {
            if (scope == ShopScope.SYSTEM && shop.cashierCopper() + copper > shop.cashierCapCopper()) {
                return "mctradingpartners.status.cashier_full";
            }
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

    public static String depositMoney(ServerPlayer player, UUID owner, String shopId, long copper) {
        return depositMoney(player, ShopScope.PERSONAL, owner, shopId, copper);
    }

    public static String withdrawMoney(ServerPlayer player, ShopScope scope, UUID owner, String shopId, long copper) {
        if (scope == ShopScope.SYSTEM) {
            return "mctradingpartners.status.save_denied";
        }
        if (!canManageLedger(player, scope, owner)) {
            return "mctradingpartners.status.save_denied";
        }
        long[] amount = {0L};
        String error = withShop(player, scope, owner, shopId, shop -> {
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

    public static String withdrawMoney(ServerPlayer player, UUID owner, String shopId, long copper) {
        return withdrawMoney(player, ShopScope.PERSONAL, owner, shopId, copper);
    }

    public static String withdrawItems(ServerPlayer player, ShopScope scope, UUID owner, String shopId, String itemId, int count) {
        if (scope == ShopScope.SYSTEM) {
            return "mctradingpartners.status.save_denied";
        }
        if (!canManageLedger(player, scope, owner)) {
            return "mctradingpartners.status.save_denied";
        }
        java.util.ArrayList<StoredStack> held = new java.util.ArrayList<>();
        String error = withShop(player, scope, owner, shopId, shop -> {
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

    public static String withdrawItems(ServerPlayer player, UUID owner, String shopId, String itemId, int count) {
        return withdrawItems(player, ShopScope.PERSONAL, owner, shopId, itemId, count);
    }

    public static String toggleAutoList(ServerPlayer player, ShopScope scope, UUID owner, String shopId, String offerId) {
        if (scope == ShopScope.SYSTEM) {
            return "mctradingpartners.status.save_denied";
        }
        if (!canManageLedger(player, scope, owner)) {
            return "mctradingpartners.status.save_denied";
        }
        return withShop(player, scope, owner, shopId, shop -> {
            ShopOffer offer = ShopPriceRules.findById(shop, offerId);
            if (offer == null || offer.side() != pnnh.mctradingpartners.shop.model.TradeSide.BUYBACK) {
                return "mctradingpartners.status.missing_offer";
            }
            offer.setAutoList(!offer.autoList());
            shop.setSchemaVersion(SystemShop.LEDGER_VERSION);
            return "";
        });
    }

    public static String toggleAutoList(ServerPlayer player, UUID owner, String shopId, String offerId) {
        return toggleAutoList(player, ShopScope.PERSONAL, owner, shopId, offerId);
    }

    public static String depositStack(ServerPlayer player, UUID owner, String shopId, ItemStack stack) {
        if (!player.getUUID().equals(owner) || stack.isEmpty()) {
            return "mctradingpartners.status.bad_quantity";
        }
        StoredStack stored = ShopItems.fromStack(stack, player.registryAccess());
        String error = withShop(player, ShopScope.PERSONAL, owner, shopId, shop -> {
            ShopTradeRules.deposit(shop, stored);
            return "";
        });
        if (error.isEmpty()) {
            stack.setCount(0);
        }
        return error;
    }

    public static boolean canManageLedger(ServerPlayer player, ShopScope scope, UUID owner) {
        if (scope == ShopScope.SYSTEM) {
            return player.hasPermissions(TradingConfig.MANAGE_PERMISSION_LEVEL.get());
        }
        return owner != null && player.getUUID().equals(owner);
    }

    private static String withShop(ServerPlayer player, ShopScope scope, UUID owner, String shopId, ShopWork work) {
        String id = ShopPaths.normalizeId(shopId);
        if (!ShopIdRules.isValid(id)) {
            return "mctradingpartners.status.load_failed";
        }
        if (scope == ShopScope.PERSONAL) {
            if (owner == null || !ServerShopStore.exists(ShopScope.PERSONAL, owner, id)) {
                return "mctradingpartners.status.load_failed";
            }
        } else if (!ServerShopStore.exists(ShopScope.SYSTEM, null, id)) {
            return "mctradingpartners.status.load_failed";
        }
        Path file = scope == ShopScope.PERSONAL
                ? ShopPaths.fileFor(ShopScope.PERSONAL, owner, id)
                : ShopPaths.fileFor(ShopScope.SYSTEM, null, id);
        synchronized (LOCKS.computeIfAbsent(file.toString(), key -> new Object())) {
            try {
                SystemShop shop = scope == ShopScope.PERSONAL
                        ? ServerShopStore.loadOrCreate(ShopScope.PERSONAL, owner, id)
                        : ServerShopStore.loadOrCreate(ShopScope.SYSTEM, null, id);
                if (scope == ShopScope.SYSTEM) {
                    long day = player.server.overworld().getDayTime() / 24000L;
                    SystemRestock.apply(shop, day);
                }
                String error = work.apply(shop);
                if (!error.isEmpty()) {
                    return error;
                }
                if (scope == ShopScope.PERSONAL) {
                    ServerShopStore.save(ShopScope.PERSONAL, owner, id, shop);
                } else {
                    ServerShopStore.save(ShopScope.SYSTEM, null, id, shop);
                }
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
            case RECEIVED_FULL -> "mctradingpartners.status.received_full";
            case MISSING -> "mctradingpartners.status.missing_offer";
        };
    }

    @FunctionalInterface
    private interface ShopWork {
        String apply(SystemShop shop) throws IOException;
    }
}

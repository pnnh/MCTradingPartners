package pnnh.mctradingpartners.shop;

import java.util.ArrayList;
import java.util.List;

import pnnh.mctradingpartners.shop.model.QuotaMode;
import pnnh.mctradingpartners.shop.model.ShopOffer;
import pnnh.mctradingpartners.shop.model.StoredStack;
import pnnh.mctradingpartners.shop.model.SupplyMode;
import pnnh.mctradingpartners.shop.model.SystemShop;
import pnnh.mctradingpartners.shop.model.TradeSide;

/**
 * Shop stock math. Does not touch players or files.
 */
public final class ShopTradeRules {
    public enum Fail {
        OK,
        BAD_QTY,
        NO_STOCK,
        BAD_PRICE,
        CASHIER,
        CASHIER_FULL,
        QUOTA,
        RECEIVED_FULL,
        MISSING
    }

    public record Take(Fail fail, long copper, List<StoredStack> moved) {
        public static Take error(Fail fail) {
            return new Take(fail, 0L, List.of());
        }
    }

    private ShopTradeRules() {
    }

    public static long cost(int price, int qty) {
        if (!ShopPriceRules.validPrice(price) || qty < 1) {
            return -1L;
        }
        return (long) price * qty;
    }

    /** Personal shop buy (physical stacks only). */
    public static Take buy(SystemShop shop, String offerId, int qty) {
        return buy(shop, offerId, qty, ShopScope.PERSONAL);
    }

    public static Take buy(SystemShop shop, String offerId, int qty, ShopScope scope) {
        if (qty < 1) {
            return Take.error(Fail.BAD_QTY);
        }
        ShopOffer offer = ShopPriceRules.findById(shop, offerId);
        if (offer == null || offer.side() != TradeSide.SELL_TO_PLAYER) {
            return Take.error(Fail.MISSING);
        }
        long copper = cost(offer.priceUnits(), qty);
        if (copper < 0) {
            return Take.error(Fail.BAD_PRICE);
        }
        if (scope == ShopScope.SYSTEM) {
            long nextCashier = shop.cashierCopper() + copper;
            if (nextCashier > shop.cashierCapCopper()) {
                return Take.error(Fail.CASHIER_FULL);
            }
        }
        List<StoredStack> moved;
        SupplyMode supply = scope == ShopScope.SYSTEM ? offer.supply() : SupplyMode.PHYSICAL;
        if (scope == ShopScope.SYSTEM && supply == SupplyMode.PHYSICAL) {
            return Take.error(Fail.NO_STOCK);
        }
        switch (supply) {
            case PHYSICAL -> {
                if (offer.physicalCount() < qty) {
                    return Take.error(Fail.NO_STOCK);
                }
                moved = takeStacks(offer.stacks(), qty);
            }
            case UNLIMITED -> moved = voidStacks(offer.itemId(), qty);
            case STATIC, TIMED -> {
                if (offer.stock() < qty) {
                    return Take.error(Fail.NO_STOCK);
                }
                offer.setStock(offer.stock() - qty);
                moved = voidStacks(offer.itemId(), qty);
            }
            default -> {
                return Take.error(Fail.NO_STOCK);
            }
        }
        shop.setCashierCopper(shop.cashierCopper() + copper);
        shop.setSchemaVersion(SystemShop.LEDGER_VERSION);
        return new Take(Fail.OK, copper, moved);
    }

    public static Take sellToShop(SystemShop shop, String itemId, List<StoredStack> given) {
        return sellToShop(shop, itemId, given, ShopScope.PERSONAL);
    }

    public static Take sellToShop(SystemShop shop, String itemId, List<StoredStack> given, ShopScope scope) {
        int qty = count(given);
        if (qty < 1) {
            return Take.error(Fail.BAD_QTY);
        }
        ShopOffer buyback = ShopPriceRules.findBuyback(shop, itemId);
        if (buyback == null) {
            return Take.error(Fail.MISSING);
        }
        long copper = cost(buyback.priceUnits(), qty);
        if (copper < 0) {
            return Take.error(Fail.BAD_PRICE);
        }
        if (scope == ShopScope.SYSTEM) {
            boolean unlimited = buyback.quotaMode() == QuotaMode.UNLIMITED;
            if (!unlimited && buyback.quota() < qty) {
                return Take.error(Fail.QUOTA);
            }
            if (shop.cashierCopper() < copper) {
                return Take.error(Fail.CASHIER);
            }
            if (!unlimited) {
                buyback.setQuota(buyback.quota() - qty);
            }
            shop.setCashierCopper(shop.cashierCopper() - copper);
            shop.setSchemaVersion(SystemShop.LEDGER_VERSION);
            return new Take(Fail.OK, copper, List.copyOf(given));
        }
        if (buyback.quota() < qty) {
            return Take.error(Fail.QUOTA);
        }
        if (shop.cashierCopper() < copper) {
            return Take.error(Fail.CASHIER);
        }
        ShopOffer sell = ShopPriceRules.findSell(shop, itemId);
        boolean auto = buyback.autoList() && ShopSupplyRules.canAutoList(sell);
        if (scope == ShopScope.PERSONAL) {
            auto = buyback.autoList() && sell != null;
        }
        int receivedCap = ShopPriceRules.receivedCap(scope);
        if (!auto && shop.receivedCount(itemId) + qty > receivedCap) {
            return Take.error(Fail.RECEIVED_FULL);
        }
        buyback.setQuota(buyback.quota() - qty);
        shop.setCashierCopper(shop.cashierCopper() - copper);
        if (auto) {
            sell.stacks().addAll(given);
        } else {
            shop.received().addAll(given);
        }
        shop.setSchemaVersion(SystemShop.LEDGER_VERSION);
        return new Take(Fail.OK, copper, List.copyOf(given));
    }

    public static Take deposit(SystemShop shop, StoredStack stack) {
        if (stack.count() < 1 || stack.itemId().isBlank()) {
            return Take.error(Fail.BAD_QTY);
        }
        ShopOffer sell = ShopPriceRules.findSell(shop, stack.itemId());
        if (sell == null) {
            sell = new ShopOffer();
            sell.setSide(TradeSide.SELL_TO_PLAYER);
            sell.setItemId(stack.itemId());
            sell.setPriceUnits(1);
            sell.setSupply(SupplyMode.PHYSICAL);
            if (shop.categories().isEmpty()) {
                var category = new pnnh.mctradingpartners.shop.model.ShopCategory();
                category.setName("goods");
                shop.categories().add(category);
            }
            shop.categories().get(0).offers().add(sell);
        }
        if (!ShopPriceRules.validPrice(sell.priceUnits())) {
            sell.setPriceUnits(1);
        }
        sell.setSupply(SupplyMode.PHYSICAL);
        sell.stacks().add(stack);
        shop.setSchemaVersion(SystemShop.LEDGER_VERSION);
        return new Take(Fail.OK, 0L, List.of(stack));
    }

    static List<StoredStack> voidStacks(String itemId, int qty) {
        List<StoredStack> moved = new ArrayList<>();
        int left = qty;
        while (left > 0) {
            int chunk = Math.min(64, left);
            moved.add(new StoredStack(itemId, chunk));
            left -= chunk;
        }
        return moved;
    }

    static List<StoredStack> takeStacks(List<StoredStack> stacks, int qty) {
        List<StoredStack> taken = new ArrayList<>();
        int need = qty;
        for (int i = 0; i < stacks.size() && need > 0; i++) {
            StoredStack stack = stacks.get(i);
            int move = Math.min(need, stack.count());
            taken.add(new StoredStack(stack.itemId(), move, stack.components()));
            int left = stack.count() - move;
            if (left == 0) {
                stacks.remove(i);
                i--;
            } else {
                stacks.set(i, new StoredStack(stack.itemId(), left, stack.components()));
            }
            need -= move;
        }
        return taken;
    }

    public static int countOf(List<StoredStack> stacks) {
        int total = 0;
        for (StoredStack stack : stacks) {
            total += stack.count();
        }
        return total;
    }

    public static List<StoredStack> takeMatching(List<StoredStack> stacks, String itemId, int qty) {
        List<StoredStack> matching = new java.util.ArrayList<>();
        for (StoredStack stack : stacks) {
            if (itemId.equals(stack.itemId())) {
                matching.add(stack);
            }
        }
        List<StoredStack> taken = takeStacks(matching, qty);
        stacks.removeIf(stack -> itemId.equals(stack.itemId()));
        stacks.addAll(matching);
        return taken;
    }

    private static int count(List<StoredStack> stacks) {
        int total = 0;
        for (StoredStack stack : stacks) {
            total += stack.count();
        }
        return total;
    }
}

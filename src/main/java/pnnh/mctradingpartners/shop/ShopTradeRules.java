package pnnh.mctradingpartners.shop;

import java.util.ArrayList;
import java.util.List;

import pnnh.mctradingpartners.shop.model.ShopOffer;
import pnnh.mctradingpartners.shop.model.StoredStack;
import pnnh.mctradingpartners.shop.model.SystemShop;
import pnnh.mctradingpartners.shop.model.TradeSide;

/**
 * System shop trade math. Sell and buyback are unlimited; only the cashier gates them.
 */
public final class ShopTradeRules {
    public enum Fail {
        OK,
        BAD_QTY,
        BAD_PRICE,
        CASHIER,
        CASHIER_FULL,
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

    /** True when {@code cashier + cost} would pass {@code cap}, without overflowing. */
    public static boolean fitsCashier(long cashier, long cost, long cap) {
        if (cost < 0 || cashier < 0 || cap < 1L) {
            return false;
        }
        long room = cap - cashier;
        return room >= 0 && cost <= room;
    }

    public static Take buy(SystemShop shop, String offerId, int qty) {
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
        if (!fitsCashier(shop.cashierCopper(), copper, shop.cashierCapCopper())) {
            return Take.error(Fail.CASHIER_FULL);
        }
        shop.setCashierCopper(shop.cashierCopper() + copper);
        shop.setSchemaVersion(SystemShop.LEDGER_VERSION);
        return new Take(Fail.OK, copper, voidStacks(offer.itemId(), qty));
    }

    public static Take sellToShop(SystemShop shop, String itemId, List<StoredStack> given) {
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
        if (shop.cashierCopper() < copper) {
            return Take.error(Fail.CASHIER);
        }
        shop.setCashierCopper(shop.cashierCopper() - copper);
        shop.setSchemaVersion(SystemShop.LEDGER_VERSION);
        return new Take(Fail.OK, copper, List.copyOf(given));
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

    private static int count(List<StoredStack> stacks) {
        int total = 0;
        for (StoredStack stack : stacks) {
            total += stack.count();
        }
        return total;
    }
}

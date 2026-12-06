package pnnh.mctradingpartners.shop;

import java.util.ArrayList;
import java.util.List;

import pnnh.mctradingpartners.shop.model.ShopOffer;
import pnnh.mctradingpartners.shop.model.StoredStack;
import pnnh.mctradingpartners.shop.model.SystemShop;
import pnnh.mctradingpartners.shop.model.TradeSide;

/**
 * Personal-shop stock math. Does not touch players or files.
 */
public final class ShopTradeRules {
    public enum Fail {
        OK,
        BAD_QTY,
        NO_STOCK,
        BAD_PRICE,
        CASHIER,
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
        if (offer.physicalCount() < qty) {
            return Take.error(Fail.NO_STOCK);
        }
        List<StoredStack> moved = takeStacks(offer.stacks(), qty);
        shop.setCashierCopper(shop.cashierCopper() + copper);
        shop.setSchemaVersion(SystemShop.LEDGER_VERSION);
        return new Take(Fail.OK, copper, moved);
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
        if (buyback.quota() < qty) {
            return Take.error(Fail.QUOTA);
        }
        if (shop.cashierCopper() < copper) {
            return Take.error(Fail.CASHIER);
        }
        ShopOffer sell = ShopPriceRules.findSell(shop, itemId);
        boolean auto = buyback.autoList() && sell != null;
        if (!auto && shop.receivedCount(itemId) + qty > ShopPriceRules.PERSONAL_CAP) {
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
        sell.stacks().add(stack);
        shop.setSchemaVersion(SystemShop.LEDGER_VERSION);
        return new Take(Fail.OK, 0L, List.of(stack));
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

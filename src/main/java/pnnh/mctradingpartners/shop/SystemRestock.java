package pnnh.mctradingpartners.shop;

import pnnh.mctradingpartners.shop.model.QuotaMode;
import pnnh.mctradingpartners.shop.model.ShopCategory;
import pnnh.mctradingpartners.shop.model.ShopOffer;
import pnnh.mctradingpartners.shop.model.SupplyMode;
import pnnh.mctradingpartners.shop.model.SystemShop;
import pnnh.mctradingpartners.shop.model.TradeSide;

/**
 * Lazy overworld-day restock for system shops. Pure math; no world access.
 */
public final class SystemRestock {
    private SystemRestock() {
    }

    /**
     * Apply timed restock for {@code elapsed} days and set {@code restockDay} to {@code currentDay}.
     */
    public static void apply(SystemShop shop, long currentDay) {
        long elapsed = Math.max(0L, currentDay - shop.restockDay());
        if (elapsed > 0) {
            for (ShopCategory category : shop.categories()) {
                for (ShopOffer offer : category.offers()) {
                    if (offer.side() == TradeSide.SELL_TO_PLAYER && offer.supply() == SupplyMode.TIMED) {
                        int perDay = offer.restockPerDay() > 0 ? offer.restockPerDay() : offer.stockCap();
                        long add = Math.min((long) Integer.MAX_VALUE, elapsed * (long) Math.max(0, perDay));
                        long next = Math.min(offer.stockCap(), (long) Math.max(0, offer.stock()) + add);
                        offer.setStock((int) next);
                    }
                    if (offer.side() == TradeSide.BUYBACK && offer.quotaMode() == QuotaMode.TIMED) {
                        int perDay = offer.restockPerDay() > 0 ? offer.restockPerDay() : offer.quotaCap();
                        long add = Math.min((long) Integer.MAX_VALUE, elapsed * (long) Math.max(0, perDay));
                        long next = Math.min(offer.quotaCap(), (long) Math.max(0, offer.quota()) + add);
                        offer.setQuota((int) next);
                    }
                }
            }
        }
        shop.setRestockDay(Math.max(0L, currentDay));
        shop.setSchemaVersion(SystemShop.LEDGER_VERSION);
    }
}

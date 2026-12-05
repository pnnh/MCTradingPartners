package pnnh.mctradingpartners.shop;

import pnnh.mctradingpartners.shop.model.ShopCategory;
import pnnh.mctradingpartners.shop.model.SystemShop;

/**
 * Pure delete eligibility: total offers across categories must be zero.
 */
public final class ShopDeleteGuard {
    private ShopDeleteGuard() {
    }

    public static int offerCount(SystemShop shop) {
        if (shop == null) {
            return 0;
        }
        int total = 0;
        for (ShopCategory category : shop.categories()) {
            total += category.offers().size();
        }
        return total;
    }

    public static boolean canDelete(SystemShop shop) {
        return offerCount(shop) == 0;
    }
}

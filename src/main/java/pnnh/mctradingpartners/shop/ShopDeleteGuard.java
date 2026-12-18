package pnnh.mctradingpartners.shop;

import pnnh.mctradingpartners.shop.model.ShopCategory;
import pnnh.mctradingpartners.shop.model.SystemShop;

/** Offer totals used by delete confirmation copy. Deletion itself is not gated on this count. */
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
}

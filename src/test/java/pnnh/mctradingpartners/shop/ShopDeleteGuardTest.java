package pnnh.mctradingpartners.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import pnnh.mctradingpartners.shop.model.ShopCategory;
import pnnh.mctradingpartners.shop.model.ShopOffer;
import pnnh.mctradingpartners.shop.model.SystemShop;

class ShopDeleteGuardTest {
    @Test
    void emptyShopDeletable() {
        SystemShop shop = new SystemShop();
        assertTrue(ShopDeleteGuard.canDelete(shop));
        assertEquals(0, ShopDeleteGuard.offerCount(shop));
    }

    @Test
    void emptyCategoryStillDeletable() {
        SystemShop shop = new SystemShop();
        shop.categories().add(new ShopCategory());
        assertTrue(ShopDeleteGuard.canDelete(shop));
    }

    @Test
    void offerBlocksDelete() {
        SystemShop shop = new SystemShop();
        ShopCategory cat = new ShopCategory();
        cat.offers().add(new ShopOffer());
        shop.categories().add(cat);
        assertFalse(ShopDeleteGuard.canDelete(shop));
        assertEquals(1, ShopDeleteGuard.offerCount(shop));
    }
}

package pnnh.mctradingpartners.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import pnnh.mctradingpartners.shop.model.ShopCategory;
import pnnh.mctradingpartners.shop.model.ShopOffer;
import pnnh.mctradingpartners.shop.model.SystemShop;

class ShopDeleteGuardTest {
    @Test
    void emptyShopHasNoOffers() {
        SystemShop shop = new SystemShop();
        assertEquals(0, ShopDeleteGuard.offerCount(shop));
    }

    @Test
    void emptyCategoryDoesNotCount() {
        SystemShop shop = new SystemShop();
        shop.categories().add(new ShopCategory());
        assertEquals(0, ShopDeleteGuard.offerCount(shop));
    }

    @Test
    void offersAreCounted() {
        SystemShop shop = new SystemShop();
        ShopCategory cat = new ShopCategory();
        cat.offers().add(new ShopOffer());
        shop.categories().add(cat);
        assertEquals(1, ShopDeleteGuard.offerCount(shop));
    }
}

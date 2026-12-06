package pnnh.mctradingpartners.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import pnnh.mctradingpartners.shop.model.QuotaMode;
import pnnh.mctradingpartners.shop.model.ShopCategory;
import pnnh.mctradingpartners.shop.model.ShopOffer;
import pnnh.mctradingpartners.shop.model.SupplyMode;
import pnnh.mctradingpartners.shop.model.SystemShop;
import pnnh.mctradingpartners.shop.model.TradeSide;

class SystemRestockTest {
    @Test
    void elapsedZeroDoesNotChangeStock() {
        SystemShop shop = timedShop(0, 64, 64);
        shop.setRestockDay(10);
        SystemRestock.apply(shop, 10);
        assertEquals(0, shop.categories().get(0).offers().get(0).stock());
        assertEquals(10, shop.restockDay());
    }

    @Test
    void restockCapsAtStockCap() {
        SystemShop shop = timedShop(0, 64, 64);
        shop.setRestockDay(0);
        SystemRestock.apply(shop, 3);
        assertEquals(64, shop.categories().get(0).offers().get(0).stock());
        assertEquals(3, shop.restockDay());
    }

    @Test
    void buybackTimedRestocks() {
        SystemShop shop = new SystemShop();
        ShopCategory category = new ShopCategory();
        ShopOffer buyback = new ShopOffer();
        buyback.setSide(TradeSide.BUYBACK);
        buyback.setItemId("minecraft:apple");
        buyback.setPriceUnits(8);
        buyback.setQuotaMode(QuotaMode.TIMED);
        buyback.setQuota(0);
        buyback.setQuotaCap(20);
        buyback.setRestockPerDay(5);
        category.offers().add(buyback);
        shop.categories().add(category);
        shop.setRestockDay(0);
        SystemRestock.apply(shop, 2);
        assertEquals(10, buyback.quota());
    }

    private static SystemShop timedShop(int stock, int cap, int perDay) {
        SystemShop shop = new SystemShop();
        ShopCategory category = new ShopCategory();
        ShopOffer sell = new ShopOffer();
        sell.setSide(TradeSide.SELL_TO_PLAYER);
        sell.setItemId("minecraft:apple");
        sell.setPriceUnits(10);
        sell.setSupply(SupplyMode.TIMED);
        sell.setStock(stock);
        sell.setStockCap(cap);
        sell.setRestockPerDay(perDay);
        category.offers().add(sell);
        shop.categories().add(category);
        return shop;
    }
}

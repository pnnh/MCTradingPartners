package pnnh.mctradingpartners.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import pnnh.mctradingpartners.shop.model.QuotaMode;
import pnnh.mctradingpartners.shop.model.ShopCategory;
import pnnh.mctradingpartners.shop.model.ShopOffer;
import pnnh.mctradingpartners.shop.model.SupplyMode;
import pnnh.mctradingpartners.shop.model.SystemShop;
import pnnh.mctradingpartners.shop.model.TradeSide;

class ShopPriceRulesTest {
    @Test
    void buybackCannotExceedSell() {
        SystemShop shop = shopWithSell(100);
        ShopOffer buyback = buyback(80);
        shop.categories().get(0).offers().add(buyback);
        assertEquals("", ShopPriceRules.violation(shop));
        buyback.setPriceUnits(101);
        assertEquals("mctradingpartners.status.buyback_above_sell", ShopPriceRules.violation(shop));
    }

    @Test
    void zeroAndHugePricesFail() {
        SystemShop shop = shopWithSell(0);
        assertEquals("mctradingpartners.status.price_out_of_range", ShopPriceRules.violation(shop));
        shop.categories().get(0).offers().get(0).setPriceUnits(1_000_000_000);
        assertEquals("mctradingpartners.status.price_out_of_range", ShopPriceRules.violation(shop));
    }

    @Test
    void unlimitedBuybackIsAllowed() {
        SystemShop shop = new SystemShop();
        ShopCategory category = new ShopCategory();
        ShopOffer offer = buyback(10);
        offer.setQuotaMode(QuotaMode.UNLIMITED);
        offer.setQuota(0);
        category.offers().add(offer);
        shop.categories().add(category);
        assertEquals("", ShopPriceRules.violation(shop));
    }

    private static SystemShop shopWithSell(int price) {
        SystemShop shop = new SystemShop();
        ShopCategory category = new ShopCategory();
        ShopOffer sell = new ShopOffer();
        sell.setSide(TradeSide.SELL_TO_PLAYER);
        sell.setItemId("minecraft:apple");
        sell.setPriceUnits(price);
        sell.setSupply(SupplyMode.STATIC);
        sell.setStock(1);
        category.offers().add(sell);
        shop.categories().add(category);
        return shop;
    }

    private static ShopOffer buyback(int price) {
        ShopOffer offer = new ShopOffer();
        offer.setSide(TradeSide.BUYBACK);
        offer.setItemId("minecraft:apple");
        offer.setPriceUnits(price);
        offer.setQuota(5);
        return offer;
    }
}

package pnnh.mctradingpartners.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import pnnh.mctradingpartners.shop.model.QuotaMode;
import pnnh.mctradingpartners.shop.model.ShopOffer;
import pnnh.mctradingpartners.shop.model.SupplyMode;
import pnnh.mctradingpartners.shop.model.SystemShop;
import pnnh.mctradingpartners.shop.model.TradeSide;

class ShopSupplyRulesTest {
    @Test
    void timedSellRequiresStockCap() {
        ShopOffer offer = new ShopOffer();
        offer.setSide(TradeSide.SELL_TO_PLAYER);
        offer.setSupply(SupplyMode.TIMED);
        offer.setStockCap(0);
        assertEquals("mctradingpartners.status.stock_cap_invalid", ShopSupplyRules.sellViolation(offer));
    }

    @Test
    void unlimitedBuyIgnoresStockAndHitsCashierCap() {
        SystemShop shop = new SystemShop();
        shop.setCashierCapCopper(15);
        shop.setCashierCopper(10);
        var category = new pnnh.mctradingpartners.shop.model.ShopCategory();
        ShopOffer sell = new ShopOffer();
        sell.setId("u");
        sell.setSide(TradeSide.SELL_TO_PLAYER);
        sell.setItemId("minecraft:apple");
        sell.setPriceUnits(10);
        sell.setSupply(SupplyMode.UNLIMITED);
        category.offers().add(sell);
        shop.categories().add(category);
        assertEquals(ShopTradeRules.Fail.CASHIER_FULL, ShopTradeRules.buy(shop, "u", 1).fail());
        shop.setCashierCopper(5);
        ShopTradeRules.Take take = ShopTradeRules.buy(shop, "u", 1);
        assertEquals(ShopTradeRules.Fail.OK, take.fail());
        assertEquals(15L, shop.cashierCopper());
        assertEquals(1, take.moved().size());
    }

    @Test
    void unlimitedBuybackIsAllowed() {
        ShopOffer offer = new ShopOffer();
        offer.setSide(TradeSide.BUYBACK);
        offer.setQuotaMode(QuotaMode.UNLIMITED);
        offer.setQuota(0);
        assertEquals("", ShopSupplyRules.buybackViolation(offer));
    }
}

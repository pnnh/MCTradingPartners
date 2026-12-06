package pnnh.mctradingpartners.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import pnnh.mctradingpartners.shop.model.ShopOffer;
import pnnh.mctradingpartners.shop.model.StoredStack;
import pnnh.mctradingpartners.shop.model.SupplyMode;
import pnnh.mctradingpartners.shop.model.SystemShop;
import pnnh.mctradingpartners.shop.model.TradeSide;

class ShopSupplyRulesTest {
    @Test
    void cannotLeavePhysicalWhileStacksRemain() {
        ShopOffer offer = new ShopOffer();
        offer.setSide(TradeSide.SELL_TO_PLAYER);
        offer.setSupply(SupplyMode.UNLIMITED);
        offer.stacks().add(new StoredStack("minecraft:apple", 1));
        assertEquals("mctradingpartners.status.physical_stock_must_clear", ShopSupplyRules.sellViolation(offer));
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
        assertEquals(ShopTradeRules.Fail.CASHIER_FULL,
                ShopTradeRules.buy(shop, "u", 1, ShopScope.SYSTEM).fail());
        shop.setCashierCopper(5);
        ShopTradeRules.Take take = ShopTradeRules.buy(shop, "u", 1, ShopScope.SYSTEM);
        assertEquals(ShopTradeRules.Fail.OK, take.fail());
        assertEquals(15L, shop.cashierCopper());
        assertEquals(1, take.moved().size());
    }

    @Test
    void autoListOnlyForPhysicalSell() {
        ShopOffer physical = new ShopOffer();
        physical.setSide(TradeSide.SELL_TO_PLAYER);
        physical.setSupply(SupplyMode.PHYSICAL);
        assertTrue(ShopSupplyRules.canAutoList(physical));
        ShopOffer unlimited = new ShopOffer();
        unlimited.setSide(TradeSide.SELL_TO_PLAYER);
        unlimited.setSupply(SupplyMode.UNLIMITED);
        assertFalse(ShopSupplyRules.canAutoList(unlimited));
    }
}

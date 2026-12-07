package pnnh.mctradingpartners.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import pnnh.mctradingpartners.shop.model.QuotaMode;
import pnnh.mctradingpartners.shop.model.ShopCategory;
import pnnh.mctradingpartners.shop.model.ShopOffer;
import pnnh.mctradingpartners.shop.model.StoredStack;
import pnnh.mctradingpartners.shop.model.SupplyMode;
import pnnh.mctradingpartners.shop.model.SystemShop;
import pnnh.mctradingpartners.shop.model.TradeSide;

class SystemShopTradeRulesTest {
    @Test
    void staticStockDecrements() {
        SystemShop shop = new SystemShop();
        ShopCategory category = new ShopCategory();
        ShopOffer sell = new ShopOffer();
        sell.setId("s");
        sell.setSide(TradeSide.SELL_TO_PLAYER);
        sell.setItemId("minecraft:apple");
        sell.setPriceUnits(5);
        sell.setSupply(SupplyMode.STATIC);
        sell.setStock(3);
        category.offers().add(sell);
        shop.categories().add(category);
        assertEquals(ShopTradeRules.Fail.OK, ShopTradeRules.buy(shop, "s", 2, ShopScope.SYSTEM).fail());
        assertEquals(1, sell.stock());
        assertEquals(ShopTradeRules.Fail.NO_STOCK, ShopTradeRules.buy(shop, "s", 2, ShopScope.SYSTEM).fail());
    }

    @Test
    void systemSellDestroysItemsAndIgnoresReceivedCap() {
        SystemShop shop = new SystemShop();
        shop.setCashierCopper(1_000_000);
        ShopCategory category = new ShopCategory();
        ShopOffer buyback = new ShopOffer();
        buyback.setSide(TradeSide.BUYBACK);
        buyback.setItemId("minecraft:apple");
        buyback.setPriceUnits(1);
        buyback.setQuota(10);
        category.offers().add(buyback);
        shop.categories().add(category);
        for (int i = 0; i < ShopPriceRules.SYSTEM_RECEIVED_CAP; i++) {
            shop.received().add(new StoredStack("minecraft:apple", 1));
        }
        assertEquals(ShopTradeRules.Fail.OK,
                ShopTradeRules.sellToShop(shop, "minecraft:apple",
                        List.of(new StoredStack("minecraft:apple", 1)), ShopScope.SYSTEM).fail());
        assertEquals(ShopPriceRules.SYSTEM_RECEIVED_CAP, shop.receivedCount("minecraft:apple"));
        assertEquals(9, buyback.quota());
        assertEquals(999_999L, shop.cashierCopper());
    }

    @Test
    void unlimitedBuybackStopsAtEmptyCashier() {
        SystemShop shop = new SystemShop();
        shop.setCashierCopper(15);
        ShopCategory category = new ShopCategory();
        ShopOffer buyback = new ShopOffer();
        buyback.setSide(TradeSide.BUYBACK);
        buyback.setItemId("minecraft:apple");
        buyback.setPriceUnits(10);
        buyback.setQuotaMode(QuotaMode.UNLIMITED);
        buyback.setQuota(0);
        category.offers().add(buyback);
        shop.categories().add(category);
        assertEquals(ShopTradeRules.Fail.OK,
                ShopTradeRules.sellToShop(shop, "minecraft:apple",
                        List.of(new StoredStack("minecraft:apple", 1)), ShopScope.SYSTEM).fail());
        assertEquals(0, buyback.quota());
        assertEquals(5L, shop.cashierCopper());
        assertEquals(0, shop.receivedCount("minecraft:apple"));
        assertEquals(ShopTradeRules.Fail.CASHIER,
                ShopTradeRules.sellToShop(shop, "minecraft:apple",
                        List.of(new StoredStack("minecraft:apple", 1)), ShopScope.SYSTEM).fail());
    }

    @Test
    void personalStillUsesPhysicalOnlyForBuy() {
        SystemShop shop = new SystemShop();
        ShopCategory category = new ShopCategory();
        ShopOffer sell = new ShopOffer();
        sell.setId("s");
        sell.setSide(TradeSide.SELL_TO_PLAYER);
        sell.setItemId("minecraft:apple");
        sell.setPriceUnits(5);
        sell.setSupply(SupplyMode.UNLIMITED);
        sell.setStock(99);
        category.offers().add(sell);
        shop.categories().add(category);
        assertEquals(ShopTradeRules.Fail.NO_STOCK, ShopTradeRules.buy(shop, "s", 1, ShopScope.PERSONAL).fail());
    }
}

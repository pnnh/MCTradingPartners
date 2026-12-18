package pnnh.mctradingpartners.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import pnnh.mctradingpartners.shop.model.ShopCategory;
import pnnh.mctradingpartners.shop.model.ShopOffer;
import pnnh.mctradingpartners.shop.model.StoredStack;
import pnnh.mctradingpartners.shop.model.SystemShop;
import pnnh.mctradingpartners.shop.model.TradeSide;

class SystemShopTradeRulesTest {
    @Test
    void buyIsUnlimitedUntilCashierIsFull() {
        SystemShop shop = new SystemShop();
        shop.setCashierCapCopper(15);
        ShopCategory category = new ShopCategory();
        ShopOffer sell = new ShopOffer();
        sell.setId("s");
        sell.setSide(TradeSide.SELL_TO_PLAYER);
        sell.setItemId("minecraft:apple");
        sell.setPriceUnits(5);
        category.offers().add(sell);
        shop.categories().add(category);
        assertEquals(ShopTradeRules.Fail.OK, ShopTradeRules.buy(shop, "s", 2).fail());
        assertEquals(10L, shop.cashierCopper());
        assertEquals(ShopTradeRules.Fail.OK, ShopTradeRules.buy(shop, "s", 1).fail());
        assertEquals(15L, shop.cashierCopper());
        assertEquals(ShopTradeRules.Fail.CASHIER_FULL, ShopTradeRules.buy(shop, "s", 1).fail());
    }

    @Test
    void systemSellDestroysItemsAndPaysFromCashier() {
        SystemShop shop = new SystemShop();
        shop.setCashierCopper(1_000_000);
        ShopCategory category = new ShopCategory();
        ShopOffer buyback = new ShopOffer();
        buyback.setSide(TradeSide.BUYBACK);
        buyback.setItemId("minecraft:apple");
        buyback.setPriceUnits(1);
        category.offers().add(buyback);
        shop.categories().add(category);
        ShopTradeRules.Take take = ShopTradeRules.sellToShop(shop, "minecraft:apple",
                List.of(new StoredStack("minecraft:apple", 1)));
        assertEquals(ShopTradeRules.Fail.OK, take.fail());
        assertEquals(1, take.moved().size());
        assertEquals(999_999L, shop.cashierCopper());
    }

    @Test
    void buybackStopsAtEmptyCashier() {
        SystemShop shop = new SystemShop();
        shop.setCashierCopper(15);
        ShopCategory category = new ShopCategory();
        ShopOffer buyback = new ShopOffer();
        buyback.setSide(TradeSide.BUYBACK);
        buyback.setItemId("minecraft:apple");
        buyback.setPriceUnits(10);
        category.offers().add(buyback);
        shop.categories().add(category);
        assertEquals(ShopTradeRules.Fail.OK,
                ShopTradeRules.sellToShop(shop, "minecraft:apple",
                        List.of(new StoredStack("minecraft:apple", 1))).fail());
        assertEquals(5L, shop.cashierCopper());
        assertEquals(ShopTradeRules.Fail.CASHIER,
                ShopTradeRules.sellToShop(shop, "minecraft:apple",
                        List.of(new StoredStack("minecraft:apple", 1))).fail());
    }
}

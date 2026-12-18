package pnnh.mctradingpartners.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import pnnh.mctradingpartners.shop.model.ShopCategory;
import pnnh.mctradingpartners.shop.model.ShopOffer;
import pnnh.mctradingpartners.shop.model.StoredStack;
import pnnh.mctradingpartners.shop.model.SystemShop;
import pnnh.mctradingpartners.shop.model.TradeSide;

class ShopTradeRulesTest {
    @Test
    void buyPaysCashierAndGivesVoidItems() {
        SystemShop shop = stocked();
        ShopTradeRules.Take take = ShopTradeRules.buy(shop, "sell", 2);
        assertEquals(ShopTradeRules.Fail.OK, take.fail());
        assertEquals(20L, take.copper());
        assertEquals(20L, shop.cashierCopper());
        assertEquals(2, take.moved().stream().mapToInt(StoredStack::count).sum());
    }

    @Test
    void buyRepeatsUntilCashierCap() {
        SystemShop shop = stocked();
        shop.setCashierCapCopper(25);
        assertEquals(ShopTradeRules.Fail.OK, ShopTradeRules.buy(shop, "sell", 2).fail());
        assertEquals(20L, shop.cashierCopper());
        assertEquals(ShopTradeRules.Fail.CASHIER_FULL, ShopTradeRules.buy(shop, "sell", 1).fail());
        assertEquals(20L, shop.cashierCopper());
    }

    @Test
    void sellPaysFromCashierAndStopsWhenEmpty() {
        SystemShop shop = stocked();
        shop.setCashierCopper(10);
        ShopOffer buyback = new ShopOffer();
        buyback.setSide(TradeSide.BUYBACK);
        buyback.setItemId("minecraft:apple");
        buyback.setPriceUnits(8);
        shop.categories().get(0).offers().add(buyback);
        assertEquals(ShopTradeRules.Fail.OK,
                ShopTradeRules.sellToShop(shop, "minecraft:apple",
                        List.of(new StoredStack("minecraft:apple", 1, "worn"))).fail());
        assertEquals(2L, shop.cashierCopper());
        assertEquals(ShopTradeRules.Fail.CASHIER,
                ShopTradeRules.sellToShop(shop, "minecraft:apple",
                        List.of(new StoredStack("minecraft:apple", 1))).fail());
        assertEquals(2L, shop.cashierCopper());
    }

    private static SystemShop stocked() {
        SystemShop shop = new SystemShop();
        ShopCategory category = new ShopCategory();
        ShopOffer sell = new ShopOffer();
        sell.setId("sell");
        sell.setSide(TradeSide.SELL_TO_PLAYER);
        sell.setItemId("minecraft:apple");
        sell.setPriceUnits(10);
        category.offers().add(sell);
        shop.categories().add(category);
        return shop;
    }
}

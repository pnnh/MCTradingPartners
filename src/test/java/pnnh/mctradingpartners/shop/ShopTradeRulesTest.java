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
    void legacyStockWithoutStacksCannotBeBought() {
        SystemShop shop = new SystemShop();
        ShopCategory category = new ShopCategory();
        ShopOffer sell = new ShopOffer();
        sell.setId("sell");
        sell.setItemId("minecraft:apple");
        sell.setPriceUnits(10);
        sell.setStock(99);
        category.offers().add(sell);
        shop.categories().add(category);
        assertEquals(ShopTradeRules.Fail.NO_STOCK, ShopTradeRules.buy(shop, "sell", 1).fail());
    }

    @Test
    void buyMovesStackAndPaysCashier() {
        SystemShop shop = stocked();
        ShopTradeRules.Take take = ShopTradeRules.buy(shop, "sell", 2);
        assertEquals(ShopTradeRules.Fail.OK, take.fail());
        assertEquals(20L, take.copper());
        assertEquals(20L, shop.cashierCopper());
        assertEquals(1, shop.categories().get(0).offers().get(0).physicalCount());
        assertEquals("damaged", take.moved().get(0).components());
    }

    @Test
    void sellKeepsComponentsAndStopsAtCap() {
        SystemShop shop = stocked();
        shop.setCashierCopper(1_000);
        ShopOffer buyback = new ShopOffer();
        buyback.setSide(TradeSide.BUYBACK);
        buyback.setItemId("minecraft:apple");
        buyback.setPriceUnits(8);
        buyback.setQuota(2);
        shop.categories().get(0).offers().add(buyback);
        StoredStack given = new StoredStack("minecraft:apple", 1, "worn");
        assertEquals(ShopTradeRules.Fail.OK, ShopTradeRules.sellToShop(shop, "minecraft:apple", List.of(given)).fail());
        assertEquals("worn", shop.received().get(0).components());
        shop.received().clear();
        shop.setCashierCopper(10_000);
        buyback.setQuota(700);
        for (int i = 0; i < 640; i++) {
            shop.received().add(new StoredStack("minecraft:apple", 1));
        }
        assertEquals(ShopTradeRules.Fail.RECEIVED_FULL,
                ShopTradeRules.sellToShop(shop, "minecraft:apple", List.of(new StoredStack("minecraft:apple", 1))).fail());
    }

    private static SystemShop stocked() {
        SystemShop shop = new SystemShop();
        ShopCategory category = new ShopCategory();
        ShopOffer sell = new ShopOffer();
        sell.setId("sell");
        sell.setSide(TradeSide.SELL_TO_PLAYER);
        sell.setItemId("minecraft:apple");
        sell.setPriceUnits(10);
        sell.stacks().add(new StoredStack("minecraft:apple", 3, "damaged"));
        category.offers().add(sell);
        shop.categories().add(category);
        return shop;
    }
}

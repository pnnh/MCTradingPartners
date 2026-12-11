package pnnh.mctradingpartners.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import pnnh.mctradingpartners.shop.model.ShopCategory;
import pnnh.mctradingpartners.shop.model.ShopOffer;
import pnnh.mctradingpartners.shop.model.StoredStack;
import pnnh.mctradingpartners.shop.model.SupplyMode;
import pnnh.mctradingpartners.shop.model.SystemShop;
import pnnh.mctradingpartners.shop.model.TradeSide;

class ShopTradeRulesTest {
    @Test
    void staticStockCanBeBought() {
        SystemShop shop = new SystemShop();
        ShopCategory category = new ShopCategory();
        ShopOffer sell = new ShopOffer();
        sell.setId("sell");
        sell.setItemId("minecraft:apple");
        sell.setPriceUnits(10);
        sell.setSupply(SupplyMode.STATIC);
        sell.setStock(99);
        category.offers().add(sell);
        shop.categories().add(category);
        assertEquals(ShopTradeRules.Fail.OK, ShopTradeRules.buy(shop, "sell", 1).fail());
        assertEquals(98, sell.stock());
    }

    @Test
    void buyDecrementsStockAndPaysCashier() {
        SystemShop shop = stocked();
        ShopTradeRules.Take take = ShopTradeRules.buy(shop, "sell", 2);
        assertEquals(ShopTradeRules.Fail.OK, take.fail());
        assertEquals(20L, take.copper());
        assertEquals(20L, shop.cashierCopper());
        assertEquals(1, shop.categories().get(0).offers().get(0).stock());
        assertEquals(2, take.moved().stream().mapToInt(StoredStack::count).sum());
    }

    @Test
    void sellDecrementsQuotaAndStopsWhenQuotaRunsOut() {
        SystemShop shop = stocked();
        shop.setCashierCopper(1_000);
        ShopOffer buyback = new ShopOffer();
        buyback.setSide(TradeSide.BUYBACK);
        buyback.setItemId("minecraft:apple");
        buyback.setPriceUnits(8);
        buyback.setQuota(1);
        shop.categories().get(0).offers().add(buyback);
        assertEquals(ShopTradeRules.Fail.OK,
                ShopTradeRules.sellToShop(shop, "minecraft:apple",
                        List.of(new StoredStack("minecraft:apple", 1, "worn"))).fail());
        assertEquals(0, buyback.quota());
        assertEquals(992L, shop.cashierCopper());
        assertEquals(ShopTradeRules.Fail.QUOTA,
                ShopTradeRules.sellToShop(shop, "minecraft:apple",
                        List.of(new StoredStack("minecraft:apple", 1))).fail());
    }

    private static SystemShop stocked() {
        SystemShop shop = new SystemShop();
        ShopCategory category = new ShopCategory();
        ShopOffer sell = new ShopOffer();
        sell.setId("sell");
        sell.setSide(TradeSide.SELL_TO_PLAYER);
        sell.setItemId("minecraft:apple");
        sell.setPriceUnits(10);
        sell.setSupply(SupplyMode.STATIC);
        sell.setStock(3);
        category.offers().add(sell);
        shop.categories().add(category);
        return shop;
    }
}

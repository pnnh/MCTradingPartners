package pnnh.mctradingpartners.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import pnnh.mctradingpartners.shop.model.ShopCategory;
import pnnh.mctradingpartners.shop.model.ShopOffer;
import pnnh.mctradingpartners.shop.model.StoredStack;
import pnnh.mctradingpartners.shop.model.SupplyMode;
import pnnh.mctradingpartners.shop.model.SystemShop;
import pnnh.mctradingpartners.shop.model.TradeSide;

class SystemShopMigrationTest {
    @Test
    void physicalBecomesStaticWithoutCountingStacks() {
        SystemShop shop = systemWithPhysical(2, 9);
        shop.received().add(new StoredStack("minecraft:apple", 4, "{Damage:1}"));
        assertTrue(SystemShopMigration.needs(shop));
        SystemShopMigration.apply(shop);
        ShopOffer sell = shop.categories().get(0).offers().get(0);
        assertEquals(SupplyMode.STATIC, sell.supply());
        assertEquals(2, sell.stock());
        assertEquals(0, sell.physicalCount());
        assertEquals(0, shop.receivedCount("minecraft:apple"));
        assertFalse(shop.categories().get(0).offers().get(1).autoList());
        assertFalse(SystemShopMigration.needs(shop));
    }

    @Test
    void backupIsWrittenOnce(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("market.tshop");
        Files.writeString(file, "{\"id\":\"market\"}", StandardCharsets.UTF_8);
        SystemShop shop = systemWithPhysical(2, 9);
        assertTrue(SystemShopMigration.backupAndApply(file, shop));
        Path backup = dir.resolve("market.tshop.back");
        assertEquals("{\"id\":\"market\"}", Files.readString(backup));

        Files.writeString(file, "{\"id\":\"changed\"}", StandardCharsets.UTF_8);
        SystemShop again = systemWithPhysical(1, 1);
        assertTrue(SystemShopMigration.backupAndApply(file, again));
        assertEquals("{\"id\":\"market\"}", Files.readString(backup));
    }

    @Test
    void cleanStaticShopIsNotMigrated() {
        SystemShop shop = new SystemShop();
        ShopCategory category = new ShopCategory();
        ShopOffer sell = new ShopOffer();
        sell.setSide(TradeSide.SELL_TO_PLAYER);
        sell.setSupply(SupplyMode.STATIC);
        sell.setStock(3);
        category.offers().add(sell);
        shop.categories().add(category);
        assertFalse(SystemShopMigration.needs(shop));
    }

    private static SystemShop systemWithPhysical(int stock, int stackCount) {
        SystemShop shop = new SystemShop();
        ShopCategory category = new ShopCategory();
        ShopOffer sell = new ShopOffer();
        sell.setSide(TradeSide.SELL_TO_PLAYER);
        sell.setItemId("minecraft:apple");
        sell.setSupply(SupplyMode.PHYSICAL);
        sell.setStock(stock);
        sell.stacks().add(new StoredStack("minecraft:apple", stackCount));
        ShopOffer buyback = new ShopOffer();
        buyback.setSide(TradeSide.BUYBACK);
        buyback.setItemId("minecraft:apple");
        buyback.setAutoList(true);
        category.offers().add(sell);
        category.offers().add(buyback);
        shop.categories().add(category);
        return shop;
    }
}

package pnnh.mctradingpartners.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

import pnnh.mctradingpartners.shop.codec.TshopCodec;
import pnnh.mctradingpartners.shop.model.SupplyMode;
import pnnh.mctradingpartners.shop.model.SystemShop;

/**
 * Legacy physical/stacks/received cleanup is the codec's job: physical wire becomes static,
 * and dropped fields are not written back.
 */
class SystemShopMigrationTest {
    @Test
    void physicalWireBecomesStaticAndDroppedFieldsStayDropped() {
        String legacy = """
                {
                  "id": "market",
                  "received": [{"item": "minecraft:apple", "count": 4}],
                  "categories": [{
                    "name": "goods",
                    "offers": [{
                      "side": "sell",
                      "item": "minecraft:apple",
                      "priceUnits": 1,
                      "stock": 2,
                      "supply": "physical",
                      "stacks": [{"item": "minecraft:apple", "count": 9}],
                      "autoList": true
                    }]
                  }]
                }
                """;
        SystemShop shop = TshopCodec.parse(legacy);
        assertEquals(SupplyMode.STATIC, shop.categories().get(0).offers().get(0).supply());
        assertEquals(2, shop.categories().get(0).offers().get(0).stock());
        String written = TshopCodec.format(shop);
        assertFalse(written.contains("received"));
        assertFalse(written.contains("stacks"));
        assertFalse(written.contains("autoList"));
        assertFalse(written.contains("physical"));
    }
}

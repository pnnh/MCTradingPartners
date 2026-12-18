package pnnh.mctradingpartners.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

import pnnh.mctradingpartners.shop.codec.TshopCodec;
import pnnh.mctradingpartners.shop.model.SystemShop;

/**
 * Legacy physical/stacks/received/stock fields are ignored on read and not written back.
 */
class SystemShopMigrationTest {
    @Test
    void droppedFieldsStayDropped() {
        String legacy = """
                {
                  "id": "market",
                  "received": [{"item": "minecraft:apple", "count": 4}],
                  "restockDay": 3,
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
        assertEquals("minecraft:apple", shop.categories().get(0).offers().get(0).itemId());
        assertEquals(1, shop.categories().get(0).offers().get(0).priceUnits());
        String written = TshopCodec.format(shop);
        assertFalse(written.contains("received"));
        assertFalse(written.contains("stacks"));
        assertFalse(written.contains("autoList"));
        assertFalse(written.contains("physical"));
        assertFalse(written.contains("supply"));
        assertFalse(written.contains("stock"));
        assertFalse(written.contains("restock"));
    }
}

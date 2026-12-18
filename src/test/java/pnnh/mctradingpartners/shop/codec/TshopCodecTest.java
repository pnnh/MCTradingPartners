package pnnh.mctradingpartners.shop.codec;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import pnnh.mctradingpartners.shop.model.PayStack;
import pnnh.mctradingpartners.shop.model.ShopCategory;
import pnnh.mctradingpartners.shop.model.ShopOffer;
import pnnh.mctradingpartners.shop.model.SystemShop;
import pnnh.mctradingpartners.shop.model.TradeSide;

class TshopCodecTest {
    @Test
    void roundTripPreservesOffersWithoutStockFields() {
        SystemShop shop = new SystemShop();
        shop.setId("demo");
        shop.setDisplayName("Demo");
        ShopCategory cat = new ShopCategory();
        cat.setName("杂项");
        cat.setIconItemId("minecraft:chest");
        ShopOffer offer = new ShopOffer();
        offer.setSide(TradeSide.SELL_TO_PLAYER);
        offer.setItemId("minecraft:apple");
        offer.setPriceUnits(10);
        offer.setPay(java.util.List.of(new PayStack("lightmanscurrency:coin_copper", 1)));
        cat.offers().add(offer);
        shop.categories().add(cat);

        String text = TshopCodec.format(shop);
        assertFalse(text.contains("supply"));
        assertFalse(text.contains("stock"));
        assertFalse(text.contains("quota"));
        assertFalse(text.contains("restock"));
        assertFalse(text.contains("received"));
        assertFalse(text.contains("autoList"));
        assertFalse(text.contains("\"stacks\""));
        assertTrue(text.contains("\"cashierCopper\""));
        assertTrue(text.contains("\"cashierCapCopper\""));
        SystemShop parsed = TshopCodec.parse(text);
        assertEquals("demo", parsed.id());
        assertEquals(SystemShop.SCHEMA_VERSION, parsed.schemaVersion());
        assertEquals(1, parsed.categories().size());
        ShopOffer back = parsed.categories().get(0).offers().get(0);
        assertEquals(TradeSide.SELL_TO_PLAYER, back.side());
        assertEquals("minecraft:apple", back.itemId());
        assertEquals(10, back.priceUnits());
        assertEquals(1, back.pay().size());
        assertEquals("lightmanscurrency:coin_copper", back.pay().get(0).itemId());
    }

    @Test
    void legacyStockAndPersonalFieldsAreDroppedOnWrite() {
        String legacy = """
                {
                  "schemaVersion": 2,
                  "id": "demo",
                  "cashierCopper": 15,
                  "restockDay": 4,
                  "received": [{"item": "minecraft:apple", "count": 2, "components": "{Damage:1}"}],
                  "categories": [{
                    "id": "c",
                    "name": "n",
                    "icon": "minecraft:apple",
                    "offers": [
                      {
                        "id": "s",
                        "side": "sell",
                        "item": "minecraft:apple",
                        "priceUnits": 4,
                        "stock": 3,
                        "stockCap": 9,
                        "supply": "physical",
                        "restockPerDay": 1,
                        "autoList": true,
                        "stacks": [{"item": "minecraft:apple", "count": 9}]
                      },
                      {
                        "id": "b",
                        "side": "buyback",
                        "item": "minecraft:apple",
                        "priceUnits": 3,
                        "quota": 9,
                        "quotaMode": "timed",
                        "quotaCap": 9,
                        "autoList": true
                      }
                    ]
                  }]
                }
                """;
        SystemShop parsed = TshopCodec.parse(legacy);
        assertEquals(15L, parsed.cashierCopper());
        ShopOffer sell = parsed.categories().get(0).offers().get(0);
        assertEquals("minecraft:apple", sell.itemId());
        assertEquals(4, sell.priceUnits());
        assertEquals(3, parsed.categories().get(0).offers().get(1).priceUnits());
        String written = TshopCodec.format(parsed);
        assertFalse(written.contains("received"));
        assertFalse(written.contains("autoList"));
        assertFalse(written.contains("physical"));
        assertFalse(written.contains("\"stacks\""));
        assertFalse(written.contains("supply"));
        assertFalse(written.contains("stock"));
        assertFalse(written.contains("quota"));
        assertFalse(written.contains("restock"));
    }

    @Test
    void parseAcceptsJson5Comments() {
        String json5 = """
                // header
                {
                  "schemaVersion": 1,
                  "id": "x",
                  "displayName": "X",
                  "categories": [],
                }
                """;
        SystemShop shop = TshopCodec.parse(json5);
        assertEquals("x", shop.id());
        assertEquals("X", shop.displayName());
        assertFalse(TshopCodec.format(shop).contains("//"));
    }

    @Test
    void buybackWireAlias() {
        String json5 = """
                {
                  "schemaVersion": 1,
                  "id": "y",
                  "categories": [{
                    "id": "c",
                    "name": "n",
                    "icon": "minecraft:stone",
                    "offers": [{
                      "id": "o",
                      "side": "vss_sell",
                      "item": "minecraft:dirt",
                      "count": 1,
                      "priceUnits": 5,
                      "pay": [],
                      "stock": -1
                    }]
                  }]
                }
                """;
        SystemShop shop = TshopCodec.parse(json5);
        assertEquals(TradeSide.BUYBACK, shop.categories().get(0).offers().get(0).side());
        assertFalse(TshopCodec.format(shop).contains("stock"));
    }
}

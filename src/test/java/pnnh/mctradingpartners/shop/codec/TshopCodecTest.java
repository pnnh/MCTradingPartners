package pnnh.mctradingpartners.shop.codec;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import pnnh.mctradingpartners.shop.model.PayStack;
import pnnh.mctradingpartners.shop.model.ShopCategory;
import pnnh.mctradingpartners.shop.model.ShopOffer;
import pnnh.mctradingpartners.shop.model.SupplyMode;
import pnnh.mctradingpartners.shop.model.SystemShop;
import pnnh.mctradingpartners.shop.model.TradeSide;

class TshopCodecTest {
    @Test
    void roundTripPreservesOffers() {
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
        offer.setStock(99);
        offer.setSupply(SupplyMode.STATIC);
        cat.offers().add(offer);
        shop.categories().add(cat);

        String text = TshopCodec.format(shop);
        assertTrue(text.contains("\"supply\": \"static\""));
        assertFalse(text.contains("received"));
        assertFalse(text.contains("autoList"));
        assertFalse(text.contains("\"stacks\""));
        SystemShop parsed = TshopCodec.parse(text);
        assertEquals("demo", parsed.id());
        assertEquals(1, parsed.categories().size());
        ShopOffer back = parsed.categories().get(0).offers().get(0);
        assertEquals(TradeSide.SELL_TO_PLAYER, back.side());
        assertEquals("minecraft:apple", back.itemId());
        assertEquals(10, back.priceUnits());
        assertEquals(1, back.pay().size());
        assertEquals("lightmanscurrency:coin_copper", back.pay().get(0).itemId());
        assertEquals(SupplyMode.STATIC, back.supply());
        assertEquals(99, back.stock());
    }

    @Test
    void legacyPersonalFieldsAreIgnored() {
        String legacy = """
                {
                  "schemaVersion": 2,
                  "id": "demo",
                  "cashierCopper": 15,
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
                        "supply": "physical",
                        "autoList": true,
                        "stacks": [{"item": "minecraft:apple", "count": 9}]
                      },
                      {
                        "id": "b",
                        "side": "buyback",
                        "item": "minecraft:apple",
                        "priceUnits": 3,
                        "quota": 9,
                        "autoList": true
                      }
                    ]
                  }]
                }
                """;
        SystemShop parsed = TshopCodec.parse(legacy);
        assertEquals(15L, parsed.cashierCopper());
        ShopOffer sell = parsed.categories().get(0).offers().get(0);
        assertEquals(SupplyMode.STATIC, sell.supply());
        assertEquals(3, sell.stock());
        assertEquals(9, parsed.categories().get(0).offers().get(1).quota());
        String written = TshopCodec.format(parsed);
        assertFalse(written.contains("received"));
        assertFalse(written.contains("autoList"));
        assertFalse(written.contains("physical"));
        assertFalse(written.contains("\"stacks\""));
        assertTrue(written.contains("\"supply\": \"static\""));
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
    }
}

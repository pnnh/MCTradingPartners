package pnnh.mctradingpartners.shop.codec;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

import pnnh.mctradingpartners.shop.model.PayStack;
import pnnh.mctradingpartners.shop.model.ShopCategory;
import pnnh.mctradingpartners.shop.model.ShopOffer;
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
        cat.offers().add(offer);
        shop.categories().add(cat);

        String text = TshopCodec.format(shop);
        SystemShop parsed = TshopCodec.parse(text);
        assertEquals("demo", parsed.id());
        assertEquals(1, parsed.categories().size());
        ShopOffer back = parsed.categories().get(0).offers().get(0);
        assertEquals(TradeSide.SELL_TO_PLAYER, back.side());
        assertEquals("minecraft:apple", back.itemId());
        assertEquals(10, back.priceUnits());
        assertEquals(1, back.pay().size());
        assertEquals("lightmanscurrency:coin_copper", back.pay().get(0).itemId());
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

package pnnh.mctradingpartners.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import pnnh.mctradingpartners.client.screen.ShopTradeLayout.Kind;
import pnnh.mctradingpartners.client.screen.ShopTradeLayout.Row;
import pnnh.mctradingpartners.shop.model.ShopCategory;
import pnnh.mctradingpartners.shop.model.ShopOffer;
import pnnh.mctradingpartners.shop.model.SystemShop;
import pnnh.mctradingpartners.shop.model.TradeSide;

import org.junit.jupiter.api.Test;

class ShopTradeLayoutTest {
    @Test
    void sectionsKeepSellsThenBuybacksAndHeadersAreNotOffers() {
        ShopOffer sellA = offer("sell-a", TradeSide.SELL_TO_PLAYER);
        ShopOffer back = offer("back", TradeSide.BUYBACK);
        ShopOffer sellB = offer("sell-b", TradeSide.SELL_TO_PLAYER);
        SystemShop shop = shopWith(sellA, back, sellB);

        List<Row> rows = ShopTradeLayout.rows(shop);
        assertEquals(5, rows.size());
        assertEquals(Kind.SELL_HEADER, rows.get(0).kind());
        assertFalse(rows.get(0).selectable());
        assertNull(rows.get(0).offer());
        assertEquals("mctradingpartners.section.sell", rows.get(0).headerLangKey());
        assertEquals(sellA, rows.get(1).offer());
        assertEquals(sellB, rows.get(2).offer());
        assertEquals(Kind.BUYBACK_HEADER, rows.get(3).kind());
        assertEquals("mctradingpartners.section.buyback", rows.get(3).headerLangKey());
        assertFalse(rows.get(3).selectable());
        assertEquals(back, rows.get(4).offer());
    }

    @Test
    void realOfferIndexSkipsHeaders() {
        ShopOffer sell = offer("sell", TradeSide.SELL_TO_PLAYER);
        ShopOffer back = offer("back", TradeSide.BUYBACK);
        List<Row> rows = ShopTradeLayout.rows(shopWith(sell, back));

        assertEquals(-1, ShopTradeLayout.realOfferIndex(rows, 0));
        assertEquals(0, ShopTradeLayout.realOfferIndex(rows, 1));
        assertEquals(-1, ShopTradeLayout.realOfferIndex(rows, 2));
        assertEquals(1, ShopTradeLayout.realOfferIndex(rows, 3));
        assertEquals(-1, ShopTradeLayout.realOfferIndex(rows, 9));
        assertEquals(0, ShopTradeLayout.indexOfOffer(rows, "sell"));
        assertEquals(1, ShopTradeLayout.indexOfOffer(rows, "back"));
        assertEquals(-1, ShopTradeLayout.indexOfOffer(rows, "missing"));
    }

    @Test
    void emptyShopStillShowsBothHeaders() {
        List<Row> rows = ShopTradeLayout.rows(new SystemShop());
        assertEquals(2, rows.size());
        assertEquals(Kind.SELL_HEADER, rows.get(0).kind());
        assertEquals(Kind.BUYBACK_HEADER, rows.get(1).kind());
    }

    @Test
    void actionButtonsFollowSelectedSide() {
        ShopOffer sell = offer("sell", TradeSide.SELL_TO_PLAYER);
        ShopOffer back = offer("back", TradeSide.BUYBACK);
        assertTrue(ShopTradeLayout.buyEnabled(sell));
        assertFalse(ShopTradeLayout.sellToShopEnabled(sell));
        assertFalse(ShopTradeLayout.buyEnabled(back));
        assertTrue(ShopTradeLayout.sellToShopEnabled(back));
        assertFalse(ShopTradeLayout.buyEnabled(null));
        assertFalse(ShopTradeLayout.sellToShopEnabled(null));
    }

    private static SystemShop shopWith(ShopOffer... offers) {
        SystemShop shop = new SystemShop();
        ShopCategory category = new ShopCategory();
        category.setName("goods");
        for (ShopOffer offer : offers) {
            category.offers().add(offer);
        }
        shop.categories().add(category);
        return shop;
    }

    private static ShopOffer offer(String id, TradeSide side) {
        ShopOffer offer = new ShopOffer();
        offer.setId(id);
        offer.setSide(side);
        offer.setItemId("minecraft:stone");
        return offer;
    }
}

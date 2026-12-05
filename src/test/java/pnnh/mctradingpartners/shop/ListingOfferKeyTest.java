package pnnh.mctradingpartners.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class ListingOfferKeyTest {
    @Test
    void buyAndSellSameItemDoNotMatch() {
        assertFalse(ListingOfferKey.matches(
                "minecraft:iron_ingot", ListingOfferKey.TradeSide.BUY,
                "minecraft:iron_ingot", ListingOfferKey.TradeSide.SELL));
        assertTrue(ListingOfferKey.matches(
                "minecraft:iron_ingot", ListingOfferKey.TradeSide.BUY,
                "minecraft:iron_ingot", ListingOfferKey.TradeSide.BUY));
    }

    @Test
    void buyAndSellCanCoexistAndUpdateIndependently() {
        List<ListingOfferKey.Entry> entries = new ArrayList<>();
        int buyId = ListingOfferKey.applyOffer(entries, "minecraft:diamond", ListingOfferKey.TradeSide.BUY, 100);
        int sellId = ListingOfferKey.applyOffer(entries, "minecraft:diamond", ListingOfferKey.TradeSide.SELL, 80);
        assertEquals(2, entries.size());
        assertTrue(buyId != sellId);

        ListingOfferKey.applyOffer(entries, "minecraft:diamond", ListingOfferKey.TradeSide.BUY, 120);
        ListingOfferKey.applyOffer(entries, "minecraft:diamond", ListingOfferKey.TradeSide.SELL, 96);

        assertEquals(2, entries.size());
        ListingOfferKey.Entry buy = entries.stream()
                .filter(e -> e.side() == ListingOfferKey.TradeSide.BUY).findFirst().orElseThrow();
        ListingOfferKey.Entry sell = entries.stream()
                .filter(e -> e.side() == ListingOfferKey.TradeSide.SELL).findFirst().orElseThrow();
        assertEquals(120, buy.priceVss());
        assertEquals(96, sell.priceVss());
        assertEquals(buyId, buy.id());
        assertEquals(sellId, sell.id());
    }
}

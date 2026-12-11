package pnnh.mctradingpartners.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import pnnh.mctradingpartners.client.screen.ShopOfferFieldPlan.ApplyResult;
import pnnh.mctradingpartners.client.screen.ShopOfferFieldPlan.Field;
import pnnh.mctradingpartners.shop.model.QuotaMode;
import pnnh.mctradingpartners.shop.model.ShopOffer;
import pnnh.mctradingpartners.shop.model.SupplyMode;
import pnnh.mctradingpartners.shop.model.TradeSide;

import org.junit.jupiter.api.Test;

class ShopOfferFieldPlanTest {
    @Test
    void sellFieldsFollowSupplyMode() {
        ShopOffer offer = sell();
        offer.setSupply(SupplyMode.STATIC);
        assertEquals(List.of(Field.STOCK), ShopOfferFieldPlan.fieldsFor(offer));

        offer.setSupply(SupplyMode.TIMED);
        assertEquals(List.of(Field.STOCK, Field.STOCK_CAP, Field.RESTOCK), ShopOfferFieldPlan.fieldsFor(offer));

        offer.setSupply(SupplyMode.UNLIMITED);
        assertTrue(ShopOfferFieldPlan.fieldsFor(offer).isEmpty());
        assertFalse(ShopOfferFieldPlan.showsNumbers(offer));
    }

    @Test
    void buybackFieldsFollowQuotaMode() {
        ShopOffer offer = buyback();
        offer.setQuotaMode(QuotaMode.STATIC);
        assertEquals(List.of(Field.QUOTA), ShopOfferFieldPlan.fieldsFor(offer));

        offer.setQuotaMode(QuotaMode.TIMED);
        assertEquals(List.of(Field.QUOTA, Field.QUOTA_CAP, Field.RESTOCK), ShopOfferFieldPlan.fieldsFor(offer));

        offer.setQuotaMode(QuotaMode.UNLIMITED);
        assertTrue(ShopOfferFieldPlan.fieldsFor(offer).isEmpty());
    }

    @Test
    void modeLabelsAreLangKeysNotWire() {
        ShopOffer offer = sell();
        offer.setSupply(SupplyMode.UNLIMITED);
        assertEquals("mctradingpartners.mode.unlimited", ShopOfferFieldPlan.modeLangKey(offer));
        offer.setSupply(SupplyMode.STATIC);
        assertEquals("mctradingpartners.mode.static", ShopOfferFieldPlan.modeLangKey(offer));
        offer.setSupply(SupplyMode.TIMED);
        assertEquals("mctradingpartners.mode.timed", ShopOfferFieldPlan.modeLangKey(offer));

        ShopOffer back = buyback();
        back.setQuotaMode(QuotaMode.TIMED);
        assertEquals("mctradingpartners.mode.timed", ShopOfferFieldPlan.modeLangKey(back));
    }

    @Test
    void applyWritesLegalNumbersAndRejectsBlankOrZeroCap() {
        ShopOffer offer = sell();
        offer.setSupply(SupplyMode.TIMED);
        offer.setStock(4);
        offer.setStockCap(8);
        offer.setRestockPerDay(2);

        assertEquals(ApplyResult.APPLIED, ShopOfferFieldPlan.apply(offer, Field.STOCK, "12"));
        assertEquals(12, offer.stock());
        assertEquals(ApplyResult.UNCHANGED, ShopOfferFieldPlan.apply(offer, Field.STOCK, "12"));
        assertEquals(ApplyResult.REJECTED, ShopOfferFieldPlan.apply(offer, Field.STOCK, ""));
        assertEquals(12, offer.stock());
        assertEquals(ApplyResult.REJECTED, ShopOfferFieldPlan.apply(offer, Field.STOCK_CAP, "0"));
        assertEquals(8, offer.stockCap());
        assertEquals(ApplyResult.APPLIED, ShopOfferFieldPlan.apply(offer, Field.STOCK_CAP, "16"));
        assertEquals(16, offer.stockCap());
        assertEquals(ApplyResult.APPLIED, ShopOfferFieldPlan.apply(offer, Field.RESTOCK, "3"));
        assertEquals(3, offer.restockPerDay());
    }

    @Test
    void quotaApplyDoesNotTouchStock() {
        ShopOffer offer = buyback();
        offer.setQuotaMode(QuotaMode.STATIC);
        offer.setQuota(5);
        offer.setStock(9);
        assertEquals(ApplyResult.APPLIED, ShopOfferFieldPlan.apply(offer, Field.QUOTA, "1"));
        assertEquals(1, offer.quota());
        assertEquals(9, offer.stock());
        assertEquals(ApplyResult.REJECTED, ShopOfferFieldPlan.apply(offer, Field.QUOTA_CAP, "0"));
    }

    private static ShopOffer sell() {
        ShopOffer offer = new ShopOffer();
        offer.setSide(TradeSide.SELL_TO_PLAYER);
        offer.setItemId("minecraft:stone");
        return offer;
    }

    private static ShopOffer buyback() {
        ShopOffer offer = new ShopOffer();
        offer.setSide(TradeSide.BUYBACK);
        offer.setItemId("minecraft:stone");
        return offer;
    }
}

package pnnh.mctradingpartners.pricing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PricingServiceTest {
    @Test
    void scoreToVssMatchesMcShopEditor() {
        assertEquals(3, PricingService.scoreToVss(3.9, 1.0, 1.0));
        assertEquals(1, PricingService.scoreToVss(0.1, 1.0, 1.0));
        assertEquals(53, PricingService.scoreToVss(5.3, 10.0, 1.0));
        assertEquals(5, PricingService.scoreToVss(5.0, 0.5, 1.0)); // scale clamped to 1
        assertEquals(0, PricingService.scoreToVss(0.0, 10.0, 1.0));
        assertEquals(0, PricingService.scoreToVss(Double.NaN, 10.0, 1.0));
        assertEquals(0, PricingService.scoreToVss(Double.POSITIVE_INFINITY, 10.0, 1.0));
    }

    @Test
    void buyToSellVssAppliesFee() {
        assertEquals(80, PricingService.buyToSellVss(100, 0.20));
        assertEquals(364, PricingService.buyToSellVss(455, 0.20));
        assertEquals(100, PricingService.buyToSellVss(100, 0.0));
        assertEquals(0, PricingService.buyToSellVss(100, 1.0));
        assertEquals(0, PricingService.buyToSellVss(0, 0.20));
        assertEquals(100, PricingService.buyToSellVss(100, -1.0)); // fee clamped to 0
    }
}

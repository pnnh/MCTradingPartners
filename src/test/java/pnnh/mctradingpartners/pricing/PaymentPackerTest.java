package pnnh.mctradingpartners.pricing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PaymentPackerTest {
    @Test
    void belowCopperBumpsToOneCopper() {
        PaymentPacker.PackedPayment packed = PaymentPacker.packBarter(5);
        assertTrue(packed.bumpedToMinCopper());
        assertEquals(1, packed.tiers().size());
        assertEquals(DenominationLadder.COPPER, packed.tiers().get(0).itemId());
        assertEquals(1, packed.tiers().get(0).count());
        assertEquals(10, packed.paidVss());
    }

    @Test
    void highFirstTwoTiersTruncateRemainder() {
        // 152 → iron(100)×1 + copper(10)×5 = 150, truncate 2
        PaymentPacker.PackedPayment packed = PaymentPacker.packBarter(152);
        assertFalse(packed.bumpedToMinCopper());
        assertEquals(2, packed.tiers().size());
        assertEquals(DenominationLadder.IRON, packed.tiers().get(0).itemId());
        assertEquals(1, packed.tiers().get(0).count());
        assertEquals(DenominationLadder.COPPER, packed.tiers().get(1).itemId());
        assertEquals(5, packed.tiers().get(1).count());
        assertEquals(2, packed.truncatedVss());
    }

    @Test
    void exactEmeraldUsesSingleTier() {
        PaymentPacker.PackedPayment packed = PaymentPacker.packBarter(10_000);
        assertEquals(1, packed.tiers().size());
        assertEquals(DenominationLadder.EMERALD, packed.tiers().get(0).itemId());
        assertEquals(0, packed.truncatedVss());
    }

    @Test
    void zeroYieldsEmpty() {
        PaymentPacker.PackedPayment packed = PaymentPacker.packBarter(0);
        assertTrue(packed.tiers().isEmpty());
        assertFalse(packed.bumpedToMinCopper());
    }

    @Test
    void packSellMatchesHighFirstBuyback() {
        PaymentPacker.PackedPayment sell = PaymentPacker.packSell(80);
        PaymentPacker.PackedPayment viaAlias = PaymentPacker.packVss(80);
        assertEquals(sell.tiers(), viaAlias.tiers());
        assertEquals(sell.paidVss(), viaAlias.paidVss());
    }
}

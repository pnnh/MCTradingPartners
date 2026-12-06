package pnnh.mctradingpartners.pricing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class PaymentPackerTest {
    @Test
    void fiveCopperStayFive() {
        PaymentPacker.PackedPayment packed = PaymentPacker.packBarter(5);
        assertFalse(packed.bumpedToMinCopper());
        assertEquals(1, packed.tiers().size());
        assertEquals(DenominationLadder.COPPER, packed.tiers().get(0).itemId());
        assertEquals(5, packed.tiers().get(0).count());
        assertEquals(5, packed.paidVss());
    }

    @Test
    void highFirstTwoTiersTruncateRemainder() {
        // 152 → gold(100)×1 + iron(10)×5 = 150, truncate 2
        PaymentPacker.PackedPayment packed = PaymentPacker.packBarter(152);
        assertFalse(packed.bumpedToMinCopper());
        assertEquals(2, packed.tiers().size());
        assertEquals(DenominationLadder.GOLD, packed.tiers().get(0).itemId());
        assertEquals(1, packed.tiers().get(0).count());
        assertEquals(DenominationLadder.IRON, packed.tiers().get(1).itemId());
        assertEquals(5, packed.tiers().get(1).count());
        assertEquals(2, packed.truncatedVss());
    }

    @Test
    void exactEmeraldUsesSingleTier() {
        PaymentPacker.PackedPayment packed = PaymentPacker.packBarter(1_000);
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
    void exactPackKeepsRemainderInSmallerCoins() {
        List<PaymentPacker.CoinCount> coins = PaymentPacker.packExact(152);
        assertEquals(3, coins.size());
        assertEquals(DenominationLadder.GOLD, coins.get(0).itemId());
        assertEquals(1, coins.get(0).count());
        assertEquals(DenominationLadder.IRON, coins.get(1).itemId());
        assertEquals(5, coins.get(1).count());
        assertEquals(DenominationLadder.COPPER, coins.get(2).itemId());
        assertEquals(2, coins.get(2).count());
    }

    @Test
    void exactPackZeroIsCopperCountZero() {
        List<PaymentPacker.CoinCount> coins = PaymentPacker.packExact(0);
        assertEquals(1, coins.size());
        assertEquals(DenominationLadder.COPPER, coins.get(0).itemId());
        assertEquals(0, coins.get(0).count());
    }

    @Test
    void packSellMatchesHighFirstBuyback() {
        PaymentPacker.PackedPayment sell = PaymentPacker.packSell(80);
        PaymentPacker.PackedPayment viaAlias = PaymentPacker.packVss(80);
        assertEquals(sell.tiers(), viaAlias.tiers());
        assertEquals(sell.paidVss(), viaAlias.paidVss());
    }

    @Test
    void exactPackPreservesFullCopperValue() {
        for (long copper : new long[] {1, 9, 152, 999, 100_000, 512_000_000L}) {
            long sum = 0L;
            for (PaymentPacker.CoinCount coin : PaymentPacker.packExact(copper)) {
                int value = DenominationLadder.LC_ITEMS.stream()
                        .filter(d -> d.id().equals(coin.itemId()))
                        .mapToInt(pnnh.mctradingpartners.pricing.Denomination::valueVss)
                        .findFirst()
                        .orElse(0);
                sum += coin.count() * (long) value;
            }
            assertEquals(copper, sum);
        }
    }
}

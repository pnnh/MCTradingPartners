package pnnh.mctradingpartners.pricing;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Pack {@code buy_vss} into at most two highest LC denominations; remainder is truncated.
 */
public final class PaymentPacker {
    public record Tier(String itemId, int count, int valueVss) {
        public int totalVss() {
            return count * valueVss;
        }
    }

    /** One coin type and how many of them equal part of a copper total. Display only. */
    public record CoinCount(String itemId, long count) {
    }

    public record PackedPayment(int buyVss, List<Tier> tiers, int truncatedVss, boolean bumpedToMinCopper) {
        public int paidVss() {
            int sum = 0;
            for (Tier tier : tiers) {
                sum += tier.totalVss();
            }
            return sum;
        }
    }

    private PaymentPacker() {
    }

    /**
     * Pack for item-for-item categories (sell or buyback). High-first ≤2 tiers;
     * amounts below one copper are raised to 1×copper.
     */
    public static PackedPayment packBarter(int buyVss) {
        return packVss(buyVss);
    }

    /** Alias for buyback / any independent VSS amount using the same high-first rules. */
    public static PackedPayment packSell(int sellVss) {
        return packVss(sellVss);
    }

    public static PackedPayment packVss(int vss) {
        boolean bumped = false;
        int amount = Math.max(0, vss);
        if (amount > 0 && amount < DenominationLadder.LC_ITEMS.getFirst().valueVss()) {
            amount = DenominationLadder.LC_ITEMS.getFirst().valueVss();
            bumped = true;
        }
        if (amount <= 0) {
            return new PackedPayment(0, List.of(), 0, false);
        }
        List<Tier> tiers = packHighFirst(amount, DenominationLadder.LC_ITEMS, 2);
        int paid = tiers.stream().mapToInt(Tier::totalVss).sum();
        return new PackedPayment(vss, List.copyOf(tiers), Math.max(0, amount - paid), bumped);
    }

    static List<Tier> packHighFirst(int amount, List<Denomination> denoms, int maxTiers) {
        int remaining = amount;
        List<Tier> tiers = new ArrayList<>(maxTiers);
        List<Denomination> ordered = denoms.stream()
                .sorted(Comparator.comparingInt(Denomination::valueVss).reversed())
                .toList();
        for (Denomination denom : ordered) {
            if (tiers.size() >= maxTiers) {
                break;
            }
            if (remaining < denom.valueVss()) {
                continue;
            }
            int count = remaining / denom.valueVss();
            if (count <= 0) {
                continue;
            }
            tiers.add(new Tier(denom.id(), count, denom.valueVss()));
            remaining -= count * denom.valueVss();
        }
        return tiers;
    }

    /**
     * Every coin needed to equal {@code copper}, largest denomination first.
     * Nothing is dropped. Zero is one copper coin with count 0.
     */
    public static List<CoinCount> packExact(long copper) {
        if (copper <= 0) {
            return List.of(new CoinCount(DenominationLadder.COPPER, 0));
        }
        long remaining = copper;
        List<CoinCount> coins = new ArrayList<>();
        List<Denomination> ordered = DenominationLadder.LC_ITEMS.stream()
                .sorted(Comparator.comparingInt(Denomination::valueVss).reversed())
                .toList();
        for (Denomination denom : ordered) {
            long value = denom.valueVss();
            if (value <= 0 || remaining < value) {
                continue;
            }
            long count = remaining / value;
            coins.add(new CoinCount(denom.id(), count));
            remaining -= count * value;
        }
        return List.copyOf(coins);
    }
}

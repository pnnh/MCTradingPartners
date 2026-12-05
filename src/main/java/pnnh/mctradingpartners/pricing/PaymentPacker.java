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
     * Pack for item-for-item categories. Amounts below one copper are raised to 1×copper.
     */
    public static PackedPayment packBarter(int buyVss) {
        boolean bumped = false;
        int amount = Math.max(0, buyVss);
        if (amount > 0 && amount < DenominationLadder.LC_ITEMS.getFirst().valueVss()) {
            amount = DenominationLadder.LC_ITEMS.getFirst().valueVss();
            bumped = true;
        }
        if (amount <= 0) {
            return new PackedPayment(0, List.of(), 0, false);
        }
        List<Tier> tiers = packHighFirst(amount, DenominationLadder.LC_ITEMS, 2);
        int paid = tiers.stream().mapToInt(Tier::totalVss).sum();
        return new PackedPayment(buyVss, List.copyOf(tiers), Math.max(0, amount - paid), bumped);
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
}

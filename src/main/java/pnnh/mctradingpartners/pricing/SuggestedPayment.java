package pnnh.mctradingpartners.pricing;

/**
 * Result of Suggest: sell (to player) units plus buyback units for LC settlement.
 */
public record SuggestedPayment(
        int sellUnits,
        int buybackUnits,
        double caScore,
        PaymentPacker.PackedPayment sellPacked,
        PaymentPacker.PackedPayment buybackPacked,
        String summaryKey,
        Object[] summaryArgs
) {
    /** @deprecated use {@link #sellUnits()} */
    @Deprecated
    public int buyVss() {
        return sellUnits;
    }

    /** @deprecated use {@link #buybackUnits()} */
    @Deprecated
    public int sellVss() {
        return buybackUnits;
    }

    public static SuggestedPayment lc(
            int sellUnits,
            int buybackUnits,
            double caScore,
            PaymentPacker.PackedPayment sellPacked,
            PaymentPacker.PackedPayment buybackPacked
    ) {
        return new SuggestedPayment(
                sellUnits,
                buybackUnits,
                caScore,
                sellPacked,
                buybackPacked,
                "mctradingpartners.status.suggest_dual_lc",
                new Object[]{
                        String.format("%.2f", caScore),
                        Integer.toString(sellUnits),
                        Integer.toString(buybackUnits)
                });
    }
}

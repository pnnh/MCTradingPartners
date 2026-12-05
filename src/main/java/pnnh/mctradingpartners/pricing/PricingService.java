package pnnh.mctradingpartners.pricing;

/**
 * Port of MCShopEditor pricing: score→buy_vss and buy→sell (buyback) VSS.
 */
public final class PricingService {
    private PricingService() {
    }

    public static int scoreToVss(double score, double scale, double minVss) {
        if (Double.isNaN(score) || score <= 0.0 || Double.isInfinite(score)) {
            return 0;
        }
        double effectiveScale = scale < 1.0 ? 1.0 : scale;
        return Math.max((int) Math.floor(minVss), (int) Math.floor(score * effectiveScale));
    }

    /**
     * Buyback price: {@code floor(buy_vss * (1 - fee))}. Fee is clamped to {@code [0, 1]}.
     */
    public static int buyToSellVss(int buyVss, double fee) {
        if (buyVss <= 0) {
            return 0;
        }
        double f = Double.isNaN(fee) || Double.isInfinite(fee) ? 0.0 : Math.min(1.0, Math.max(0.0, fee));
        return (int) Math.floor(buyVss * (1.0 - f));
    }
}

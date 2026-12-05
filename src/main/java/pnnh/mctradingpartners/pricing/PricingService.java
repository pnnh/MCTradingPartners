package pnnh.mctradingpartners.pricing;

/**
 * Port of MCShopEditor {@code score_to_vss}: {@code buy_vss = max(min, floor(score * scale))}.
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
}

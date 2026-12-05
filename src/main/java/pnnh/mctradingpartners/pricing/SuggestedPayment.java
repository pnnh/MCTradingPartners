package pnnh.mctradingpartners.pricing;

import com.viscriptshop.gui.data.CategoryInfo;

/**
 * Result of Suggest: sell (BUY) VSS plus buyback (SELL) VSS for the target settlement type.
 */
public record SuggestedPayment(
        CategoryInfo.ShopType shopType,
        int buyVss,
        int sellVss,
        double caScore,
        PaymentPacker.PackedPayment sellBarter,
        PaymentPacker.PackedPayment buybackBarter,
        String summaryKey,
        Object[] summaryArgs
) {
    public static SuggestedPayment currency(int buyVss, int sellVss, double caScore) {
        return new SuggestedPayment(
                CategoryInfo.ShopType.CURRENCY,
                buyVss,
                sellVss,
                caScore,
                null,
                null,
                "mctradingpartners.status.suggest_dual_currency",
                new Object[]{
                        String.format("%.2f", caScore),
                        Integer.toString(buyVss),
                        Integer.toString(sellVss)
                });
    }

    public static SuggestedPayment barter(
            int buyVss,
            int sellVss,
            double caScore,
            PaymentPacker.PackedPayment sellPacked,
            PaymentPacker.PackedPayment buybackPacked
    ) {
        return new SuggestedPayment(
                CategoryInfo.ShopType.ITEM_FOR_ITEM,
                buyVss,
                sellVss,
                caScore,
                sellPacked,
                buybackPacked,
                // Keep status short; LC tier icons are shown in the form preview / status icons.
                "mctradingpartners.status.suggest_dual_barter",
                new Object[]{
                        String.format("%.2f", caScore),
                        Integer.toString(buyVss),
                        Integer.toString(sellVss)
                });
    }
}

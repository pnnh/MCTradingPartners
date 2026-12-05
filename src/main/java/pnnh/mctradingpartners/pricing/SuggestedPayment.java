package pnnh.mctradingpartners.pricing;

import com.viscriptshop.gui.data.CategoryInfo;

/**
 * Result of Suggest for the target category settlement type.
 */
public record SuggestedPayment(
        CategoryInfo.ShopType shopType,
        int buyVss,
        double caScore,
        PaymentPacker.PackedPayment barter,
        String summaryKey,
        Object[] summaryArgs
) {
    public static SuggestedPayment currency(int buyVss, double caScore) {
        return new SuggestedPayment(
                CategoryInfo.ShopType.CURRENCY,
                buyVss,
                caScore,
                null,
                "mctradingpartners.status.suggest_currency",
                new Object[]{String.format("%.2f", caScore), Integer.toString(buyVss)});
    }

    public static SuggestedPayment barter(int buyVss, double caScore, PaymentPacker.PackedPayment packed) {
        return new SuggestedPayment(
                CategoryInfo.ShopType.ITEM_FOR_ITEM,
                buyVss,
                caScore,
                packed,
                "mctradingpartners.status.suggest_barter",
                new Object[]{
                        String.format("%.2f", caScore),
                        Integer.toString(buyVss),
                        PaymentTexts.shortPackedSummary(packed),
                        Integer.toString(packed.truncatedVss())
                });
    }
}

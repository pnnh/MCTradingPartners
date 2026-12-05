package pnnh.mctradingpartners.pricing;

/**
 * Short payment labels without Minecraft client/GUI types.
 */
public final class PaymentTexts {
    private PaymentTexts() {
    }

    public static String shortId(String itemId) {
        if (itemId == null || itemId.isBlank()) {
            return "?";
        }
        int colon = itemId.indexOf(':');
        return colon >= 0 ? itemId.substring(colon + 1) : itemId;
    }

    public static String shortPackedSummary(PaymentPacker.PackedPayment packed) {
        if (packed == null || packed.tiers().isEmpty()) {
            return "-";
        }
        StringBuilder sb = new StringBuilder();
        for (PaymentPacker.Tier tier : packed.tiers()) {
            if (!sb.isEmpty()) {
                sb.append(" + ");
            }
            sb.append(shortId(tier.itemId())).append('×').append(tier.count());
        }
        return sb.toString();
    }
}

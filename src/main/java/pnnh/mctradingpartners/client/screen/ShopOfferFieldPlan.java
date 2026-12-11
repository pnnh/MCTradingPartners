package pnnh.mctradingpartners.client.screen;

import java.util.List;

import pnnh.mctradingpartners.shop.model.QuotaMode;
import pnnh.mctradingpartners.shop.model.ShopOffer;
import pnnh.mctradingpartners.shop.model.SupplyMode;
import pnnh.mctradingpartners.shop.model.TradeSide;

/**
 * Which numeric fields an editor row may change, and how a typed value is written back.
 * Unlimited offers expose no numbers. Timed caps must stay at least 1.
 */
public final class ShopOfferFieldPlan {
    public enum Field {
        STOCK("mctradingpartners.field.stock", "mctradingpartners.field.stock_hint"),
        STOCK_CAP("mctradingpartners.field.stock_cap", "mctradingpartners.field.stock_cap_hint"),
        RESTOCK("mctradingpartners.field.restock", "mctradingpartners.field.restock_hint"),
        QUOTA("mctradingpartners.field.quota", "mctradingpartners.field.quota_hint"),
        QUOTA_CAP("mctradingpartners.field.quota_cap", "mctradingpartners.field.quota_cap_hint");

        private final String langKey;
        private final String hintKey;

        Field(String langKey, String hintKey) {
            this.langKey = langKey;
            this.hintKey = hintKey;
        }

        public String langKey() {
            return langKey;
        }

        public String hintKey() {
            return hintKey;
        }
    }

    public enum ApplyResult {
        APPLIED,
        UNCHANGED,
        REJECTED
    }

    private ShopOfferFieldPlan() {
    }

    public static List<Field> fieldsFor(ShopOffer offer) {
        if (offer == null) {
            return List.of();
        }
        if (offer.side() == TradeSide.BUYBACK) {
            return switch (offer.quotaMode()) {
                case STATIC -> List.of(Field.QUOTA);
                case TIMED -> List.of(Field.QUOTA, Field.QUOTA_CAP, Field.RESTOCK);
                case UNLIMITED -> List.of();
            };
        }
        return switch (offer.supply()) {
            case STATIC -> List.of(Field.STOCK);
            case TIMED -> List.of(Field.STOCK, Field.STOCK_CAP, Field.RESTOCK);
            case UNLIMITED -> List.of();
        };
    }

    public static String modeLangKey(ShopOffer offer) {
        String wire = offer.side() == TradeSide.BUYBACK ? offer.quotaMode().wire() : offer.supply().wire();
        return switch (wire) {
            case "unlimited" -> "mctradingpartners.mode.unlimited";
            case "timed" -> "mctradingpartners.mode.timed";
            default -> "mctradingpartners.mode.static";
        };
    }

    public static int read(ShopOffer offer, Field field) {
        return switch (field) {
            case STOCK -> offer.stock();
            case STOCK_CAP -> offer.stockCap();
            case RESTOCK -> offer.restockPerDay();
            case QUOTA -> offer.quota();
            case QUOTA_CAP -> offer.quotaCap();
        };
    }

    /** Digits only, so the box can be cleared while typing. */
    public static boolean isEditableText(String text) {
        if (text == null || text.isEmpty()) {
            return true;
        }
        for (int i = 0; i < text.length(); i++) {
            if (!Character.isDigit(text.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    /**
     * Writes a non-negative integer. Stock/quota caps below 1 are rejected so timed mode
     * is not silently stored in an invalid state. Blank text is rejected.
     */
    public static ApplyResult apply(ShopOffer offer, Field field, String text) {
        if (offer == null || text == null || text.isBlank()) {
            return ApplyResult.REJECTED;
        }
        int value;
        try {
            value = Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return ApplyResult.REJECTED;
        }
        if (value < 0) {
            return ApplyResult.REJECTED;
        }
        if ((field == Field.STOCK_CAP || field == Field.QUOTA_CAP) && value < 1) {
            return ApplyResult.REJECTED;
        }
        int current = read(offer, field);
        if (current == value) {
            return ApplyResult.UNCHANGED;
        }
        switch (field) {
            case STOCK -> offer.setStock(value);
            case STOCK_CAP -> offer.setStockCap(value);
            case RESTOCK -> offer.setRestockPerDay(value);
            case QUOTA -> offer.setQuota(value);
            case QUOTA_CAP -> offer.setQuotaCap(value);
        }
        return ApplyResult.APPLIED;
    }

    /** Shown in the box. Negative legacy stock displays as 0. */
    public static String displayText(ShopOffer offer, Field field) {
        return Integer.toString(Math.max(0, read(offer, field)));
    }

    public static boolean showsNumbers(ShopOffer offer) {
        if (offer == null) {
            return false;
        }
        if (offer.side() == TradeSide.BUYBACK) {
            return offer.quotaMode() != QuotaMode.UNLIMITED;
        }
        return offer.supply() != SupplyMode.UNLIMITED;
    }
}

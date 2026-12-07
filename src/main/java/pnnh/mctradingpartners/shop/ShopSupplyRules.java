package pnnh.mctradingpartners.shop;

import pnnh.mctradingpartners.shop.model.QuotaMode;
import pnnh.mctradingpartners.shop.model.ShopOffer;
import pnnh.mctradingpartners.shop.model.SupplyMode;
import pnnh.mctradingpartners.shop.model.TradeSide;

/**
 * System-shop supply and quota-mode guards.
 */
public final class ShopSupplyRules {
    private ShopSupplyRules() {
    }

    public static String sellViolation(ShopOffer offer) {
        if (offer.side() != TradeSide.SELL_TO_PLAYER) {
            return "";
        }
        SupplyMode supply = offer.supply();
        if (supply == SupplyMode.PHYSICAL) {
            return "mctradingpartners.status.system_physical_denied";
        }
        if (!offer.stacks().isEmpty()) {
            return "mctradingpartners.status.physical_stock_must_clear";
        }
        if (supply == SupplyMode.TIMED && offer.stockCap() < 1) {
            return "mctradingpartners.status.stock_cap_invalid";
        }
        if (supply == SupplyMode.STATIC && offer.stock() < 0) {
            return "mctradingpartners.status.stock_cap_invalid";
        }
        return "";
    }

    public static String buybackViolation(ShopOffer offer) {
        if (offer.side() != TradeSide.BUYBACK) {
            return "";
        }
        if (offer.quota() < 0) {
            return "mctradingpartners.status.quota_out_of_range";
        }
        if (offer.quotaMode() == QuotaMode.TIMED && offer.quotaCap() < 1) {
            return "mctradingpartners.status.quota_cap_invalid";
        }
        return "";
    }

    public static boolean canAutoList(ShopOffer sell) {
        return sell != null && sell.side() == TradeSide.SELL_TO_PLAYER
                && sell.supply() == SupplyMode.PHYSICAL;
    }
}

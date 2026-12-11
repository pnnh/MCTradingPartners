package pnnh.mctradingpartners.shop;

import pnnh.mctradingpartners.shop.model.ShopCategory;
import pnnh.mctradingpartners.shop.model.ShopOffer;
import pnnh.mctradingpartners.shop.model.SystemShop;
import pnnh.mctradingpartners.shop.model.TradeSide;

/**
 * Price, quota, and cashier-cap limits for system shops.
 */
public final class ShopPriceRules {
    public static final int MIN_PRICE = 1;
    public static final int MAX_PRICE = 999_999_999;
    public static final long SYSTEM_CASHIER_HARD_CAP = SystemShop.SYSTEM_CASHIER_HARD_CAP;

    private ShopPriceRules() {
    }

    public static boolean validPrice(int price) {
        return price >= MIN_PRICE && price <= MAX_PRICE;
    }

    public static boolean validSystemCashierCap(long cap) {
        return cap >= 1L && cap <= SYSTEM_CASHIER_HARD_CAP;
    }

    /**
     * @return translation key when the document is illegal, otherwise empty
     */
    public static String violation(SystemShop shop) {
        if (!validSystemCashierCap(shop.cashierCapCopper())) {
            return "mctradingpartners.status.cashier_cap_invalid";
        }
        for (ShopCategory category : shop.categories()) {
            for (ShopOffer offer : category.offers()) {
                if (!offer.itemId().isBlank() && !validPrice(offer.priceUnits())) {
                    return "mctradingpartners.status.price_out_of_range";
                }
                if (offer.side() == TradeSide.SELL_TO_PLAYER) {
                    String supplyError = ShopSupplyRules.sellViolation(offer);
                    if (!supplyError.isEmpty()) {
                        return supplyError;
                    }
                }
                if (offer.side() == TradeSide.BUYBACK) {
                    String quotaError = ShopSupplyRules.buybackViolation(offer);
                    if (!quotaError.isEmpty()) {
                        return quotaError;
                    }
                }
            }
        }
        for (ShopCategory category : shop.categories()) {
            for (ShopOffer buyback : category.offers()) {
                if (buyback.side() != TradeSide.BUYBACK || buyback.priceUnits() <= 0) {
                    continue;
                }
                ShopOffer sell = findSell(shop, buyback.itemId());
                if (sell != null && sell.priceUnits() > 0 && buyback.priceUnits() > sell.priceUnits()) {
                    return "mctradingpartners.status.buyback_above_sell";
                }
            }
        }
        return "";
    }

    public static ShopOffer findSell(SystemShop shop, String itemId) {
        for (ShopCategory category : shop.categories()) {
            for (ShopOffer offer : category.offers()) {
                if (offer.side() == TradeSide.SELL_TO_PLAYER && itemId.equals(offer.itemId())) {
                    return offer;
                }
            }
        }
        return null;
    }

    public static ShopOffer findBuyback(SystemShop shop, String itemId) {
        for (ShopCategory category : shop.categories()) {
            for (ShopOffer offer : category.offers()) {
                if (offer.side() == TradeSide.BUYBACK && itemId.equals(offer.itemId())) {
                    return offer;
                }
            }
        }
        return null;
    }

    public static ShopOffer findById(SystemShop shop, String offerId) {
        for (ShopCategory category : shop.categories()) {
            for (ShopOffer offer : category.offers()) {
                if (offer.id().equals(offerId)) {
                    return offer;
                }
            }
        }
        return null;
    }
}

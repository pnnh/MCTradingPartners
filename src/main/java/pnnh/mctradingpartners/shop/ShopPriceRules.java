package pnnh.mctradingpartners.shop;

import pnnh.mctradingpartners.shop.model.ShopCategory;
import pnnh.mctradingpartners.shop.model.ShopOffer;
import pnnh.mctradingpartners.shop.model.SystemShop;
import pnnh.mctradingpartners.shop.model.TradeSide;

/**
 * Price and quota limits for personal shops.
 */
public final class ShopPriceRules {
    public static final int MIN_PRICE = 1;
    public static final int MAX_PRICE = 999_999_999;
    public static final int PERSONAL_CAP = 640;

    private ShopPriceRules() {
    }

    public static boolean validPrice(int price) {
        return price >= MIN_PRICE && price <= MAX_PRICE;
    }

    public static boolean validQuota(int quota) {
        return quota >= 0 && quota <= PERSONAL_CAP;
    }

    /**
     * @return translation key when the document is illegal, otherwise empty
     */
    public static String violation(SystemShop shop) {
        for (ShopCategory category : shop.categories()) {
            for (ShopOffer offer : category.offers()) {
                if (!offer.itemId().isBlank() && !validPrice(offer.priceUnits())) {
                    return "mctradingpartners.status.price_out_of_range";
                }
                if (offer.side() == TradeSide.BUYBACK && !validQuota(offer.quota())) {
                    return "mctradingpartners.status.quota_out_of_range";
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

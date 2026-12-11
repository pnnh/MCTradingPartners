package pnnh.mctradingpartners.client.screen;

import java.util.ArrayList;
import java.util.List;

import pnnh.mctradingpartners.shop.model.ShopCategory;
import pnnh.mctradingpartners.shop.model.ShopOffer;
import pnnh.mctradingpartners.shop.model.SystemShop;
import pnnh.mctradingpartners.shop.model.TradeSide;

/**
 * Trade list order: a sell header, every sell offer, a buyback header, every buyback offer.
 * Headers are not selectable. Selection indexes count real offers only.
 */
public final class ShopTradeLayout {
    public enum Kind {
        SELL_HEADER,
        BUYBACK_HEADER,
        OFFER
    }

    public record Row(Kind kind, ShopOffer offer) {
        public boolean selectable() {
            return kind == Kind.OFFER && offer != null;
        }

        public String headerLangKey() {
            return kind == Kind.BUYBACK_HEADER
                    ? "mctradingpartners.section.buyback"
                    : "mctradingpartners.section.sell";
        }
    }

    private ShopTradeLayout() {
    }

    public static List<Row> rows(SystemShop shop) {
        List<ShopOffer> sells = new ArrayList<>();
        List<ShopOffer> buybacks = new ArrayList<>();
        if (shop != null) {
            for (ShopCategory category : shop.categories()) {
                for (ShopOffer offer : category.offers()) {
                    if (offer.side() == TradeSide.BUYBACK) {
                        buybacks.add(offer);
                    } else {
                        sells.add(offer);
                    }
                }
            }
        }
        List<Row> rows = new ArrayList<>(sells.size() + buybacks.size() + 2);
        rows.add(new Row(Kind.SELL_HEADER, null));
        for (ShopOffer offer : sells) {
            rows.add(new Row(Kind.OFFER, offer));
        }
        rows.add(new Row(Kind.BUYBACK_HEADER, null));
        for (ShopOffer offer : buybacks) {
            rows.add(new Row(Kind.OFFER, offer));
        }
        return rows;
    }

    /**
     * @return index among real offers, or {@code -1} when {@code displayIndex} is a header or out of range
     */
    public static int realOfferIndex(List<Row> rows, int displayIndex) {
        if (rows == null || displayIndex < 0 || displayIndex >= rows.size() || !rows.get(displayIndex).selectable()) {
            return -1;
        }
        int index = 0;
        for (int i = 0; i < displayIndex; i++) {
            if (rows.get(i).selectable()) {
                index++;
            }
        }
        return index;
    }

    public static int indexOfOffer(List<Row> rows, String offerId) {
        if (rows == null || offerId == null) {
            return -1;
        }
        int index = 0;
        for (Row row : rows) {
            if (!row.selectable()) {
                continue;
            }
            if (offerId.equals(row.offer().id())) {
                return index;
            }
            index++;
        }
        return -1;
    }

    public static boolean buyEnabled(ShopOffer offer) {
        return offer != null && offer.side() == TradeSide.SELL_TO_PLAYER;
    }

    public static boolean sellToShopEnabled(ShopOffer offer) {
        return offer != null && offer.side() == TradeSide.BUYBACK;
    }
}

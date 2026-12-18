package pnnh.mctradingpartners.client.screen;

import java.util.ArrayList;
import java.util.List;

import pnnh.mctradingpartners.shop.ShopTradeRules;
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

    /**
     * Positive integer quantity, or {@code null} when blank, non-numeric, or not greater than zero.
     */
    public static Integer parseQty(String text) {
        if (text == null) {
            return null;
        }
        String trimmed = text.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        try {
            int qty = Integer.parseInt(trimmed);
            return qty > 0 ? qty : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Copper for the enabled direction, or {@code -1} when nothing is selected or the quantity is invalid.
     */
    public static long estimateCopper(ShopOffer offer, String qtyText) {
        Integer qty = parseQty(qtyText);
        if (offer == null || qty == null) {
            return -1L;
        }
        if (offer.side() != TradeSide.SELL_TO_PLAYER && offer.side() != TradeSide.BUYBACK) {
            return -1L;
        }
        return ShopTradeRules.cost(offer.priceUnits(), qty);
    }

    public static boolean buyEnabled(ShopOffer offer, long cashierCopper, long cashierCapCopper, String qtyText) {
        if (offer == null || offer.side() != TradeSide.SELL_TO_PLAYER) {
            return false;
        }
        long cost = estimateCopper(offer, qtyText);
        return cost >= 0 && ShopTradeRules.fitsCashier(cashierCopper, cost, cashierCapCopper);
    }

    public static boolean sellToShopEnabled(ShopOffer offer, long cashierCopper, String qtyText) {
        if (offer == null || offer.side() != TradeSide.BUYBACK) {
            return false;
        }
        long cost = estimateCopper(offer, qtyText);
        return cost >= 0 && cashierCopper >= cost;
    }

    /** Lang key when this quantity would fail the cashier gate, otherwise empty. */
    public static String cashierBlockKey(ShopOffer offer, long cashierCopper, long cashierCapCopper, String qtyText) {
        long cost = estimateCopper(offer, qtyText);
        if (offer == null || cost < 0) {
            return "";
        }
        if (offer.side() == TradeSide.SELL_TO_PLAYER
                && !ShopTradeRules.fitsCashier(cashierCopper, cost, cashierCapCopper)) {
            return "mctradingpartners.trade.cashier_full";
        }
        if (offer.side() == TradeSide.BUYBACK && cashierCopper < cost) {
            return "mctradingpartners.trade.cashier_short";
        }
        return "";
    }
}

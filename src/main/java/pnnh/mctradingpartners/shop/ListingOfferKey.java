package pnnh.mctradingpartners.shop;

import java.util.Locale;
import java.util.Objects;

/**
 * Pure match key for listings: same item registry id + trade type (buy vs sell).
 * Keeps BUY and SELL for the same item independent.
 */
public final class ListingOfferKey {
    public enum TradeSide {
        BUY,
        SELL
    }

    private ListingOfferKey() {
    }

    public static boolean matches(String merchantItemId, TradeSide merchantSide,
                                  String targetItemId, TradeSide targetSide) {
        if (merchantSide != targetSide) {
            return false;
        }
        return equalsIgnoreCaseId(merchantItemId, targetItemId);
    }

    public static boolean equalsIgnoreCaseId(String a, String b) {
        if (a == null || b == null) {
            return false;
        }
        return a.equalsIgnoreCase(b);
    }

    /**
     * Simulate update-or-insert bookkeeping for unit tests without Minecraft types.
     */
    public static int applyOffer(java.util.List<Entry> entries, String itemId, TradeSide side, int priceVss) {
        Objects.requireNonNull(entries, "entries");
        for (int i = 0; i < entries.size(); i++) {
            Entry e = entries.get(i);
            if (matches(e.itemId(), e.side(), itemId, side)) {
                entries.set(i, new Entry(e.itemId(), e.side(), priceVss, e.id()));
                return e.id();
            }
        }
        int id = entries.size() + 1;
        entries.add(new Entry(itemId, side, priceVss, id));
        return id;
    }

    public record Entry(String itemId, TradeSide side, int priceVss, int id) {
        public Entry {
            itemId = itemId == null ? "" : itemId.toLowerCase(Locale.ROOT);
        }
    }
}

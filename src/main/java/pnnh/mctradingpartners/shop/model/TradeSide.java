package pnnh.mctradingpartners.shop.model;

/**
 * Offer direction: sell item to player, or buy item back from player.
 */
public enum TradeSide {
    /** Player pays LC, receives item (legacy VSS BUY). */
    SELL_TO_PLAYER("sell"),
    /** Player gives item, receives LC (legacy VSS SELL / buyback). */
    BUYBACK("buyback");

    private final String wire;

    TradeSide(String wire) {
        this.wire = wire;
    }

    public String wire() {
        return wire;
    }

    public static TradeSide fromWire(String value) {
        if (value == null || value.isBlank()) {
            return SELL_TO_PLAYER;
        }
        return switch (value.trim().toLowerCase()) {
            case "buyback", "vss_sell", "sell_from_player" -> BUYBACK;
            default -> SELL_TO_PLAYER;
        };
    }
}

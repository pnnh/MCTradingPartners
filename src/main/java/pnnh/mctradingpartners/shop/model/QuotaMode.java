package pnnh.mctradingpartners.shop.model;

/**
 * How a buyback quota is replenished. Unlimited is never allowed.
 */
public enum QuotaMode {
    STATIC("static"),
    TIMED("timed"),
    /** System shops only. Personal buyback must stay static or timed. */
    UNLIMITED("unlimited");

    private final String wire;

    QuotaMode(String wire) {
        this.wire = wire;
    }

    public String wire() {
        return wire;
    }

    public static QuotaMode fromWire(String value) {
        if (value == null || value.isBlank()) {
            return STATIC;
        }
        return switch (value.trim().toLowerCase()) {
            case "timed" -> TIMED;
            case "unlimited" -> UNLIMITED;
            default -> STATIC;
        };
    }
}

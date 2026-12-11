package pnnh.mctradingpartners.shop.model;

/**
 * How a system shop sell offer is stocked.
 */
public enum SupplyMode {
    UNLIMITED("unlimited"),
    STATIC("static"),
    TIMED("timed");

    private final String wire;

    SupplyMode(String wire) {
        this.wire = wire;
    }

    public String wire() {
        return wire;
    }

    public static SupplyMode fromWire(String value) {
        if (value == null || value.isBlank()) {
            return STATIC;
        }
        return switch (value.trim().toLowerCase()) {
            case "unlimited" -> UNLIMITED;
            case "timed" -> TIMED;
            case "static" -> STATIC;
            default -> STATIC;
        };
    }
}

package pnnh.mctradingpartners.shop.model;

/**
 * How a system shop sell offer is stocked.
 */
public enum SupplyMode {
    /** Personal default: real stacks only. */
    PHYSICAL("physical"),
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
            return PHYSICAL;
        }
        return switch (value.trim().toLowerCase()) {
            case "unlimited" -> UNLIMITED;
            case "static" -> STATIC;
            case "timed" -> TIMED;
            default -> PHYSICAL;
        };
    }
}

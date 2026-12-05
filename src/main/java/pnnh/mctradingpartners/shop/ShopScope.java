package pnnh.mctradingpartners.shop;

/**
 * Shop authority scope: system directory vs personal owner directory.
 */
public enum ShopScope {
    SYSTEM("system"),
    PERSONAL("personal");

    private final String wire;

    ShopScope(String wire) {
        this.wire = wire;
    }

    public String wire() {
        return wire;
    }

    public static ShopScope fromWire(String value) {
        if (value == null || value.isBlank()) {
            return PERSONAL;
        }
        return "system".equalsIgnoreCase(value.trim()) ? SYSTEM : PERSONAL;
    }
}

package pnnh.mctradingpartners.shop;

import java.util.regex.Pattern;

/**
 * Validates shop ids: letters, digits, hyphen, underscore only (no path segments).
 */
public final class ShopIdRules {
    private static final Pattern VALID = Pattern.compile("^[A-Za-z0-9_-]+$");

    private ShopIdRules() {
    }

    public static boolean isValid(String shopId) {
        if (shopId == null || shopId.isBlank()) {
            return false;
        }
        String id = shopId.trim();
        return VALID.matcher(id).matches();
    }

    public static String requireValid(String shopId) {
        String id = shopId == null ? "" : shopId.trim();
        if (!isValid(id)) {
            throw new IllegalArgumentException("invalid shop id: " + shopId);
        }
        return id;
    }
}

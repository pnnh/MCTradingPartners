package pnnh.mctradingpartners.shop;

/**
 * Pure settlement-type switch guard (no ViScriptShop / Minecraft types).
 */
public final class CategoryTypeGuard {
    private CategoryTypeGuard() {
    }

    public static boolean canSwitchShopType(int merchantCount) {
        return merchantCount <= 0;
    }
}

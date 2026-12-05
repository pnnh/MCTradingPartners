package pnnh.mctradingpartners.shop;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CategoryTypeGuardTest {
    @Test
    void emptyCategoryMaySwitchSettlement() {
        assertTrue(CategoryTypeGuard.canSwitchShopType(0));
    }

    @Test
    void nonemptyCategoryMayNotSwitchSettlement() {
        assertFalse(CategoryTypeGuard.canSwitchShopType(1));
        assertFalse(CategoryTypeGuard.canSwitchShopType(12));
    }
}

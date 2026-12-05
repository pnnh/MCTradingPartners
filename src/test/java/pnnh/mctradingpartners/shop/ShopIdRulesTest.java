package pnnh.mctradingpartners.shop;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ShopIdRulesTest {
    @Test
    void acceptsLettersDigitsHyphenUnderscore() {
        assertTrue(ShopIdRules.isValid("demo"));
        assertTrue(ShopIdRules.isValid("My_Shop-1"));
    }

    @Test
    void rejectsPathAndEmpty() {
        assertFalse(ShopIdRules.isValid(""));
        assertFalse(ShopIdRules.isValid("a/b"));
        assertFalse(ShopIdRules.isValid("a\\b"));
        assertFalse(ShopIdRules.isValid("has space"));
        assertThrows(IllegalArgumentException.class, () -> ShopIdRules.requireValid("../x"));
    }
}

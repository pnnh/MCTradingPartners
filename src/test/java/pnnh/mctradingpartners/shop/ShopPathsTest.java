package pnnh.mctradingpartners.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;

class ShopPathsTest {
    @Test
    void normalizeStripsExtensionAndSlashes() {
        assertEquals("demo", ShopPaths.normalizeId("demo.tshop"));
        assertEquals("demo", ShopPaths.normalizeId("/demo/"));
    }

    @Test
    void fileUnderUsesSystemDir() {
        Path root = Path.of("mcstorage", "mctradingpartners");
        Path path = ShopPaths.fileUnder(root, "shop1");
        String s = path.toString().replace('\\', '/');
        assertTrue(s.contains("system/shop1.tshop") || s.endsWith("system/shop1.tshop"));
        assertTrue(s.endsWith("shop1.tshop"));
        assertFalse(s.contains("personal"));
    }

    @Test
    void fileUnderRejectsInvalidId() {
        Path root = Path.of("mcstorage", "mctradingpartners");
        assertThrows(IllegalArgumentException.class, () -> ShopPaths.fileUnder(root, "a/b"));
    }
}

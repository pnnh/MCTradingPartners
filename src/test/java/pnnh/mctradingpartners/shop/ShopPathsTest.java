package pnnh.mctradingpartners.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class ShopPathsTest {
    @Test
    void normalizeStripsExtensionAndSlashes() {
        assertEquals("demo", ShopPaths.normalizeId("demo.tshop"));
        assertEquals("demo", ShopPaths.normalizeId("/demo/"));
    }

    @Test
    void fileUnderPersonalUsesOwnerDir() {
        UUID owner = UUID.fromString("aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee");
        Path root = Path.of("mcstorage", "mctradingpartners");
        Path path = ShopPaths.fileUnder(root, ShopScope.PERSONAL, owner, "shop1");
        String s = path.toString().replace('\\', '/');
        assertTrue(s.contains("personal/" + owner));
        assertTrue(s.endsWith("shop1.tshop"));
    }

    @Test
    void fileUnderRejectsInvalidId() {
        Path root = Path.of("mcstorage", "mctradingpartners");
        assertThrows(IllegalArgumentException.class,
                () -> ShopPaths.fileUnder(root, ShopScope.SYSTEM, null, "a/b"));
    }
}

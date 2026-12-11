package pnnh.mctradingpartners.shop;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.junit.jupiter.api.Test;

class ShopAccessTest {
    private final UUID alice = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Test
    void editRequiresManagePermission() {
        assertFalse(ShopAccess.canEdit(alice, false));
        assertTrue(ShopAccess.canEdit(alice, true));
    }
}

package pnnh.mctradingpartners.shop;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.junit.jupiter.api.Test;

class ShopAccessTest {
    private final UUID alice = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private final UUID bob = UUID.fromString("22222222-2222-2222-2222-222222222222");

    @Test
    void personalOwnerCanEditWithoutManage() {
        assertTrue(ShopAccess.canEdit(alice, false, ShopScope.PERSONAL, alice));
    }

    @Test
    void personalOtherRequiresManage() {
        assertFalse(ShopAccess.canEdit(alice, false, ShopScope.PERSONAL, bob));
        assertTrue(ShopAccess.canEdit(alice, true, ShopScope.PERSONAL, bob));
    }

    @Test
    void systemRequiresManage() {
        assertFalse(ShopAccess.canEdit(alice, false, ShopScope.SYSTEM, null));
        assertTrue(ShopAccess.canEdit(alice, true, ShopScope.SYSTEM, null));
    }
}

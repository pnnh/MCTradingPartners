package pnnh.mctradingpartners.shop;

import java.util.Objects;
import java.util.UUID;

/**
 * Edit permission: manage level only. Shops are system shops.
 */
public final class ShopAccess {
    private ShopAccess() {
    }

    public static boolean canEdit(UUID actorUuid, boolean hasManagePermission) {
        Objects.requireNonNull(actorUuid, "actorUuid");
        return hasManagePermission;
    }
}

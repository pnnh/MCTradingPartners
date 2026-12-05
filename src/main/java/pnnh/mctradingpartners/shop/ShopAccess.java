package pnnh.mctradingpartners.shop;

import java.util.Objects;
import java.util.UUID;

/**
 * Pure permission rules for opening/saving shops (no Minecraft types).
 */
public final class ShopAccess {
    private ShopAccess() {
    }

    /**
     * @param actorUuid        operator uuid
     * @param hasManagePermission whether actor meets manage/OP permission level
     * @param scope            target scope
     * @param ownerUuid        personal owner; ignored for system
     */
    public static boolean canEdit(
            UUID actorUuid,
            boolean hasManagePermission,
            ShopScope scope,
            UUID ownerUuid
    ) {
        Objects.requireNonNull(actorUuid, "actorUuid");
        Objects.requireNonNull(scope, "scope");
        if (scope == ShopScope.SYSTEM) {
            return hasManagePermission;
        }
        if (ownerUuid == null) {
            return false;
        }
        if (actorUuid.equals(ownerUuid)) {
            return true;
        }
        return hasManagePermission;
    }
}

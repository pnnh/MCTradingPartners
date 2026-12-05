package pnnh.mctradingpartners.shop;

import java.nio.file.Path;
import java.util.UUID;

import pnnh.mctradingpartners.MCTradingPartners;

import net.neoforged.fml.loading.FMLPaths;

/**
 * Authoritative shop roots under {@code mcstorage/mctradingpartners}.
 */
public final class ShopPaths {
    public static final String EXTENSION = ".tshop";
    public static final String MCSTORAGE = "mcstorage";

    private ShopPaths() {
    }

    /** {@code <gamedir>/mcstorage/mctradingpartners} */
    public static Path modDataRoot() {
        return FMLPaths.GAMEDIR.get()
                .resolve(MCSTORAGE)
                .resolve(MCTradingPartners.MOD_ID)
                .toAbsolutePath()
                .normalize();
    }

    public static Path systemDir() {
        return modDataRoot().resolve("system");
    }

    public static Path personalDir(UUID ownerUuid) {
        requireOwner(ownerUuid);
        return modDataRoot().resolve("personal").resolve(ownerUuid.toString());
    }

    public static Path directoryFor(ShopScope scope, UUID ownerUuid) {
        return directoryUnder(modDataRoot(), scope, ownerUuid);
    }

    /** Pure path join for tests (no FML). */
    public static Path directoryUnder(Path modRoot, ShopScope scope, UUID ownerUuid) {
        if (scope == ShopScope.SYSTEM) {
            return modRoot.resolve("system");
        }
        requireOwner(ownerUuid);
        return modRoot.resolve("personal").resolve(ownerUuid.toString());
    }

    public static Path fileFor(ShopScope scope, UUID ownerUuid, String shopId) {
        return fileUnder(modDataRoot(), scope, ownerUuid, shopId);
    }

    /** Pure path join for tests (no FML). */
    public static Path fileUnder(Path modRoot, ShopScope scope, UUID ownerUuid, String shopId) {
        String id = ShopIdRules.requireValid(shopId);
        Path root = directoryUnder(modRoot, scope, ownerUuid).normalize();
        Path resolved = root.resolve(id + EXTENSION).normalize();
        if (!resolved.startsWith(root)) {
            throw new IllegalArgumentException("Shop id escapes root: " + shopId);
        }
        return resolved;
    }

    public static String normalizeId(String shopId) {
        String trimmed = shopId == null ? "" : shopId.trim().replace('\\', '/');
        if (trimmed.regionMatches(true, Math.max(0, trimmed.length() - EXTENSION.length()),
                EXTENSION, 0, EXTENSION.length())) {
            trimmed = trimmed.substring(0, trimmed.length() - EXTENSION.length());
        }
        while (trimmed.startsWith("/")) {
            trimmed = trimmed.substring(1);
        }
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    private static void requireOwner(UUID ownerUuid) {
        if (ownerUuid == null) {
            throw new IllegalArgumentException("ownerUuid required for personal shops");
        }
    }
}

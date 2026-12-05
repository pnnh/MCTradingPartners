package pnnh.mctradingpartners.shop;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

import pnnh.mctradingpartners.MCTradingPartners;
import pnnh.mctradingpartners.shop.codec.TshopCodec;
import pnnh.mctradingpartners.shop.model.SystemShop;

/**
 * Server-side load / create / atomic save for authoritative {@code .tshop} files.
 */
public final class ServerShopStore {
    private ServerShopStore() {
    }

    public static SystemShop loadOrCreate(ShopScope scope, UUID ownerUuid, String shopId) throws IOException {
        String id = ShopIdRules.requireValid(ShopPaths.normalizeId(shopId));
        Path file = ShopPaths.fileFor(scope, ownerUuid, id);
        if (Files.isRegularFile(file)) {
            SystemShop shop = TshopCodec.parse(Files.readString(file, StandardCharsets.UTF_8));
            if (shop.id() == null || shop.id().isBlank()) {
                shop.setId(id);
            }
            return shop;
        }
        Files.createDirectories(file.getParent());
        SystemShop empty = new SystemShop();
        empty.setId(id);
        empty.setDisplayName(id);
        atomicWrite(file, TshopCodec.format(empty));
        MCTradingPartners.LOGGER.info("Created empty shop scope={} owner={} id={}", scope, ownerUuid, id);
        return empty;
    }

    public static void save(ShopScope scope, UUID ownerUuid, String shopId, SystemShop shop) throws IOException {
        String id = ShopIdRules.requireValid(ShopPaths.normalizeId(shopId));
        shop.setId(id);
        Path file = ShopPaths.fileFor(scope, ownerUuid, id);
        Files.createDirectories(file.getParent());
        atomicWrite(file, TshopCodec.format(shop));
        MCTradingPartners.LOGGER.info("Saved shop scope={} owner={} id={} bytes={}",
                scope, ownerUuid, id, Files.size(file));
    }

    public static void saveText(ShopScope scope, UUID ownerUuid, String shopId, String tshopText) throws IOException {
        SystemShop parsed = TshopCodec.parse(tshopText);
        save(scope, ownerUuid, shopId, parsed);
    }

    private static void atomicWrite(Path file, String text) throws IOException {
        Path tmp = file.resolveSibling(file.getFileName().toString() + ".tmp");
        Files.writeString(tmp, text, StandardCharsets.UTF_8);
        try {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}

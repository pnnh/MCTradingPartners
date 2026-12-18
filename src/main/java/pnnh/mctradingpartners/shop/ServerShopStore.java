package pnnh.mctradingpartners.shop;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import pnnh.mctradingpartners.MCTradingPartners;
import pnnh.mctradingpartners.shop.codec.TshopCodec;
import pnnh.mctradingpartners.shop.model.SystemShop;

/**
 * Server-side load / draft / save / delete for authoritative system {@code .tshop} files.
 * {@link #draft(String)} never touches disk. {@link #save(String, SystemShop)} creates the file.
 */
public final class ServerShopStore {
    private ServerShopStore() {
    }

    public static boolean exists(String shopId) {
        String id = ShopPaths.normalizeId(shopId);
        if (!ShopIdRules.isValid(id)) {
            return false;
        }
        return Files.isRegularFile(ShopPaths.fileFor(id));
    }

    /** Load an existing file. Throws when the file is missing. */
    public static SystemShop load(String shopId) throws IOException {
        String id = ShopIdRules.requireValid(ShopPaths.normalizeId(shopId));
        Path file = ShopPaths.fileFor(id);
        if (!Files.isRegularFile(file)) {
            throw new IOException("shop not found: " + id);
        }
        SystemShop shop = TshopCodec.parse(Files.readString(file, StandardCharsets.UTF_8));
        if (shop.id() == null || shop.id().isBlank()) {
            shop.setId(id);
        }
        return shop;
    }

    /** In-memory empty shop. Does not create a file. */
    public static SystemShop draft(String shopId) {
        String id = ShopIdRules.requireValid(ShopPaths.normalizeId(shopId));
        SystemShop empty = new SystemShop();
        empty.setId(id);
        empty.setDisplayName(id);
        empty.setSchemaVersion(SystemShop.SCHEMA_VERSION);
        return empty;
    }

    public static void save(String shopId, SystemShop shop) throws IOException {
        String id = ShopIdRules.requireValid(ShopPaths.normalizeId(shopId));
        shop.setId(id);
        Path file = ShopPaths.fileFor(id);
        Files.createDirectories(file.getParent());
        atomicWrite(file, TshopCodec.format(shop));
        MCTradingPartners.LOGGER.info("Saved system shop id={} bytes={}", id, Files.size(file));
    }

    public static void saveText(String shopId, String tshopText) throws IOException {
        SystemShop parsed = TshopCodec.parse(tshopText);
        save(shopId, parsed);
    }

    /**
     * Delete the shop file whether or not it still has offers.
     *
     * @return true if a file was removed
     */
    public static boolean delete(String shopId) throws IOException {
        String id = ShopIdRules.requireValid(ShopPaths.normalizeId(shopId));
        Path file = ShopPaths.fileFor(id);
        if (!Files.isRegularFile(file)) {
            return false;
        }
        Files.delete(file);
        MCTradingPartners.LOGGER.info("Deleted system shop id={}", id);
        return true;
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

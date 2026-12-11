package pnnh.mctradingpartners.shop;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import pnnh.mctradingpartners.MCTradingPartners;
import pnnh.mctradingpartners.shop.codec.TshopCodec;
import pnnh.mctradingpartners.shop.model.SystemShop;

/**
 * Server-side load / create / list / delete for authoritative system {@code .tshop} files.
 */
public final class ServerShopStore {
    public record ListEntry(String shopId, int offerCount) {
    }

    private ServerShopStore() {
    }

    public static boolean exists(String shopId) {
        String id = ShopPaths.normalizeId(shopId);
        if (!ShopIdRules.isValid(id)) {
            return false;
        }
        return Files.isRegularFile(ShopPaths.fileFor(id));
    }

    public static List<ListEntry> listEntries() throws IOException {
        Path dir = ShopPaths.directoryFor();
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        List<ListEntry> out = new ArrayList<>();
        try (Stream<Path> files = Files.list(dir)) {
            for (Path path : files.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().endsWith(ShopPaths.EXTENSION))
                    .sorted(Comparator.comparing(p -> p.getFileName().toString()))
                    .toList()) {
                String name = path.getFileName().toString();
                String id = name.substring(0, name.length() - ShopPaths.EXTENSION.length());
                int offers = 0;
                try {
                    SystemShop shop = TshopCodec.parse(Files.readString(path, StandardCharsets.UTF_8));
                    offers = ShopDeleteGuard.offerCount(shop);
                } catch (Exception e) {
                    MCTradingPartners.LOGGER.warn("Failed reading shop for list {}: {}", path, e.toString());
                }
                out.add(new ListEntry(id, offers));
            }
        }
        return List.copyOf(out);
    }

    public static SystemShop loadOrCreate(String shopId) throws IOException {
        String id = ShopIdRules.requireValid(ShopPaths.normalizeId(shopId));
        Path file = ShopPaths.fileFor(id);
        if (Files.isRegularFile(file)) {
            SystemShop shop = TshopCodec.parse(Files.readString(file, StandardCharsets.UTF_8));
            if (shop.id() == null || shop.id().isBlank()) {
                shop.setId(id);
            }
            return shop;
        }
        return createEmpty(id);
    }

    /** Create only if missing; throws if already exists. */
    public static SystemShop createNew(String shopId) throws IOException {
        String id = ShopIdRules.requireValid(ShopPaths.normalizeId(shopId));
        if (exists(id)) {
            throw new IOException("shop already exists: " + id);
        }
        return createEmpty(id);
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
     * @return true if deleted
     */
    public static boolean deleteIfEmpty(String shopId) throws IOException {
        String id = ShopIdRules.requireValid(ShopPaths.normalizeId(shopId));
        Path file = ShopPaths.fileFor(id);
        if (!Files.isRegularFile(file)) {
            return false;
        }
        SystemShop shop = TshopCodec.parse(Files.readString(file, StandardCharsets.UTF_8));
        if (!ShopDeleteGuard.canDelete(shop)) {
            throw new IOException("shop not empty: " + ShopDeleteGuard.offerCount(shop) + " offers");
        }
        Files.delete(file);
        MCTradingPartners.LOGGER.info("Deleted empty system shop id={}", id);
        return true;
    }

    private static SystemShop createEmpty(String id) throws IOException {
        Path file = ShopPaths.fileFor(id);
        Files.createDirectories(file.getParent());
        SystemShop empty = new SystemShop();
        empty.setId(id);
        empty.setDisplayName(id);
        atomicWrite(file, TshopCodec.format(empty));
        MCTradingPartners.LOGGER.info("Created empty system shop id={}", id);
        return empty;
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

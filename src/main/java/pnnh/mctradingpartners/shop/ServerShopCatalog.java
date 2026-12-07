package pnnh.mctradingpartners.shop;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import pnnh.mctradingpartners.MCTradingPartners;
import pnnh.mctradingpartners.shop.codec.TshopCodec;
import pnnh.mctradingpartners.shop.model.SystemShop;

/**
 * In-memory index of authoritative shops under {@code mcstorage/mctradingpartners}.
 */
public final class ServerShopCatalog {
    private static final Map<String, SystemShop> SHOPS = new LinkedHashMap<>();

    private ServerShopCatalog() {
    }

    public static Path root() {
        return ShopPaths.modDataRoot();
    }

    public static synchronized Map<String, SystemShop> snapshot() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(SHOPS));
    }

    public static synchronized Optional<SystemShop> get(String key) {
        return Optional.ofNullable(SHOPS.get(key));
    }

    public static synchronized int reload() {
        SHOPS.clear();
        Path root = root();
        try {
            Files.createDirectories(root);
            Files.createDirectories(ShopPaths.systemDir());
        } catch (IOException e) {
            MCTradingPartners.LOGGER.error("Cannot create shop root {}", root, e);
            return 0;
        }
        int loaded = 0;
        loaded += loadTree(ShopPaths.systemDir(), "system/");
        Path personalRoot = root.resolve("personal");
        if (Files.isDirectory(personalRoot)) {
            try (Stream<Path> owners = Files.list(personalRoot)) {
                for (Path ownerDir : owners.filter(Files::isDirectory).toList()) {
                    String owner = ownerDir.getFileName().toString();
                    loaded += loadTree(ownerDir, "personal/" + owner + "/");
                }
            } catch (IOException e) {
                MCTradingPartners.LOGGER.error("Failed listing personal shops", e);
            }
        }
        MCTradingPartners.LOGGER.info("ServerShopCatalog reload: {} shops from {}", loaded, root);
        return loaded;
    }

    private static int loadTree(Path dir, String keyPrefix) {
        if (!Files.isDirectory(dir)) {
            return 0;
        }
        int loaded = 0;
        try (Stream<Path> files = Files.list(dir)) {
            for (Path path : files.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().endsWith(ShopPaths.EXTENSION))
                    .toList()) {
                try {
                    String name = path.getFileName().toString();
                    String id = name.substring(0, name.length() - ShopPaths.EXTENSION.length());
                    SystemShop shop = TshopCodec.parse(Files.readString(path, StandardCharsets.UTF_8));
                    if (shop.id() == null || shop.id().isBlank()) {
                        shop.setId(id);
                    }
                    if (keyPrefix.startsWith("system/") && SystemShopMigration.backupAndApply(path, shop)) {
                        ServerShopStore.save(ShopScope.SYSTEM, null, id, shop);
                    }
                    SHOPS.put(keyPrefix + id, shop);
                    loaded++;
                } catch (Exception e) {
                    MCTradingPartners.LOGGER.error("Failed loading server shop {}", path, e);
                }
            }
        } catch (IOException e) {
            MCTradingPartners.LOGGER.error("Failed walking {}", dir, e);
        }
        return loaded;
    }
}

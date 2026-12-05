package pnnh.mctradingpartners.shop;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import com.lowdragmc.lowdraglib2.LDLib2;
import com.lowdragmc.lowdraglib2.Platform;
import com.viscriptshop.gui.data.CategoryInfo;
import com.viscriptshop.gui.data.Shop;
import com.viscriptshop.gui.data.ShopInfo;
import com.viscriptshop.util.ShopHelper;

import pnnh.mctradingpartners.MCTradingPartners;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;

/**
 * List / load / save ViScriptShop {@code .shop} files under LDLib2 assets.
 */
public final class ShopFileService {
    public record ShopHandle(String relativeId, Path file) {
    }

    public record ShopSnapshot(int categories, int merchants, long fileBytes, long lastModifiedMillis) {
    }

    private ShopFileService() {
    }

    public static Path shopRoot() {
        File assets = LDLib2.getAssetsDir();
        Path root = new File(assets, ShopHelper.SHOP_PATH).toPath().toAbsolutePath().normalize();
        MCTradingPartners.LOGGER.debug(
                "shopRoot assetsDir={} shopPath={} resolved={}",
                assets.getAbsolutePath(), ShopHelper.SHOP_PATH, root);
        return root;
    }

    /** Strip a trailing {@code .shop} so {@code new} and {@code new.shop} resolve the same file. */
    public static String normalizeShopId(String shopId) {
        String trimmed = shopId == null ? "" : shopId.trim().replace('\\', '/');
        if (trimmed.regionMatches(true, Math.max(0, trimmed.length() - Shop.SUFFIX.length()),
                Shop.SUFFIX, 0, Shop.SUFFIX.length())) {
            trimmed = trimmed.substring(0, trimmed.length() - Shop.SUFFIX.length());
        }
        return ShopHelper.normalizeShopLocation(trimmed);
    }

    public static List<ShopHandle> listShops() {
        Path root = shopRoot();
        MCTradingPartners.LOGGER.info("Listing shops under {}", root.toAbsolutePath());
        if (!Files.isDirectory(root)) {
            MCTradingPartners.LOGGER.warn("Shop root does not exist: {}", root.toAbsolutePath());
            return List.of();
        }
        List<ShopHandle> out = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(root)) {
            walk.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().endsWith(Shop.SUFFIX))
                    .sorted(Comparator.comparing(p -> root.relativize(p).toString().replace('\\', '/')))
                    .forEach(path -> {
                        String rel = root.relativize(path).toString().replace('\\', '/');
                        if (rel.endsWith(Shop.SUFFIX)) {
                            rel = rel.substring(0, rel.length() - Shop.SUFFIX.length());
                        }
                        try {
                            String normalized = ShopHelper.normalizeShopLocation(rel);
                            out.add(new ShopHandle(normalized, path.toAbsolutePath().normalize()));
                        } catch (IllegalArgumentException ignored) {
                            MCTradingPartners.LOGGER.warn("Skipping invalid shop path {}", rel);
                        }
                    });
        } catch (IOException e) {
            MCTradingPartners.LOGGER.error("Failed to list shop files under {}", root, e);
        }
        MCTradingPartners.LOGGER.info("Found {} shop file(s): {}", out.size(),
                out.stream().map(ShopHandle::relativeId).toList());
        return out;
    }

    public static Optional<ShopHandle> find(String shopId) {
        String normalized;
        try {
            normalized = normalizeShopId(shopId);
        } catch (IllegalArgumentException e) {
            MCTradingPartners.LOGGER.warn("Invalid shop id '{}': {}", shopId, e.getMessage());
            return Optional.empty();
        }
        Path path = shopRoot().resolve(normalized + Shop.SUFFIX).toAbsolutePath().normalize();
        MCTradingPartners.LOGGER.info("Resolving shop id='{}' -> relativeId='{}' path={} exists={}",
                shopId, normalized, path, Files.isRegularFile(path));
        if (!Files.isRegularFile(path)) {
            return Optional.empty();
        }
        return Optional.of(new ShopHandle(normalized, path));
    }

    public static ShopSnapshot snapshot(ShopHandle handle, ShopInfo info) throws IOException {
        long bytes = Files.size(handle.file());
        long mtime = Files.getLastModifiedTime(handle.file()).toMillis();
        int categories = info.getCategoryInfos() == null ? 0 : info.getCategoryInfos().size();
        int merchants = 0;
        if (info.getCategoryInfos() != null) {
            for (CategoryInfo category : info.getCategoryInfos()) {
                if (category.getMerchants() != null) {
                    merchants += category.getMerchants().size();
                }
            }
        }
        return new ShopSnapshot(categories, merchants, bytes, mtime);
    }

    public static ShopInfo load(ShopHandle handle) throws IOException {
        Path absolute = handle.file().toAbsolutePath().normalize();
        MCTradingPartners.LOGGER.info("Loading shop relativeId={} path={}", handle.relativeId(), absolute);
        try (InputStream in = Files.newInputStream(absolute)) {
            CompoundTag tag = NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap());
            ShopInfo info = Shop.deserializeRuntimeInfo(Platform.getFrozenRegistry(), tag, true);
            ShopSnapshot snap = snapshot(new ShopHandle(handle.relativeId(), absolute), info);
            MCTradingPartners.LOGGER.info(
                    "Loaded shop relativeId={} bytes={} mtime={} categories={} merchants={} name='{}'",
                    handle.relativeId(), snap.fileBytes(), snap.lastModifiedMillis(),
                    snap.categories(), snap.merchants(), info.getName());
            return info;
        }
    }

    public static void save(ShopHandle handle, ShopInfo shopInfo) throws IOException {
        Path absolute = handle.file().toAbsolutePath().normalize();
        Path parent = absolute.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        long beforeBytes = Files.isRegularFile(absolute) ? Files.size(absolute) : 0L;
        int beforeCategories = shopInfo.getCategoryInfos() == null ? 0 : shopInfo.getCategoryInfos().size();
        int beforeMerchants = 0;
        if (shopInfo.getCategoryInfos() != null) {
            for (CategoryInfo category : shopInfo.getCategoryInfos()) {
                if (category.getMerchants() != null) {
                    beforeMerchants += category.getMerchants().size();
                }
            }
        }

        CompoundTag tag = Shop.serializeRuntimeNBT(Platform.getFrozenRegistry(), shopInfo);
        Path temp = absolute.resolveSibling(absolute.getFileName().toString() + ".tmp");
        MCTradingPartners.LOGGER.info(
                "Saving shop relativeId={} path={} temp={} (diskBytesBefore={} inMemory categories={} merchants={})",
                handle.relativeId(), absolute, temp, beforeBytes, beforeCategories, beforeMerchants);

        try (OutputStream out = Files.newOutputStream(temp)) {
            NbtIo.writeCompressed(tag, out);
        }
        try {
            Files.move(temp, absolute, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException atomicFailed) {
            MCTradingPartners.LOGGER.warn(
                    "ATOMIC_MOVE failed for {} ({}), falling back to REPLACE_EXISTING",
                    absolute, atomicFailed.toString());
            Files.move(temp, absolute, StandardCopyOption.REPLACE_EXISTING);
        }
        ShopHelper.clearCache();
        ShopSnapshot after = snapshot(new ShopHandle(handle.relativeId(), absolute), shopInfo);
        MCTradingPartners.LOGGER.info(
                "Saved shop relativeId={} path={} bytes={} mtime={} categories={} merchants={}. "
                        + "If ViScriptShop editor already has this file open, close and reopen it to reload disk.",
                handle.relativeId(), absolute, after.fileBytes(), after.lastModifiedMillis(),
                after.categories(), after.merchants());
    }

    public static ShopHandle createEmpty(String shopId, String displayName) throws IOException {
        String normalized = normalizeShopId(shopId);
        Path path = shopRoot().resolve(normalized + Shop.SUFFIX).toAbsolutePath().normalize();
        Files.createDirectories(path.getParent());
        ShopInfo info = new ShopInfo();
        info.setName(displayName == null || displayName.isBlank() ? normalized : displayName);
        info.setQuickOpening(true);
        ShopHandle handle = new ShopHandle(normalized, path);
        MCTradingPartners.LOGGER.info("Creating empty shop relativeId={} path={}", normalized, path);
        save(handle, info);
        return handle;
    }
}

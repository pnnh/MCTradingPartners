package pnnh.mctradingpartners.shop;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.viscriptshop.gui.data.CategoryInfo;
import com.viscriptshop.gui.data.MerchantInfo;
import com.viscriptshop.gui.data.ShopInfo;

import pnnh.mctradingpartners.config.TradingConfig;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Mutate in-memory {@link ShopInfo} for currency buy listings.
 */
public final class ShopListingService {
    public record ListResult(boolean updatedExisting, MerchantInfo merchant, CategoryInfo category) {
    }

    private ShopListingService() {
    }

    public static Optional<MerchantInfo> findBuyMerchant(ShopInfo shop, Item item) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        for (CategoryInfo category : shop.getCategoryInfos()) {
            if (category.getShopType() != CategoryInfo.ShopType.CURRENCY) {
                continue;
            }
            for (MerchantInfo merchant : category.getMerchants()) {
                if (merchant.getTradeType() != MerchantInfo.TradeType.BUY) {
                    continue;
                }
                ItemStack result = merchant.getItemResult();
                if (!result.isEmpty() && BuiltInRegistries.ITEM.getKey(result.getItem()).equals(id)) {
                    return Optional.of(merchant);
                }
            }
        }
        return Optional.empty();
    }

    public static ListResult listBuy(ShopInfo shop, ItemStack stack, double money, String categoryName, String iconItemId) {
        Item item = stack.getItem();
        Optional<MerchantInfo> existing = findBuyMerchant(shop, item);
        if (existing.isPresent()) {
            MerchantInfo merchant = existing.get();
            merchant.setMoney(money);
            merchant.setStock(TradingConfig.DEFAULT_STOCK.get());
            merchant.setItemResult(new ItemStack(item, 1));
            return new ListResult(true, merchant, findCategoryContaining(shop, merchant).orElse(null));
        }

        CategoryInfo category = findOrCreateCurrencyCategory(shop, categoryName, iconItemId, stack);
        MerchantInfo merchant = new MerchantInfo();
        merchant.setId(UUID.randomUUID().toString());
        merchant.setTradeType(MerchantInfo.TradeType.BUY);
        merchant.setMoney(money);
        merchant.setStock(TradingConfig.DEFAULT_STOCK.get());
        merchant.setXp(0);
        merchant.setItemResult(new ItemStack(item, 1));
        category.getMerchants().add(merchant);
        return new ListResult(false, merchant, category);
    }

    public static boolean unlistBuy(ShopInfo shop, Item item) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        boolean removed = false;
        for (CategoryInfo category : shop.getCategoryInfos()) {
            if (category.getShopType() != CategoryInfo.ShopType.CURRENCY) {
                continue;
            }
            List<MerchantInfo> merchants = category.getMerchants();
            removed |= merchants.removeIf(merchant -> {
                if (merchant.getTradeType() != MerchantInfo.TradeType.BUY) {
                    return false;
                }
                ItemStack result = merchant.getItemResult();
                return !result.isEmpty() && BuiltInRegistries.ITEM.getKey(result.getItem()).equals(id);
            });
        }
        return removed;
    }

    public static boolean unlistByMerchantId(ShopInfo shop, String merchantId) {
        boolean removed = false;
        for (CategoryInfo category : shop.getCategoryInfos()) {
            removed |= category.getMerchants().removeIf(m -> merchantId.equals(m.getId()));
        }
        return removed;
    }

    public static List<String> categoryNames(ShopInfo shop) {
        List<String> names = new ArrayList<>();
        for (CategoryInfo category : shop.getCategoryInfos()) {
            if (category.getShopType() == CategoryInfo.ShopType.CURRENCY) {
                names.add(category.getName());
            }
        }
        return names;
    }

    private static Optional<CategoryInfo> findCategoryContaining(ShopInfo shop, MerchantInfo merchant) {
        for (CategoryInfo category : shop.getCategoryInfos()) {
            if (category.getMerchants().contains(merchant)) {
                return Optional.of(category);
            }
        }
        return Optional.empty();
    }

    private static CategoryInfo findOrCreateCurrencyCategory(ShopInfo shop, String categoryName, String iconItemId,
            ItemStack fallbackIcon) {
        String name = categoryName == null || categoryName.isBlank() ? "杂项" : categoryName;
        for (CategoryInfo category : shop.getCategoryInfos()) {
            if (category.getShopType() == CategoryInfo.ShopType.CURRENCY
                    && name.equalsIgnoreCase(category.getName())) {
                return category;
            }
        }
        CategoryInfo created = new CategoryInfo();
        created.setId(UUID.randomUUID().toString());
        created.setName(name);
        created.setShopType(CategoryInfo.ShopType.CURRENCY);
        created.setIconType(CategoryInfo.IconType.ITEM);
        ItemStack icon = resolveIcon(iconItemId, fallbackIcon);
        created.setIconItem(icon);
        shop.getCategoryInfos().add(created);
        return created;
    }

    private static ItemStack resolveIcon(String iconItemId, ItemStack fallback) {
        if (iconItemId != null && !iconItemId.isBlank()) {
            ResourceLocation id = ResourceLocation.tryParse(iconItemId);
            if (id != null && BuiltInRegistries.ITEM.containsKey(id)) {
                return new ItemStack(BuiltInRegistries.ITEM.get(id));
            }
        }
        return fallback.copyWithCount(1);
    }
}

package pnnh.mctradingpartners.shop;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.viscriptshop.gui.data.CategoryInfo;
import com.viscriptshop.gui.data.MerchantInfo;
import com.viscriptshop.gui.data.ShopInfo;

import pnnh.mctradingpartners.config.TradingConfig;
import pnnh.mctradingpartners.pricing.DenominationLadder;
import pnnh.mctradingpartners.pricing.PaymentPacker;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Mutate in-memory {@link ShopInfo} for BUY listings under currency or item-for-item categories.
 */
public final class ShopListingService {
    /** Fixed category name written into {@code .shop} for LC coin exchange (CN pack compatibility). */
    public static final String CURRENCY_EXCHANGE_NAME = "货币兑换";

    public record ListResult(boolean updatedExisting, MerchantInfo merchant, CategoryInfo category) {
    }

    public static final class ListingException extends Exception {
        public ListingException(String messageKey, Object... args) {
            super(messageKey);
            this.messageKey = messageKey;
            this.args = args;
        }

        public final String messageKey;
        public final Object[] args;
    }

    private ShopListingService() {
    }

    public static Optional<MerchantInfo> findBuyMerchant(ShopInfo shop, Item item) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        for (CategoryInfo category : shop.getCategoryInfos()) {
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

    public static Optional<CategoryInfo> findCategoryByName(ShopInfo shop, String categoryName) {
        if (categoryName == null || categoryName.isBlank()) {
            return Optional.empty();
        }
        for (CategoryInfo category : shop.getCategoryInfos()) {
            if (categoryName.equalsIgnoreCase(category.getName())) {
                return Optional.of(category);
            }
        }
        return Optional.empty();
    }

    /**
     * Resolve the settlement type for Suggest/List: existing category wins; missing → barter default.
     */
    public static CategoryInfo.ShopType resolveTargetShopType(ShopInfo shop, String categoryName) {
        return findCategoryByName(shop, categoryName)
                .map(CategoryInfo::getShopType)
                .orElse(CategoryInfo.ShopType.ITEM_FOR_ITEM);
    }

    public static ListResult listBuy(
            ShopInfo shop,
            ItemStack stack,
            String categoryName,
            String iconItemId,
            int buyVss,
            PaymentPacker.PackedPayment barterOrNull
    ) throws ListingException {
        Item item = stack.getItem();
        String name = categoryName == null || categoryName.isBlank() ? "杂项" : categoryName.trim();
        CategoryInfo.ShopType desiredType = resolveTargetShopType(shop, name);

        Optional<CategoryInfo> existingCat = findCategoryByName(shop, name);
        if (existingCat.isPresent() && existingCat.get().getShopType() != desiredType) {
            // Should not happen if resolveTargetShopType is used; guard anyway.
            throw new ListingException("mctradingpartners.status.category_type_mismatch",
                    name, existingCat.get().getShopType().getSerializedName());
        }

        CategoryInfo category = findOrCreateCategory(shop, name, iconItemId, stack, desiredType);

        Optional<MerchantInfo> existing = findBuyMerchantInCategory(category, item);
        MerchantInfo merchant = existing.orElseGet(() -> {
            MerchantInfo created = new MerchantInfo();
            created.setId(UUID.randomUUID().toString());
            created.setTradeType(MerchantInfo.TradeType.BUY);
            created.setXp(0);
            category.getMerchants().add(created);
            return created;
        });

        merchant.setItemResult(new ItemStack(item, 1));
        merchant.setStock(TradingConfig.DEFAULT_STOCK.get());
        applyPayment(merchant, category.getShopType(), buyVss, barterOrNull);
        return new ListResult(existing.isPresent(), merchant, category);
    }

    public static boolean unlistBuy(ShopInfo shop, Item item) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        boolean removed = false;
        for (CategoryInfo category : shop.getCategoryInfos()) {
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

    public static boolean clearCategory(CategoryInfo category) {
        if (category.getMerchants().isEmpty()) {
            return false;
        }
        category.getMerchants().clear();
        return true;
    }

    /**
     * Switch settlement type only when the category has no merchants.
     */
    public static void setCategoryShopType(CategoryInfo category, CategoryInfo.ShopType shopType)
            throws ListingException {
        int count = category.getMerchants() == null ? 0 : category.getMerchants().size();
        if (!CategoryTypeGuard.canSwitchShopType(count)) {
            throw new ListingException("mctradingpartners.status.cannot_switch_type_nonempty",
                    category.getName(), count);
        }
        category.setShopType(shopType);
    }

    public static List<String> categoryNames(ShopInfo shop) {
        List<String> names = new ArrayList<>();
        for (CategoryInfo category : shop.getCategoryInfos()) {
            names.add(category.getName());
        }
        return names;
    }

    /**
     * Ensure the LC exchange category exists; seed ladder when empty.
     */
    public static CategoryInfo ensureCurrencyExchangeCategory(ShopInfo shop) {
        Optional<CategoryInfo> existing = findCategoryByName(shop, CURRENCY_EXCHANGE_NAME);
        CategoryInfo category;
        if (existing.isPresent()) {
            category = existing.get();
            if (category.getShopType() != CategoryInfo.ShopType.ITEM_FOR_ITEM
                    && category.getMerchants().isEmpty()) {
                category.setShopType(CategoryInfo.ShopType.ITEM_FOR_ITEM);
            }
        } else {
            category = new CategoryInfo();
            category.setId(UUID.randomUUID().toString());
            category.setName(CURRENCY_EXCHANGE_NAME);
            category.setShopType(CategoryInfo.ShopType.ITEM_FOR_ITEM);
            category.setIconType(CategoryInfo.IconType.ITEM);
            category.setIconItem(stackOf(DenominationLadder.COPPER, 1));
            shop.getCategoryInfos().add(category);
        }
        if (category.getMerchants().isEmpty()) {
            seedExchangeLadder(category);
        }
        return category;
    }

    public static String formatPaymentSummary(MerchantInfo merchant, CategoryInfo.ShopType shopType) {
        if (shopType == CategoryInfo.ShopType.CURRENCY) {
            return "VSS " + (long) merchant.getMoney();
        }
        StringBuilder sb = new StringBuilder();
        appendStackShort(sb, merchant.getItemA());
        ItemStack b = merchant.getItemB();
        if (b != null && !b.isEmpty()) {
            if (!sb.isEmpty()) {
                sb.append(" + ");
            }
            appendStackShort(sb, b);
        }
        if (merchant.getMoney() > 0) {
            if (!sb.isEmpty()) {
                sb.append(" + ");
            }
            sb.append("VSS ").append((long) merchant.getMoney());
        }
        return sb.isEmpty() ? "-" : sb.toString();
    }

    private static void appendStackShort(StringBuilder sb, ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        int colon = id.indexOf(':');
        sb.append(colon >= 0 ? id.substring(colon + 1) : id)
                .append('×')
                .append(stack.getCount());
    }

    private static void applyPayment(
            MerchantInfo merchant,
            CategoryInfo.ShopType shopType,
            int buyVss,
            PaymentPacker.PackedPayment barterOrNull
    ) throws ListingException {
        if (shopType == CategoryInfo.ShopType.CURRENCY) {
            if (buyVss <= 0) {
                throw new ListingException("mctradingpartners.status.invalid_price");
            }
            merchant.setMoney(buyVss);
            merchant.setItemA(ItemStack.EMPTY);
            merchant.setItemB(ItemStack.EMPTY);
            return;
        }

        PaymentPacker.PackedPayment packed = barterOrNull != null
                ? barterOrNull
                : PaymentPacker.packBarter(buyVss);
        if (packed.tiers().isEmpty()) {
            throw new ListingException("mctradingpartners.status.barter_empty");
        }
        merchant.setMoney(0);
        merchant.setItemA(stackOf(packed.tiers().get(0).itemId(), packed.tiers().get(0).count()));
        if (packed.tiers().size() >= 2) {
            merchant.setItemB(stackOf(packed.tiers().get(1).itemId(), packed.tiers().get(1).count()));
        } else {
            merchant.setItemB(ItemStack.EMPTY);
        }
    }

    private static Optional<MerchantInfo> findBuyMerchantInCategory(CategoryInfo category, Item item) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        for (MerchantInfo merchant : category.getMerchants()) {
            if (merchant.getTradeType() != MerchantInfo.TradeType.BUY) {
                continue;
            }
            ItemStack result = merchant.getItemResult();
            if (!result.isEmpty() && BuiltInRegistries.ITEM.getKey(result.getItem()).equals(id)) {
                return Optional.of(merchant);
            }
        }
        return Optional.empty();
    }

    private static CategoryInfo findOrCreateCategory(
            ShopInfo shop,
            String categoryName,
            String iconItemId,
            ItemStack fallbackIcon,
            CategoryInfo.ShopType shopType
    ) throws ListingException {
        Optional<CategoryInfo> existing = findCategoryByName(shop, categoryName);
        if (existing.isPresent()) {
            CategoryInfo category = existing.get();
            if (category.getShopType() != shopType) {
                throw new ListingException(
                        "mctradingpartners.status.category_type_mismatch",
                        categoryName,
                        category.getShopType().getSerializedName(),
                        shopType.getSerializedName());
            }
            return category;
        }
        CategoryInfo created = new CategoryInfo();
        created.setId(UUID.randomUUID().toString());
        created.setName(categoryName);
        created.setShopType(shopType);
        created.setIconType(CategoryInfo.IconType.ITEM);
        created.setIconItem(resolveIcon(iconItemId, fallbackIcon));
        shop.getCategoryInfos().add(created);
        return created;
    }

    private static void seedExchangeLadder(CategoryInfo category) {
        record Pair(String payId, int payCount, String resultId, int resultCount) {
        }
        List<Pair> pairs = List.of(
                new Pair(DenominationLadder.COPPER, 10, DenominationLadder.IRON, 1),
                new Pair(DenominationLadder.IRON, 10, DenominationLadder.GOLD, 1),
                new Pair(DenominationLadder.GOLD, 10, DenominationLadder.EMERALD, 1),
                new Pair(DenominationLadder.EMERALD, 10, DenominationLadder.DIAMOND, 1),
                new Pair(DenominationLadder.DIAMOND, 10, DenominationLadder.NETHERITE, 1),
                new Pair("minecraft:emerald", 1, DenominationLadder.EMERALD, 1)
        );
        for (Pair pair : pairs) {
            // Buy higher coin for lower×N; buy lower (count 1) for higher×M — matches MCShopEditor.
            category.getMerchants().add(exchangeBuy(pair.resultId, pair.resultCount, pair.payId, pair.payCount));
            category.getMerchants().add(exchangeBuy(pair.payId, 1, pair.resultId, pair.resultCount));
        }
    }

    private static MerchantInfo exchangeBuy(String resultId, int resultCount, String payId, int payCount) {
        MerchantInfo merchant = new MerchantInfo();
        merchant.setId(UUID.randomUUID().toString());
        merchant.setTradeType(MerchantInfo.TradeType.BUY);
        merchant.setMoney(0);
        merchant.setStock(-1);
        merchant.setXp(0);
        merchant.setItemResult(stackOf(resultId, resultCount));
        merchant.setItemA(stackOf(payId, payCount));
        merchant.setItemB(ItemStack.EMPTY);
        return merchant;
    }

    private static ItemStack resolveIcon(String iconItemId, ItemStack fallback) {
        if (iconItemId != null && !iconItemId.isBlank()) {
            ItemStack icon = stackOf(iconItemId, 1);
            if (!icon.isEmpty()) {
                return icon;
            }
        }
        return fallback.copyWithCount(1);
    }

    private static ItemStack stackOf(String itemId, int count) {
        ResourceLocation id = ResourceLocation.tryParse(itemId);
        if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) {
            return ItemStack.EMPTY;
        }
        return new ItemStack(BuiltInRegistries.ITEM.get(id), Math.max(1, count));
    }
}

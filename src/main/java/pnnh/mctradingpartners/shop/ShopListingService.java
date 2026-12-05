package pnnh.mctradingpartners.shop;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import pnnh.mctradingpartners.config.TradingConfig;
import pnnh.mctradingpartners.pricing.PaymentPacker;
import pnnh.mctradingpartners.shop.model.PayStack;
import pnnh.mctradingpartners.shop.model.ShopCategory;
import pnnh.mctradingpartners.shop.model.ShopOffer;
import pnnh.mctradingpartners.shop.model.SystemShop;
import pnnh.mctradingpartners.shop.model.TradeSide;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Mutate in-memory {@link SystemShop} for sell / buyback LC offers.
 */
public final class ShopListingService {
    public record ListResult(boolean updatedExisting, ShopOffer offer, ShopCategory category) {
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

    public static Optional<ShopOffer> findOffer(SystemShop shop, Item item, TradeSide side) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        String itemId = id.toString();
        for (ShopCategory category : shop.categories()) {
            for (ShopOffer offer : category.offers()) {
                if (offer.side() == side && ListingOfferKey.equalsIgnoreCaseId(offer.itemId(), itemId)) {
                    return Optional.of(offer);
                }
            }
        }
        return Optional.empty();
    }

    public static Optional<ShopCategory> findCategoryByName(SystemShop shop, String categoryName) {
        if (categoryName == null || categoryName.isBlank()) {
            return Optional.empty();
        }
        for (ShopCategory category : shop.categories()) {
            if (categoryName.equalsIgnoreCase(category.name())) {
                return Optional.of(category);
            }
        }
        return Optional.empty();
    }

    public static ListResult listSell(
            SystemShop shop,
            ItemStack stack,
            String categoryName,
            String iconItemId,
            int priceUnits,
            PaymentPacker.PackedPayment packedOrNull
    ) throws ListingException {
        return listOffer(shop, stack, categoryName, iconItemId, priceUnits, packedOrNull, TradeSide.SELL_TO_PLAYER);
    }

    public static ListResult listBuyback(
            SystemShop shop,
            ItemStack stack,
            String categoryName,
            String iconItemId,
            int priceUnits,
            PaymentPacker.PackedPayment packedOrNull
    ) throws ListingException {
        return listOffer(shop, stack, categoryName, iconItemId, priceUnits, packedOrNull, TradeSide.BUYBACK);
    }

    /** @deprecated use {@link #listSell} */
    @Deprecated
    public static ListResult listBuy(
            SystemShop shop,
            ItemStack stack,
            String categoryName,
            String iconItemId,
            int priceUnits,
            PaymentPacker.PackedPayment packedOrNull
    ) throws ListingException {
        return listSell(shop, stack, categoryName, iconItemId, priceUnits, packedOrNull);
    }

    /** @deprecated use {@link #listBuyback} */
    @Deprecated
    public static ListResult listSellLegacyName(
            SystemShop shop,
            ItemStack stack,
            String categoryName,
            String iconItemId,
            int priceUnits,
            PaymentPacker.PackedPayment packedOrNull
    ) throws ListingException {
        return listBuyback(shop, stack, categoryName, iconItemId, priceUnits, packedOrNull);
    }

    private static ListResult listOffer(
            SystemShop shop,
            ItemStack stack,
            String categoryName,
            String iconItemId,
            int priceUnits,
            PaymentPacker.PackedPayment packedOrNull,
            TradeSide side
    ) throws ListingException {
        Item item = stack.getItem();
        String name = categoryName == null || categoryName.isBlank() ? "杂项" : categoryName.trim();
        ShopCategory category = findOrCreateCategory(shop, name, iconItemId, stack);

        Optional<ShopOffer> existing = findOfferInCategory(category, item, side);
        ShopOffer offer = existing.orElseGet(() -> {
            ShopOffer created = new ShopOffer();
            created.setId(UUID.randomUUID().toString());
            created.setSide(side);
            category.offers().add(created);
            return created;
        });

        offer.setItemId(BuiltInRegistries.ITEM.getKey(item).toString());
        offer.setCount(1);
        offer.setStock(TradingConfig.DEFAULT_STOCK.get());
        offer.setPriceUnits(priceUnits);
        applyPayment(offer, priceUnits, packedOrNull);
        return new ListResult(existing.isPresent(), offer, category);
    }

    public static boolean removeByOfferId(SystemShop shop, String offerId) {
        if (offerId == null || offerId.isBlank()) {
            return false;
        }
        boolean removed = false;
        for (ShopCategory category : shop.categories()) {
            removed |= category.offers().removeIf(o -> offerId.equals(o.id()));
        }
        return removed;
    }

    /** Alias used by browse UI. */
    public static boolean removeByMerchantId(SystemShop shop, String offerId) {
        return removeByOfferId(shop, offerId);
    }

    public static boolean clearCategory(ShopCategory category) {
        if (category.offers().isEmpty()) {
            return false;
        }
        category.offers().clear();
        return true;
    }

    public static List<String> categoryNames(SystemShop shop) {
        List<String> names = new ArrayList<>();
        for (ShopCategory category : shop.categories()) {
            names.add(category.name());
        }
        return names;
    }

    public static String formatPaymentSummary(ShopOffer offer) {
        if (offer.pay().isEmpty()) {
            return offer.priceUnits() > 0 ? "units " + offer.priceUnits() : "-";
        }
        StringBuilder sb = new StringBuilder();
        for (PayStack stack : offer.pay()) {
            if (!sb.isEmpty()) {
                sb.append(" + ");
            }
            String id = stack.itemId();
            int colon = id.indexOf(':');
            sb.append(colon >= 0 ? id.substring(colon + 1) : id).append('×').append(stack.count());
        }
        return sb.toString();
    }

    private static void applyPayment(
            ShopOffer offer,
            int priceUnits,
            PaymentPacker.PackedPayment packedOrNull
    ) throws ListingException {
        PaymentPacker.PackedPayment packed = packedOrNull != null
                ? packedOrNull
                : PaymentPacker.packVss(priceUnits);
        if (packed.tiers().isEmpty()) {
            throw new ListingException("mctradingpartners.status.barter_empty");
        }
        List<PayStack> pay = new ArrayList<>();
        for (PaymentPacker.Tier tier : packed.tiers()) {
            pay.add(new PayStack(tier.itemId(), tier.count()));
        }
        offer.setPay(pay);
        offer.setPriceUnits(priceUnits);
    }

    private static Optional<ShopOffer> findOfferInCategory(ShopCategory category, Item item, TradeSide side) {
        String itemId = BuiltInRegistries.ITEM.getKey(item).toString();
        for (ShopOffer offer : category.offers()) {
            if (offer.side() == side && ListingOfferKey.equalsIgnoreCaseId(offer.itemId(), itemId)) {
                return Optional.of(offer);
            }
        }
        return Optional.empty();
    }

    private static ShopCategory findOrCreateCategory(
            SystemShop shop,
            String categoryName,
            String iconItemId,
            ItemStack fallbackIcon
    ) {
        Optional<ShopCategory> existing = findCategoryByName(shop, categoryName);
        if (existing.isPresent()) {
            return existing.get();
        }
        ShopCategory created = new ShopCategory();
        created.setId(UUID.randomUUID().toString());
        created.setName(categoryName);
        String icon = iconItemId;
        if (icon == null || icon.isBlank()) {
            icon = BuiltInRegistries.ITEM.getKey(fallbackIcon.getItem()).toString();
        }
        created.setIconItemId(icon);
        shop.categories().add(created);
        return created;
    }
}

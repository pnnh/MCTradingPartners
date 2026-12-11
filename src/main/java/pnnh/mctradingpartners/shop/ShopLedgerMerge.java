package pnnh.mctradingpartners.shop;

import pnnh.mctradingpartners.shop.model.ShopCategory;
import pnnh.mctradingpartners.shop.model.ShopOffer;
import pnnh.mctradingpartners.shop.model.SystemShop;

/**
 * Apply an editor document onto the live ledger without trusting client copies of money.
 */
public final class ShopLedgerMerge {
    private ShopLedgerMerge() {
    }

    public static SystemShop merge(SystemShop current, SystemShop incoming) {
        SystemShop merged = new SystemShop();
        merged.setSchemaVersion(SystemShop.LEDGER_VERSION);
        merged.setId(incoming.id().isBlank() ? current.id() : incoming.id());
        merged.setDisplayName(incoming.displayName());
        merged.setCashierCopper(current.cashierCopper());
        merged.setCashierCapCopper(incoming.cashierCapCopper());
        merged.setRestockDay(current.restockDay());
        for (ShopCategory category : incoming.categories()) {
            ShopCategory copy = new ShopCategory();
            copy.setId(category.id());
            copy.setName(category.name());
            copy.setIconItemId(category.iconItemId());
            for (ShopOffer offer : category.offers()) {
                copy.offers().add(copyOffer(offer));
            }
            merged.categories().add(copy);
        }
        return merged;
    }

    private static ShopOffer copyOffer(ShopOffer offer) {
        ShopOffer copy = new ShopOffer();
        copy.setId(offer.id());
        copy.setSide(offer.side());
        copy.setItemId(offer.itemId());
        copy.setCount(offer.count());
        copy.setPriceUnits(offer.priceUnits());
        copy.setPay(offer.pay());
        copy.setStock(offer.stock());
        copy.setQuota(offer.quota());
        copy.setSupply(offer.supply());
        copy.setQuotaMode(offer.quotaMode());
        copy.setStockCap(offer.stockCap());
        copy.setQuotaCap(offer.quotaCap());
        copy.setRestockPerDay(offer.restockPerDay());
        return copy;
    }
}

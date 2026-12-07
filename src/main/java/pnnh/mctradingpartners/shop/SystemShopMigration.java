package pnnh.mctradingpartners.shop;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import pnnh.mctradingpartners.shop.model.ShopCategory;
import pnnh.mctradingpartners.shop.model.ShopOffer;
import pnnh.mctradingpartners.shop.model.SupplyMode;
import pnnh.mctradingpartners.shop.model.SystemShop;
import pnnh.mctradingpartners.shop.model.TradeSide;

/**
 * One-shot cleanup of system shops that still carry physical stacks or a received list.
 * Copies the original file to {@code *.tshop.back} before rewriting. Does not touch personal shops.
 */
public final class SystemShopMigration {
    private SystemShopMigration() {
    }

    public static boolean needs(SystemShop shop) {
        if (shop == null) {
            return false;
        }
        if (!shop.received().isEmpty()) {
            return true;
        }
        for (ShopCategory category : shop.categories()) {
            for (ShopOffer offer : category.offers()) {
                if (offer.side() == TradeSide.SELL_TO_PLAYER
                        && (offer.supply() == SupplyMode.PHYSICAL || !offer.stacks().isEmpty())) {
                    return true;
                }
                if (offer.side() == TradeSide.BUYBACK && offer.autoList()) {
                    return true;
                }
            }
        }
        return false;
    }

    public static void apply(SystemShop shop) {
        shop.received().clear();
        for (ShopCategory category : shop.categories()) {
            for (ShopOffer offer : category.offers()) {
                if (offer.side() == TradeSide.SELL_TO_PLAYER) {
                    if (offer.supply() == SupplyMode.PHYSICAL) {
                        offer.setSupply(SupplyMode.STATIC);
                    }
                    offer.stacks().clear();
                } else if (offer.side() == TradeSide.BUYBACK) {
                    offer.setAutoList(false);
                }
            }
        }
    }

    public static Path backupPath(Path tshopFile) {
        return tshopFile.resolveSibling(tshopFile.getFileName().toString() + ".back");
    }

    /**
     * @return true when {@code shop} was rewritten and the caller must save it
     */
    public static boolean backupAndApply(Path tshopFile, SystemShop shop) throws IOException {
        if (!needs(shop)) {
            return false;
        }
        if (tshopFile != null && Files.isRegularFile(tshopFile)) {
            Path backup = backupPath(tshopFile);
            if (!Files.exists(backup)) {
                Files.copy(tshopFile, backup);
            }
        }
        apply(shop);
        return true;
    }
}

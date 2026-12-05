package pnnh.mctradingpartners.shop;

import com.lowdragmc.lowdraglib2.Platform;
import com.viscriptshop.gui.data.Shop;
import com.viscriptshop.gui.data.ShopInfo;
import com.viscriptshop.gui.util.ShopEditorUploads;

import net.minecraft.nbt.CompoundTag;

/**
 * Upload a local shop model through ViScriptShop's existing C2S pipeline.
 */
public final class ShopUploadHelper {
    private ShopUploadHelper() {
    }

    /**
     * @param shopFileName relative shop id without {@code .shop} suffix (e.g. {@code my_shop})
     * @param shopInfo loaded/edited shop
     * @param reloadAfterUpload whether the server should reload SavedData after write
     */
    public static void upload(String shopFileName, ShopInfo shopInfo, boolean reloadAfterUpload) {
        CompoundTag data = Shop.serializeRuntimeNBT(Platform.getFrozenRegistry(), shopInfo);
        pnnh.mctradingpartners.MCTradingPartners.LOGGER.info(
                "Calling ShopEditorUploads.uploadShopToServer fileName={} reload={} nbtKeys={}",
                shopFileName, reloadAfterUpload, data.getAllKeys());
        ShopEditorUploads.uploadShopToServer(shopFileName, data, reloadAfterUpload);
    }
}

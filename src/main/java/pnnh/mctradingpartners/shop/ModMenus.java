package pnnh.mctradingpartners.shop;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, pnnh.mctradingpartners.MCTradingPartners.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<ShopStockMenu>> STOCK =
            MENUS.register("shop_stock", () -> IMenuTypeExtension.create(ShopStockMenu::fromNetwork));

    private ModMenus() {
    }
}

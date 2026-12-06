package pnnh.mctradingpartners.shop;

import java.util.List;

import io.github.lightman314.lightmanscurrency.api.capability.money.IMoneyHandler;
import io.github.lightman314.lightmanscurrency.api.capability.money.MoneyHandler;
import io.github.lightman314.lightmanscurrency.api.money.MoneyAPI;
import io.github.lightman314.lightmanscurrency.api.money.value.MoneyValue;
import io.github.lightman314.lightmanscurrency.api.money.value.builtin.CoinValue;

import net.minecraft.server.level.ServerPlayer;

/**
 * Equal-value copper through Lightman's Currency.
 * Pays and receives from the equipped wallet (Curios when LC has it) and then the inventory.
 * Bank accounts are not used.
 * {@code extractMoney}/{@code insertMoney} return the unpaid or unstored remainder.
 * The boolean is simulation: {@code true} does not change the player.
 */
public final class LcMoney {
    private LcMoney() {
    }

    public static boolean extract(ServerPlayer player, long copper) {
        if (copper <= 0) {
            return false;
        }
        IMoneyHandler handler = handler(player);
        if (handler == null) {
            return false;
        }
        MoneyValue value = CoinValue.fromNumber("main", copper);
        if (stillOwed(handler.extractMoney(value, true))) {
            return false;
        }
        MoneyValue leftover = handler.extractMoney(value, false);
        if (!stillOwed(leftover)) {
            return true;
        }
        long taken = copper - leftover.getCoreValue();
        if (taken > 0) {
            insertOrDrop(player, taken);
        }
        return false;
    }

    public static void insertOrDrop(ServerPlayer player, long copper) {
        if (copper <= 0) {
            return;
        }
        IMoneyHandler handler = handler(player);
        MoneyValue value = CoinValue.fromNumber("main", copper);
        MoneyValue leftover = handler == null ? value : handler.insertMoney(value, false);
        if (!stillOwed(leftover)) {
            return;
        }
        long rest = leftover.getCoreValue();
        var packed = pnnh.mctradingpartners.pricing.PaymentPacker.packVss((int) Math.min(rest, Integer.MAX_VALUE));
        for (var tier : packed.tiers()) {
            var stack = ShopItems.toStack(
                    new pnnh.mctradingpartners.shop.model.StoredStack(tier.itemId(), tier.count()),
                    player.registryAccess());
            ShopItems.give(player, stack);
        }
    }

    private static IMoneyHandler handler(ServerPlayer player) {
        MoneyAPI api = MoneyAPI.getApi();
        if (api == null) {
            return null;
        }
        IMoneyHandler wallet = api.GetPlayersMoneyHandler(player);
        IMoneyHandler inventory = api.GetContainersMoneyHandler(player.getInventory(), player);
        if (wallet == null) {
            return inventory;
        }
        if (inventory == null) {
            return wallet;
        }
        return MoneyHandler.combine(List.of(wallet, inventory));
    }

    private static boolean stillOwed(MoneyValue value) {
        return value != null && !value.isEmpty() && value.getCoreValue() > 0;
    }
}

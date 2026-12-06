package pnnh.mctradingpartners.shop;

import java.util.List;

import io.github.lightman314.lightmanscurrency.api.capability.money.IMoneyHandler;
import io.github.lightman314.lightmanscurrency.api.capability.money.MoneyHandler;
import io.github.lightman314.lightmanscurrency.api.money.MoneyAPI;
import io.github.lightman314.lightmanscurrency.api.money.value.MoneyValue;
import io.github.lightman314.lightmanscurrency.api.money.value.MoneyView;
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

    /**
     * Copper value in the equipped wallet and inventory. Bank accounts are excluded.
     */
    public static long availableCopper(ServerPlayer player) {
        IMoneyHandler handler = handler(player);
        if (handler == null) {
            return 0L;
        }
        MoneyView view = handler.getStoredMoney();
        if (view == null || view.isEmpty()) {
            return 0L;
        }
        MoneyValue probe = CoinValue.fromNumber("main", 1L);
        if (probe != null && !probe.isEmpty()) {
            MoneyValue main = view.valueOf(probe.getUniqueName());
            if (main != null && !main.isEmpty()) {
                return Math.max(0L, main.getCoreValue());
            }
        }
        long sum = 0L;
        for (MoneyValue value : view.allValues()) {
            if (value != null && !value.isEmpty() && !value.isFree()) {
                sum = safeAdd(sum, value.getCoreValue());
            }
        }
        return sum;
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

    private static long safeAdd(long a, long b) {
        if (b <= 0) {
            return a;
        }
        if (a > Long.MAX_VALUE - b) {
            return Long.MAX_VALUE;
        }
        return a + b;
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

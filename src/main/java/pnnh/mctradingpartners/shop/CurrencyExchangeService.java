package pnnh.mctradingpartners.shop;

import java.util.Map;

import pnnh.mctradingpartners.pricing.PaymentPacker;
import pnnh.mctradingpartners.shop.model.StoredStack;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Equal-value LC coin exchange. Touches only the player's wallet and inventory via {@link LcMoney}.
 * Does not open shop locks, read or write {@code .tshop} files, or use bank accounts.
 */
public final class CurrencyExchangeService {
    public record Result(boolean success, String messageKey) {
        public static Result passed() {
            return new Result(true, "mctradingpartners.status.exchange_ok");
        }

        public static Result fail(String key) {
            return new Result(false, key);
        }
    }

    private CurrencyExchangeService() {
    }

    public static Result exchange(ServerPlayer player, boolean highFirst, Map<String, Long> coins) {
        if (!SurvivalGate.allowed(player)) {
            return Result.fail("mctradingpartners.status.survival_only");
        }
        long available = LcMoney.availableCopper(player);
        CurrencyExchangeRules.Check check = CurrencyExchangeRules.validate(available, highFirst, coins);
        if (!check.ok()) {
            return Result.fail(check.errorKey());
        }
        CurrencyExchangeRules.Target target = CurrencyExchangeRules.resolve(available, highFirst, coins);
        if (target == null) {
            return Result.fail("mctradingpartners.status.exchange_bad_target");
        }
        if (!LcMoney.extract(player, available)) {
            return Result.fail("mctradingpartners.status.cannot_afford");
        }
        try {
            giveCoins(player, target.coins());
            return Result.passed();
        } catch (RuntimeException e) {
            LcMoney.insertOrDrop(player, available);
            return Result.fail("mctradingpartners.status.exchange_failed");
        }
    }

    public static void open(ServerPlayer player) {
        if (!SurvivalGate.allowed(player)) {
            player.sendSystemMessage(Component.translatable("mctradingpartners.status.survival_only"));
            return;
        }
        long copper = LcMoney.availableCopper(player);
        pnnh.mctradingpartners.network.OpenExchangePayload.sendTo(player, copper);
    }

    private static void giveCoins(ServerPlayer player, Map<String, Long> coins) {
        for (Map.Entry<String, Long> entry : coins.entrySet()) {
            long remaining = entry.getValue();
            while (remaining > 0) {
                int chunk = (int) Math.min(remaining, 64);
                var stack = ShopItems.toStack(new StoredStack(entry.getKey(), chunk), player.registryAccess());
                ShopItems.give(player, stack);
                remaining -= chunk;
            }
        }
    }

    /** Display helper: packExact breakdown of available copper. */
    public static java.util.List<PaymentPacker.CoinCount> breakdown(long copper) {
        return PaymentPacker.packExact(copper);
    }
}

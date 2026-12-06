package pnnh.mctradingpartners.shop;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import pnnh.mctradingpartners.pricing.Denomination;
import pnnh.mctradingpartners.pricing.DenominationLadder;
import pnnh.mctradingpartners.pricing.PaymentPacker;

/**
 * Pure validation for currency exchange targets. No shop files, no bank.
 */
public final class CurrencyExchangeRules {
    public record Target(Map<String, Long> coins, long copper) {
    }

    public record Check(boolean ok, String errorKey) {
        public static Check pass() {
            return new Check(true, "");
        }

        public static Check fail(String key) {
            return new Check(false, key);
        }
    }

    private CurrencyExchangeRules() {
    }

    public static Target highFirst(long availableCopper) {
        List<PaymentPacker.CoinCount> packed = PaymentPacker.packExact(availableCopper);
        Map<String, Long> coins = new LinkedHashMap<>();
        for (PaymentPacker.CoinCount coin : packed) {
            if (coin.count() > 0) {
                coins.put(coin.itemId(), coin.count());
            }
        }
        return new Target(Map.copyOf(coins), availableCopper);
    }

    public static Check validate(long availableCopper, boolean highFirst, Map<String, Long> coins) {
        if (availableCopper <= 0) {
            return Check.fail("mctradingpartners.status.exchange_empty");
        }
        if (highFirst) {
            return Check.pass();
        }
        if (coins == null || coins.isEmpty()) {
            return Check.fail("mctradingpartners.status.exchange_bad_target");
        }
        long total = 0L;
        for (Map.Entry<String, Long> entry : coins.entrySet()) {
            Long count = entry.getValue();
            if (count == null || count < 0) {
                return Check.fail("mctradingpartners.status.exchange_bad_target");
            }
            if (count == 0) {
                continue;
            }
            int value = valueOf(entry.getKey());
            if (value <= 0) {
                return Check.fail("mctradingpartners.status.exchange_bad_target");
            }
            long line = count * (long) value;
            if (line < 0 || total > Long.MAX_VALUE - line) {
                return Check.fail("mctradingpartners.status.exchange_bad_target");
            }
            total += line;
        }
        if (total != availableCopper) {
            return Check.fail("mctradingpartners.status.exchange_mismatch");
        }
        return Check.pass();
    }

    public static Target resolve(long availableCopper, boolean highFirst, Map<String, Long> coins) {
        Check check = validate(availableCopper, highFirst, coins);
        if (!check.ok()) {
            return null;
        }
        if (highFirst) {
            return highFirst(availableCopper);
        }
        Map<String, Long> cleaned = new LinkedHashMap<>();
        for (Map.Entry<String, Long> entry : coins.entrySet()) {
            if (entry.getValue() != null && entry.getValue() > 0) {
                cleaned.put(entry.getKey(), entry.getValue());
            }
        }
        return new Target(Map.copyOf(cleaned), availableCopper);
    }

    private static int valueOf(String itemId) {
        for (Denomination denom : DenominationLadder.LC_ITEMS) {
            if (denom.id().equals(itemId)) {
                return denom.valueVss();
            }
        }
        return 0;
    }
}

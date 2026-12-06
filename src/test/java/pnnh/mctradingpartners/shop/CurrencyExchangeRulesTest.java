package pnnh.mctradingpartners.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;

import pnnh.mctradingpartners.pricing.DenominationLadder;

class CurrencyExchangeRulesTest {
    @Test
    void zeroAvailableRejected() {
        CurrencyExchangeRules.Check check = CurrencyExchangeRules.validate(0, true, Map.of());
        assertFalse(check.ok());
        assertEquals("mctradingpartners.status.exchange_empty", check.errorKey());
    }

    @Test
    void highFirstPassesWhenAvailable() {
        assertTrue(CurrencyExchangeRules.validate(152, true, Map.of()).ok());
        CurrencyExchangeRules.Target target = CurrencyExchangeRules.highFirst(152);
        assertEquals(152, target.copper());
        assertEquals(1L, target.coins().get(DenominationLadder.GOLD));
        assertEquals(5L, target.coins().get(DenominationLadder.IRON));
        assertEquals(2L, target.coins().get(DenominationLadder.COPPER));
    }

    @Test
    void explicitMismatchRejected() {
        Map<String, Long> coins = Map.of(DenominationLadder.GOLD, 2L);
        CurrencyExchangeRules.Check check = CurrencyExchangeRules.validate(152, false, coins);
        assertFalse(check.ok());
        assertEquals("mctradingpartners.status.exchange_mismatch", check.errorKey());
    }

    @Test
    void explicitEqualAccepted() {
        Map<String, Long> coins = Map.of(
                DenominationLadder.GOLD, 1L,
                DenominationLadder.IRON, 5L,
                DenominationLadder.COPPER, 2L);
        assertTrue(CurrencyExchangeRules.validate(152, false, coins).ok());
        assertNotNull(CurrencyExchangeRules.resolve(152, false, coins));
    }

    @Test
    void unknownCoinRejected() {
        CurrencyExchangeRules.Check check = CurrencyExchangeRules.validate(
                10, false, Map.of("minecraft:dirt", 10L));
        assertFalse(check.ok());
        assertEquals("mctradingpartners.status.exchange_bad_target", check.errorKey());
    }

    @Test
    void negativeCountRejected() {
        CurrencyExchangeRules.Check check = CurrencyExchangeRules.validate(
                10, false, Map.of(DenominationLadder.COPPER, -1L));
        assertFalse(check.ok());
    }
}

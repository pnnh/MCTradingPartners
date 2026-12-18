package pnnh.mctradingpartners.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.Test;

class SystemShopUxCopyTest {
    private static final String[] KEYS = {
            "mctradingpartners.section.sell",
            "mctradingpartners.section.buyback",
            "mctradingpartners.trade.summary",
            "mctradingpartners.trade.summary_none",
            "mctradingpartners.trade.estimate_none",
            "mctradingpartners.trade.cashier_full",
            "mctradingpartners.trade.cashier_short",
            "mctradingpartners.command.opening_trade",
            "mctradingpartners.command.delete_needs_confirm",
            "mctradingpartners.confirm.delete_shop.title",
            "mctradingpartners.confirm.delete_shop.body",
            "mctradingpartners.status.loaded",
            "mctradingpartners.status.category_cleared"
    };

    @Test
    void bothLanguagesDefineSystemShopUxKeys() throws Exception {
        JsonObject zh = lang("zh_cn.json");
        JsonObject en = lang("en_us.json");
        for (String key : KEYS) {
            assertTrue(zh.has(key), key);
            assertTrue(en.has(key), key);
            assertFalse(zh.get(key).getAsString().isBlank(), key);
            assertFalse(en.get(key).getAsString().isBlank(), key);
        }
        assertEquals("在售", zh.get("mctradingpartners.section.sell").getAsString());
        assertEquals("回收", zh.get("mctradingpartners.section.buyback").getAsString());
        assertEquals("—", zh.get("mctradingpartners.trade.estimate_none").getAsString());
        assertEquals("—", en.get("mctradingpartners.trade.estimate_none").getAsString());
        assertEquals(3, countPlaceholders(zh.get("mctradingpartners.trade.summary").getAsString()));
        assertEquals(3, countPlaceholders(en.get("mctradingpartners.trade.summary").getAsString()));
        assertEquals(3, countPlaceholders(zh.get("mctradingpartners.status.loaded").getAsString()));
        assertEquals(3, countPlaceholders(en.get("mctradingpartners.status.loaded").getAsString()));
        assertFalse(zh.get("mctradingpartners.status.loaded").getAsString().toLowerCase().contains("personal"));
        assertFalse(en.get("mctradingpartners.status.loaded").getAsString().toLowerCase().contains("personal"));
        assertFalse(zh.get("mctradingpartners.confirm.delete_shop.body").getAsString().contains("没有任何商品"));
        assertFalse(en.get("mctradingpartners.confirm.delete_shop.body").getAsString().toLowerCase().contains("no offers"));
    }

    @Test
    void shopScreensDoNotPassSystemScopeLiteral() throws Exception {
        String browse = Files.readString(Path.of(
                "src/main/java/pnnh/mctradingpartners/client/screen/ShopBrowseScreen.java"));
        String trade = Files.readString(Path.of(
                "src/main/java/pnnh/mctradingpartners/client/screen/ShopTradeScreen.java"));
        assertFalse(browse.contains("\"system\""));
        assertFalse(trade.contains("\"system\""));
        assertFalse(browse.contains("[LC]"));
        assertFalse(browse.contains("cycle_supply"));
        assertFalse(browse.contains("ShopOfferFieldPlan"));
        assertFalse(trade.contains("label.unlimited"));
        assertFalse(Files.exists(Path.of(
                "src/main/java/pnnh/mctradingpartners/client/screen/ShopListScreen.java")));
    }

    private static JsonObject lang(String file) throws Exception {
        Path path = Path.of("src/main/resources/assets/mctradingpartners/lang").resolve(file);
        return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
    }

    private static int countPlaceholders(String text) {
        int count = 0;
        int i = 0;
        while (i < text.length()) {
            int found = text.indexOf("%s", i);
            if (found < 0) {
                break;
            }
            count++;
            i = found + 2;
        }
        return count;
    }
}

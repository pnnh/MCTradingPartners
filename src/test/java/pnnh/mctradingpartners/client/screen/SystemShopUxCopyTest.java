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
            "mctradingpartners.mode.unlimited",
            "mctradingpartners.mode.static",
            "mctradingpartners.mode.timed",
            "mctradingpartners.section.sell",
            "mctradingpartners.section.buyback",
            "mctradingpartners.trade.summary",
            "mctradingpartners.trade.summary_none",
            "mctradingpartners.field.stock",
            "mctradingpartners.field.stock_hint",
            "mctradingpartners.field.stock_cap",
            "mctradingpartners.field.stock_cap_hint",
            "mctradingpartners.field.restock",
            "mctradingpartners.field.restock_hint",
            "mctradingpartners.field.quota",
            "mctradingpartners.field.quota_hint",
            "mctradingpartners.field.quota_cap",
            "mctradingpartners.field.quota_cap_hint",
            "mctradingpartners.label.system_shops",
            "mctradingpartners.label.offer_mode",
            "mctradingpartners.label.select_offer_fields",
            "mctradingpartners.status.trade_list_empty",
            "mctradingpartners.status.loaded",
            "mctradingpartners.status.list_loaded"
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
        assertEquals("无限", zh.get("mctradingpartners.mode.unlimited").getAsString());
        assertEquals("固定", zh.get("mctradingpartners.mode.static").getAsString());
        assertEquals("按日补货", zh.get("mctradingpartners.mode.timed").getAsString());
        assertEquals("在售", zh.get("mctradingpartners.section.sell").getAsString());
        assertEquals("回收", zh.get("mctradingpartners.section.buyback").getAsString());
        assertEquals(3, countPlaceholders(zh.get("mctradingpartners.status.loaded").getAsString()));
        assertEquals(1, countPlaceholders(zh.get("mctradingpartners.status.list_loaded").getAsString()));
        assertEquals(3, countPlaceholders(en.get("mctradingpartners.status.loaded").getAsString()));
        assertEquals(1, countPlaceholders(en.get("mctradingpartners.status.list_loaded").getAsString()));
        assertFalse(zh.get("mctradingpartners.status.list_loaded").getAsString().toLowerCase().contains("personal"));
        assertFalse(en.get("mctradingpartners.status.loaded").getAsString().toLowerCase().contains("personal"));
    }

    @Test
    void shopScreensDoNotPassSystemScopeLiteral() throws Exception {
        String browse = Files.readString(Path.of(
                "src/main/java/pnnh/mctradingpartners/client/screen/ShopBrowseScreen.java"));
        String list = Files.readString(Path.of(
                "src/main/java/pnnh/mctradingpartners/client/screen/ShopListScreen.java"));
        assertFalse(browse.contains("\"system\""));
        assertFalse(list.contains("\"system\""));
        assertFalse(list.contains(", \"system\""));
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

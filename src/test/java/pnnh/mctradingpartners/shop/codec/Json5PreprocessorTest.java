package pnnh.mctradingpartners.shop.codec;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class Json5PreprocessorTest {
    @Test
    void stripsLineAndBlockComments() {
        String json5 = """
                {
                  // line comment
                  "a": 1, /* block */
                  "b": "x//keep"
                }
                """;
        String json = Json5Preprocessor.toStrictJson(json5);
        assertTrue(json.contains("\"a\""));
        assertTrue(json.contains("\"b\""));
        assertTrue(json.contains("x//keep"));
        assertTrue(!json.contains("line comment"));
        assertTrue(!json.contains("block"));
    }

    @Test
    void stripsTrailingCommas() {
        String json5 = "{ \"a\": 1, \"arr\": [1, 2,], }";
        String json = Json5Preprocessor.toStrictJson(json5);
        assertEquals("{\"a\":1,\"arr\":[1,2]}", json.replaceAll("\\s+", ""));
    }
}

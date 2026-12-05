package pnnh.mctradingpartners.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class CategorySuggestionsTest {
    @Test
    void truncatesToThirtyAndFlagsMore() {
        List<String> many = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            many.add("cat-" + i);
        }
        CategorySuggestions.Result result = CategorySuggestions.filter(many, "");
        assertEquals(30, result.selectable().size());
        assertTrue(result.hasMore());
    }

    @Test
    void filtersBySubstring() {
        List<String> all = List.of("原木与木板", "矿石", "工具", "杂项");
        CategorySuggestions.Result result = CategorySuggestions.filter(all, "石");
        assertEquals(List.of("矿石"), result.selectable());
        assertFalse(result.hasMore());
    }

    @Test
    void mergeKeepsShopThenRulesOrderWithoutDupes() {
        List<String> merged = CategorySuggestions.mergeCandidates(
                List.of("矿石", "杂项"),
                List.of("工具", "矿石", "食物"));
        assertEquals(List.of("矿石", "杂项", "工具", "食物"), merged);
    }
}

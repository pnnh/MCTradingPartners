package pnnh.mctradingpartners.client.screen;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Pure filter/truncate for the category combo dropdown.
 */
public final class CategorySuggestions {
    public static final int MAX_VISIBLE = 30;

    public record Result(List<String> selectable, boolean hasMore) {
    }

    private CategorySuggestions() {
    }

    public static List<String> mergeCandidates(List<String> shopCategories, List<String> ruleCategories) {
        Set<String> ordered = new LinkedHashSet<>();
        if (shopCategories != null) {
            for (String name : shopCategories) {
                if (name != null && !name.isBlank()) {
                    ordered.add(name.trim());
                }
            }
        }
        if (ruleCategories != null) {
            for (String name : ruleCategories) {
                if (name != null && !name.isBlank()) {
                    ordered.add(name.trim());
                }
            }
        }
        return List.copyOf(ordered);
    }

    public static Result filter(List<String> candidates, String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<String> matched = new ArrayList<>();
        for (String name : candidates) {
            if (name == null || name.isBlank()) {
                continue;
            }
            if (q.isEmpty() || name.toLowerCase(Locale.ROOT).contains(q)) {
                matched.add(name);
            }
        }
        if (matched.size() <= MAX_VISIBLE) {
            return new Result(List.copyOf(matched), false);
        }
        return new Result(List.copyOf(matched.subList(0, MAX_VISIBLE)), true);
    }
}

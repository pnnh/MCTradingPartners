package pnnh.mctradingpartners.pricing;

import java.util.Optional;

import org.complexityanalyzer.api.ComplexityAnalyzerAPI;
import org.complexityanalyzer.data.ItemComplexity;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Thin wrapper over Complexity Analyzer's public API.
 */
public final class ComplexityBridge {
    public record CostResult(boolean ready, boolean valid, double score, String error) {
        public static CostResult notReady() {
            return new CostResult(false, false, -1.0, "Complexity Analyzer is not ready yet");
        }

        public static CostResult unavailable() {
            return new CostResult(false, false, -1.0, "Complexity Analyzer API is unavailable");
        }
    }

    private ComplexityBridge() {
    }

    public static CostResult query(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return new CostResult(true, false, -1.0, "Empty item");
        }
        return query(stack.getItem());
    }

    public static CostResult query(Item item) {
        Optional<ComplexityAnalyzerAPI> apiOpt = ComplexityAnalyzerAPI.getOptional();
        if (apiOpt.isEmpty()) {
            return CostResult.unavailable();
        }
        ComplexityAnalyzerAPI api = apiOpt.get();
        if (!api.isReady()) {
            return CostResult.notReady();
        }
        Optional<ItemComplexity> detailed = api.items().getDetailed(item);
        if (detailed.isPresent()) {
            ItemComplexity complexity = detailed.get();
            if (complexity.isValid()) {
                return new CostResult(true, true, complexity.getComplexity(), null);
            }
            String error = complexity.getErrorMessage();
            return new CostResult(true, false, complexity.getComplexity(),
                    error == null ? "Uncalculable complexity" : error);
        }
        double score = api.items().getComplexity(item);
        if (score >= 0.0 && !Double.isInfinite(score)) {
            return new CostResult(true, true, score, null);
        }
        return new CostResult(true, false, score, "Item not analyzed");
    }
}

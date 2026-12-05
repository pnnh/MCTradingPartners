package pnnh.mctradingpartners.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class TradingConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue SCORE_TO_VSS_SCALE;
    public static final ModConfigSpec.DoubleValue MIN_VSS;
    public static final ModConfigSpec.DoubleValue SELL_FEE;
    public static final ModConfigSpec.IntValue DEFAULT_STOCK;
    public static final ModConfigSpec.IntValue SEARCH_LIMIT;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("pricing");
        SCORE_TO_VSS_SCALE = builder
                .comment("buy_vss = max(min_vss, floor(ca_score * scale)); scale is clamped to >= 1")
                .defineInRange("score_to_vss_scale", 10.0, 1.0, 1_000_000.0);
        MIN_VSS = builder
                .comment("Minimum buy_vss when CA score is positive")
                .defineInRange("min_vss", 1.0, 0.0, 1_000_000.0);
        SELL_FEE = builder
                .comment("Buyback sell_vss = floor(buy_vss * (1 - sell_fee)); 0.20 = 80% of sell price")
                .defineInRange("sell_fee", 0.20, 0.0, 1.0);
        builder.pop();

        builder.push("listing");
        DEFAULT_STOCK = builder
                .comment("Stock written for new currency buy merchants (-1 = infinite)")
                .defineInRange("default_stock", 99999, -1, Integer.MAX_VALUE);
        SEARCH_LIMIT = builder
                .comment("Max items returned by JEI-style search")
                .defineInRange("search_limit", 64, 1, 512);
        builder.pop();

        SPEC = builder.build();
    }

    private TradingConfig() {
    }
}

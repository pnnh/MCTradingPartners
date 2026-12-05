package pnnh.mctradingpartners.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class TradingConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue SCORE_TO_PRICE_SCALE;
    public static final ModConfigSpec.DoubleValue MIN_PRICE_UNITS;
    public static final ModConfigSpec.DoubleValue SELL_FEE;
    public static final ModConfigSpec.IntValue DEFAULT_STOCK;
    public static final ModConfigSpec.IntValue SEARCH_LIMIT;
    /**
     * Permission level for system shops, managing others' personal shops, and reloadshops.
     * Personal self-edit does not require this level.
     */
    public static final ModConfigSpec.IntValue MANAGE_PERMISSION_LEVEL;

    /** @deprecated use {@link #MANAGE_PERMISSION_LEVEL} */
    @Deprecated
    public static final ModConfigSpec.IntValue UPLOAD_PERMISSION_LEVEL;

    /** @deprecated use {@link #SCORE_TO_PRICE_SCALE} */
    @Deprecated
    public static final ModConfigSpec.DoubleValue SCORE_TO_VSS_SCALE;
    /** @deprecated use {@link #MIN_PRICE_UNITS} */
    @Deprecated
    public static final ModConfigSpec.DoubleValue MIN_VSS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("pricing");
        SCORE_TO_PRICE_SCALE = builder
                .comment("priceUnits = max(min, floor(ca_score * scale)); copper-based units; scale clamped >= 1")
                .defineInRange("score_to_price_scale", 10.0, 1.0, 1_000_000.0);
        SCORE_TO_VSS_SCALE = SCORE_TO_PRICE_SCALE;
        MIN_PRICE_UNITS = builder
                .comment("Minimum priceUnits when CA score is positive")
                .defineInRange("min_price_units", 1.0, 0.0, 1_000_000.0);
        MIN_VSS = MIN_PRICE_UNITS;
        SELL_FEE = builder
                .comment("Buyback units = floor(sell_units * (1 - sell_fee)); 0.20 = 80% of sell price")
                .defineInRange("sell_fee", 0.20, 0.0, 1.0);
        builder.pop();

        builder.push("listing");
        DEFAULT_STOCK = builder
                .comment("Stock written for new offers (-1 = infinite)")
                .defineInRange("default_stock", 99999, -1, Integer.MAX_VALUE);
        SEARCH_LIMIT = builder
                .comment("Max items returned by JEI-style search")
                .defineInRange("search_limit", 64, 1, 512);
        builder.pop();

        builder.push("shops");
        MANAGE_PERMISSION_LEVEL = builder
                .comment("Permission level for system shops, editing others' personal shops, reloadshops (default 2). "
                        + "Own personal shops need no special permission. "
                        + "Authoritative files live under <gamedir>/mcstorage/mctradingpartners/")
                .defineInRange("manage_permission_level", 2, 0, 4);
        UPLOAD_PERMISSION_LEVEL = MANAGE_PERMISSION_LEVEL;
        builder.pop();

        SPEC = builder.build();
    }

    private TradingConfig() {
    }
}

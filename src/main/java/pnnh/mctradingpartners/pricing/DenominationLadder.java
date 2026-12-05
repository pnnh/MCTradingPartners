package pnnh.mctradingpartners.pricing;

import java.util.List;

/**
 * Reference ladder aligned with MCShopEditor {@code default_pricing.toml}.
 */
public final class DenominationLadder {
    public static final String VSS_GOLD = "vss_gold";
    public static final String COPPER = "lightmanscurrency:coin_copper";
    public static final String IRON = "lightmanscurrency:coin_iron";
    public static final String GOLD = "lightmanscurrency:coin_gold";
    public static final String EMERALD = "lightmanscurrency:coin_emerald";
    public static final String DIAMOND = "lightmanscurrency:coin_diamond";
    public static final String NETHERITE = "lightmanscurrency:coin_netherite";

    /** Full ladder including virtual VSS gold (value 1). */
    public static final List<Denomination> ALL = List.of(
            new Denomination(VSS_GOLD, Denomination.Kind.VIRTUAL, 1),
            new Denomination(COPPER, Denomination.Kind.ITEM, 10),
            new Denomination(IRON, Denomination.Kind.ITEM, 100),
            new Denomination(GOLD, Denomination.Kind.ITEM, 1_000),
            new Denomination(EMERALD, Denomination.Kind.ITEM, 10_000),
            new Denomination(DIAMOND, Denomination.Kind.ITEM, 100_000),
            new Denomination(NETHERITE, Denomination.Kind.ITEM, 1_000_000)
    );

    /** Lightman's Currency physical coins only (six tiers). */
    public static final List<Denomination> LC_ITEMS = ALL.stream()
            .filter(Denomination::isItem)
            .toList();

    private DenominationLadder() {
    }
}

package pnnh.mctradingpartners.pricing;

import java.util.List;

/**
 * Copper is the unit of value. One copper coin is 1.
 */
public final class DenominationLadder {
    public static final String COPPER = "lightmanscurrency:coin_copper";
    public static final String IRON = "lightmanscurrency:coin_iron";
    public static final String GOLD = "lightmanscurrency:coin_gold";
    public static final String EMERALD = "lightmanscurrency:coin_emerald";
    public static final String DIAMOND = "lightmanscurrency:coin_diamond";
    public static final String NETHERITE = "lightmanscurrency:coin_netherite";

    public static final List<Denomination> LC_ITEMS = List.of(
            new Denomination(COPPER, Denomination.Kind.ITEM, 1),
            new Denomination(IRON, Denomination.Kind.ITEM, 10),
            new Denomination(GOLD, Denomination.Kind.ITEM, 100),
            new Denomination(EMERALD, Denomination.Kind.ITEM, 1_000),
            new Denomination(DIAMOND, Denomination.Kind.ITEM, 10_000),
            new Denomination(NETHERITE, Denomination.Kind.ITEM, 100_000)
    );

    /** @deprecated use {@link #LC_ITEMS} */
    @Deprecated
    public static final List<Denomination> ALL = LC_ITEMS;

    private DenominationLadder() {
    }
}

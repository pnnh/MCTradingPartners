package pnnh.mctradingpartners.pricing;

/**
 * One rung on the VSS/LC payment ladder. Values are expressed in VSS gold units.
 */
public record Denomination(String id, Kind kind, int valueVss) {
    public enum Kind {
        VIRTUAL,
        ITEM
    }

    public boolean isItem() {
        return kind == Kind.ITEM;
    }
}

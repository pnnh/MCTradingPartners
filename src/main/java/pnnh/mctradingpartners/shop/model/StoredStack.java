package pnnh.mctradingpartners.shop.model;

/**
 * A real item pile stored in a shop file. {@code components} is optional SNBT of data components.
 */
public record StoredStack(String itemId, int count, String components) {
    public StoredStack {
        itemId = itemId == null ? "" : itemId.trim();
        count = Math.max(0, count);
        components = components == null ? "" : components;
    }

    public StoredStack(String itemId, int count) {
        this(itemId, count, "");
    }
}

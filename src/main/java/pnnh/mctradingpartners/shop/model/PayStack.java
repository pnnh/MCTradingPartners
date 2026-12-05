package pnnh.mctradingpartners.shop.model;

/**
 * One LC payment stack in an offer (item id + count).
 */
public record PayStack(String itemId, int count) {
    public PayStack {
        itemId = itemId == null ? "" : itemId.trim();
        count = Math.max(1, count);
    }
}

package pnnh.mctradingpartners.shop.model;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * One sell or buyback listing.
 */
public final class ShopOffer {
    private String id = UUID.randomUUID().toString();
    private TradeSide side = TradeSide.SELL_TO_PLAYER;
    private String itemId = "";
    private int count = 1;
    private int priceUnits;
    private final List<PayStack> pay = new ArrayList<>();
    private final List<StoredStack> stacks = new ArrayList<>();
    private int stock = -1;
    private int quota;
    private boolean autoList;

    public String id() {
        return id;
    }

    public void setId(String id) {
        this.id = id == null || id.isBlank() ? UUID.randomUUID().toString() : id;
    }

    public TradeSide side() {
        return side;
    }

    public void setSide(TradeSide side) {
        this.side = side == null ? TradeSide.SELL_TO_PLAYER : side;
    }

    public String itemId() {
        return itemId;
    }

    public void setItemId(String itemId) {
        this.itemId = itemId == null ? "" : itemId.trim();
    }

    public int count() {
        return count;
    }

    public void setCount(int count) {
        this.count = Math.max(1, count);
    }

    public int priceUnits() {
        return priceUnits;
    }

    public void setPriceUnits(int priceUnits) {
        this.priceUnits = Math.max(0, priceUnits);
    }

    public List<PayStack> pay() {
        return pay;
    }

    public void setPay(List<PayStack> stacks) {
        pay.clear();
        if (stacks != null) {
            pay.addAll(stacks);
        }
    }

    public int stock() {
        return stock;
    }

    public void setStock(int stock) {
        this.stock = stock;
    }

    public List<StoredStack> stacks() {
        return stacks;
    }

    public void setStacks(List<StoredStack> next) {
        stacks.clear();
        if (next != null) {
            stacks.addAll(next);
        }
    }

    public int physicalCount() {
        int total = 0;
        for (StoredStack stack : stacks) {
            total += stack.count();
        }
        return total;
    }

    public int quota() {
        return quota;
    }

    public void setQuota(int quota) {
        this.quota = Math.max(0, Math.min(640, quota));
    }

    public boolean autoList() {
        return autoList;
    }

    public void setAutoList(boolean autoList) {
        this.autoList = autoList;
    }
}

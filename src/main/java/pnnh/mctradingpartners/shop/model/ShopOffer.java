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
    private int stock = -1;
    private int quota;
    private SupplyMode supply = SupplyMode.STATIC;
    private QuotaMode quotaMode = QuotaMode.STATIC;
    private int stockCap;
    private int quotaCap;
    private int restockPerDay;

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

    public void setPay(List<PayStack> payStacks) {
        pay.clear();
        if (payStacks != null) {
            pay.addAll(payStacks);
        }
    }

    public int stock() {
        return stock;
    }

    public void setStock(int stock) {
        this.stock = stock;
    }

    public int quota() {
        return quota;
    }

    public void setQuota(int quota) {
        this.quota = Math.max(0, quota);
    }

    public SupplyMode supply() {
        return supply;
    }

    public void setSupply(SupplyMode supply) {
        this.supply = supply == null ? SupplyMode.STATIC : supply;
    }

    public QuotaMode quotaMode() {
        return quotaMode;
    }

    public void setQuotaMode(QuotaMode quotaMode) {
        this.quotaMode = quotaMode == null ? QuotaMode.STATIC : quotaMode;
    }

    public int stockCap() {
        return stockCap;
    }

    public void setStockCap(int stockCap) {
        this.stockCap = Math.max(0, stockCap);
    }

    public int quotaCap() {
        return quotaCap;
    }

    public void setQuotaCap(int quotaCap) {
        this.quotaCap = Math.max(0, quotaCap);
    }

    public int restockPerDay() {
        return restockPerDay;
    }

    public void setRestockPerDay(int restockPerDay) {
        this.restockPerDay = Math.max(0, restockPerDay);
    }

    /** Sellable count for UI and checks. Unlimited is {@link Integer#MAX_VALUE}. */
    public int availableSellCount() {
        return switch (supply) {
            case UNLIMITED -> Integer.MAX_VALUE;
            case STATIC, TIMED -> Math.max(0, stock);
        };
    }

    /** Buyback slots. Unlimited is {@link Integer#MAX_VALUE} and does not decrement. */
    public int availableBuyCount() {
        if (quotaMode == QuotaMode.UNLIMITED) {
            return Integer.MAX_VALUE;
        }
        return Math.max(0, quota);
    }
}

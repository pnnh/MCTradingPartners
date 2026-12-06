package pnnh.mctradingpartners.shop.model;

import java.util.ArrayList;
import java.util.List;

/**
 * System shop document (not player-owned).
 */
public final class SystemShop {
    public static final int SCHEMA_VERSION = 1;
    public static final int LEDGER_VERSION = 2;

    private int schemaVersion = SCHEMA_VERSION;
    private String id = "";
    private String displayName = "";
    /** Hard ceiling: 5120 netherite coins at 100_000 copper each. */
    public static final long SYSTEM_CASHIER_HARD_CAP = 5120L * 100_000L;

    private long cashierCopper;
    private long cashierCapCopper = SYSTEM_CASHIER_HARD_CAP;
    private long restockDay;
    private final List<StoredStack> received = new ArrayList<>();
    private final List<ShopCategory> categories = new ArrayList<>();

    public int schemaVersion() {
        return schemaVersion;
    }

    public void setSchemaVersion(int schemaVersion) {
        this.schemaVersion = schemaVersion;
    }

    public String id() {
        return id;
    }

    public void setId(String id) {
        this.id = id == null ? "" : id.trim().replace('\\', '/');
    }

    public String displayName() {
        return displayName == null || displayName.isBlank() ? id : displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName == null ? "" : displayName.trim();
    }

    public List<ShopCategory> categories() {
        return categories;
    }

    public long cashierCopper() {
        return cashierCopper;
    }

    public void setCashierCopper(long cashierCopper) {
        this.cashierCopper = Math.max(0L, cashierCopper);
    }

    public long cashierCapCopper() {
        return cashierCapCopper;
    }

    public void setCashierCapCopper(long cashierCapCopper) {
        if (cashierCapCopper < 1L) {
            this.cashierCapCopper = SYSTEM_CASHIER_HARD_CAP;
            return;
        }
        this.cashierCapCopper = Math.min(SYSTEM_CASHIER_HARD_CAP, cashierCapCopper);
    }

    public long restockDay() {
        return restockDay;
    }

    public void setRestockDay(long restockDay) {
        this.restockDay = Math.max(0L, restockDay);
    }

    public List<StoredStack> received() {
        return received;
    }

    public int receivedCount(String itemId) {
        int total = 0;
        for (StoredStack stack : received) {
            if (stack.itemId().equals(itemId)) {
                total += stack.count();
            }
        }
        return total;
    }
}

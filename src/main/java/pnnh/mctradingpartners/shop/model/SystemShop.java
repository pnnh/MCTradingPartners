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
    private long cashierCopper;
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

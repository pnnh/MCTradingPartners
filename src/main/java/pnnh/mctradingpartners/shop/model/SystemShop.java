package pnnh.mctradingpartners.shop.model;

import java.util.ArrayList;
import java.util.List;

/**
 * System shop document (not player-owned).
 */
public final class SystemShop {
    public static final int SCHEMA_VERSION = 1;

    private int schemaVersion = SCHEMA_VERSION;
    private String id = "";
    private String displayName = "";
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
}

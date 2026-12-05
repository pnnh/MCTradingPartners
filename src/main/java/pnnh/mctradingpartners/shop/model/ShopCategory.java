package pnnh.mctradingpartners.shop.model;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Category of system-shop offers (always LC settlement).
 */
public final class ShopCategory {
    private String id = UUID.randomUUID().toString();
    private String name = "";
    private String iconItemId = "minecraft:chest";
    private final List<ShopOffer> offers = new ArrayList<>();

    public String id() {
        return id;
    }

    public void setId(String id) {
        this.id = id == null || id.isBlank() ? UUID.randomUUID().toString() : id;
    }

    public String name() {
        return name;
    }

    public void setName(String name) {
        this.name = name == null ? "" : name.trim();
    }

    public String iconItemId() {
        return iconItemId;
    }

    public void setIconItemId(String iconItemId) {
        this.iconItemId = iconItemId == null || iconItemId.isBlank() ? "minecraft:chest" : iconItemId.trim();
    }

    public List<ShopOffer> offers() {
        return offers;
    }
}

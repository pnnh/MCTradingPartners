package pnnh.mctradingpartners.shop.codec;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import pnnh.mctradingpartners.shop.model.PayStack;
import pnnh.mctradingpartners.shop.model.QuotaMode;
import pnnh.mctradingpartners.shop.model.ShopCategory;
import pnnh.mctradingpartners.shop.model.ShopOffer;
import pnnh.mctradingpartners.shop.model.StoredStack;
import pnnh.mctradingpartners.shop.model.SupplyMode;
import pnnh.mctradingpartners.shop.model.SystemShop;
import pnnh.mctradingpartners.shop.model.TradeSide;

/**
 * Read/write {@code .tshop} JSON5 documents.
 */
public final class TshopCodec {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private TshopCodec() {
    }

    public static SystemShop parse(String json5) {
        String json = Json5Preprocessor.toStrictJson(json5);
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        SystemShop shop = new SystemShop();
        if (root.has("schemaVersion")) {
            shop.setSchemaVersion(root.get("schemaVersion").getAsInt());
        }
        if (root.has("id")) {
            shop.setId(root.get("id").getAsString());
        }
        if (root.has("displayName")) {
            shop.setDisplayName(root.get("displayName").getAsString());
        }
        if (root.has("cashierCopper")) {
            shop.setCashierCopper(root.get("cashierCopper").getAsLong());
        }
        if (root.has("cashierCapCopper")) {
            shop.setCashierCapCopper(root.get("cashierCapCopper").getAsLong());
        }
        if (root.has("restockDay")) {
            shop.setRestockDay(root.get("restockDay").getAsLong());
        }
        if (root.has("received") && root.get("received").isJsonArray()) {
            shop.received().addAll(parseStacks(root.getAsJsonArray("received")));
        }
        if (root.has("categories") && root.get("categories").isJsonArray()) {
            for (JsonElement el : root.getAsJsonArray("categories")) {
                shop.categories().add(parseCategory(el.getAsJsonObject()));
            }
        }
        return shop;
    }

    public static String format(SystemShop shop) {
        JsonObject root = new JsonObject();
        root.addProperty("schemaVersion", shop.schemaVersion());
        root.addProperty("id", shop.id());
        root.addProperty("displayName", shop.displayName());
        if (shop.schemaVersion() >= SystemShop.LEDGER_VERSION || shop.cashierCopper() > 0 || !shop.received().isEmpty()) {
            root.addProperty("cashierCopper", shop.cashierCopper());
            root.addProperty("cashierCapCopper", shop.cashierCapCopper());
            root.addProperty("restockDay", shop.restockDay());
            root.add("received", formatStacks(shop.received()));
        }
        JsonArray cats = new JsonArray();
        for (ShopCategory category : shop.categories()) {
            cats.add(formatCategory(category));
        }
        root.add("categories", cats);
        return GSON.toJson(root) + "\n";
    }

    private static ShopCategory parseCategory(JsonObject obj) {
        ShopCategory category = new ShopCategory();
        if (obj.has("id")) {
            category.setId(obj.get("id").getAsString());
        }
        if (obj.has("name")) {
            category.setName(obj.get("name").getAsString());
        }
        if (obj.has("icon")) {
            category.setIconItemId(obj.get("icon").getAsString());
        }
        if (obj.has("offers") && obj.get("offers").isJsonArray()) {
            for (JsonElement el : obj.getAsJsonArray("offers")) {
                category.offers().add(parseOffer(el.getAsJsonObject()));
            }
        }
        return category;
    }

    private static JsonObject formatCategory(ShopCategory category) {
        JsonObject obj = new JsonObject();
        obj.addProperty("id", category.id());
        obj.addProperty("name", category.name());
        obj.addProperty("icon", category.iconItemId());
        JsonArray offers = new JsonArray();
        for (ShopOffer offer : category.offers()) {
            offers.add(formatOffer(offer));
        }
        obj.add("offers", offers);
        return obj;
    }

    private static ShopOffer parseOffer(JsonObject obj) {
        ShopOffer offer = new ShopOffer();
        if (obj.has("id")) {
            offer.setId(obj.get("id").getAsString());
        }
        if (obj.has("side")) {
            offer.setSide(TradeSide.fromWire(obj.get("side").getAsString()));
        }
        if (obj.has("item")) {
            offer.setItemId(obj.get("item").getAsString());
        }
        if (obj.has("count")) {
            offer.setCount(obj.get("count").getAsInt());
        }
        if (obj.has("priceUnits")) {
            offer.setPriceUnits(obj.get("priceUnits").getAsInt());
        }
        if (obj.has("stock")) {
            offer.setStock(obj.get("stock").getAsInt());
        }
        List<PayStack> pay = new ArrayList<>();
        if (obj.has("pay") && obj.get("pay").isJsonArray()) {
            for (JsonElement el : obj.getAsJsonArray("pay")) {
                JsonObject p = el.getAsJsonObject();
                String item = p.has("item") ? p.get("item").getAsString() : "";
                int count = p.has("count") ? p.get("count").getAsInt() : 1;
                if (!item.isBlank()) {
                    pay.add(new PayStack(item, count));
                }
            }
        }
        offer.setPay(pay);
        if (obj.has("quota")) {
            offer.setQuota(obj.get("quota").getAsInt());
        }
        if (obj.has("autoList")) {
            offer.setAutoList(obj.get("autoList").getAsBoolean());
        }
        if (obj.has("supply")) {
            offer.setSupply(SupplyMode.fromWire(obj.get("supply").getAsString()));
        }
        if (obj.has("quotaMode")) {
            offer.setQuotaMode(QuotaMode.fromWire(obj.get("quotaMode").getAsString()));
        }
        if (obj.has("stockCap")) {
            offer.setStockCap(obj.get("stockCap").getAsInt());
        }
        if (obj.has("quotaCap")) {
            offer.setQuotaCap(obj.get("quotaCap").getAsInt());
        }
        if (obj.has("restockPerDay")) {
            offer.setRestockPerDay(obj.get("restockPerDay").getAsInt());
        }
        if (obj.has("stacks") && obj.get("stacks").isJsonArray()) {
            offer.setStacks(parseStacks(obj.getAsJsonArray("stacks")));
        }
        return offer;
    }

    private static JsonObject formatOffer(ShopOffer offer) {
        JsonObject obj = new JsonObject();
        obj.addProperty("id", offer.id());
        obj.addProperty("side", offer.side().wire());
        obj.addProperty("item", offer.itemId());
        obj.addProperty("count", offer.count());
        obj.addProperty("priceUnits", offer.priceUnits());
        obj.addProperty("stock", offer.stock());
        JsonArray pay = new JsonArray();
        for (PayStack stack : offer.pay()) {
            JsonObject p = new JsonObject();
            p.addProperty("item", stack.itemId());
            p.addProperty("count", stack.count());
            pay.add(p);
        }
        obj.add("pay", pay);
        if (offer.quota() > 0) {
            obj.addProperty("quota", offer.quota());
        }
        if (offer.autoList()) {
            obj.addProperty("autoList", true);
        }
        if (offer.supply() != SupplyMode.PHYSICAL) {
            obj.addProperty("supply", offer.supply().wire());
        }
        if (offer.quotaMode() != QuotaMode.STATIC) {
            obj.addProperty("quotaMode", offer.quotaMode().wire());
        }
        if (offer.stockCap() > 0) {
            obj.addProperty("stockCap", offer.stockCap());
        }
        if (offer.quotaCap() > 0) {
            obj.addProperty("quotaCap", offer.quotaCap());
        }
        if (offer.restockPerDay() > 0) {
            obj.addProperty("restockPerDay", offer.restockPerDay());
        }
        if (!offer.stacks().isEmpty()) {
            obj.add("stacks", formatStacks(offer.stacks()));
        }
        return obj;
    }

    private static List<StoredStack> parseStacks(JsonArray array) {
        List<StoredStack> stacks = new ArrayList<>();
        for (JsonElement el : array) {
            JsonObject obj = el.getAsJsonObject();
            String item = obj.has("item") ? obj.get("item").getAsString() : "";
            int count = obj.has("count") ? obj.get("count").getAsInt() : 0;
            String components = obj.has("components") ? obj.get("components").getAsString() : "";
            if (!item.isBlank() && count > 0) {
                stacks.add(new StoredStack(item, count, components));
            }
        }
        return stacks;
    }

    private static JsonArray formatStacks(List<StoredStack> stacks) {
        JsonArray array = new JsonArray();
        for (StoredStack stack : stacks) {
            JsonObject obj = new JsonObject();
            obj.addProperty("item", stack.itemId());
            obj.addProperty("count", stack.count());
            if (!stack.components().isBlank()) {
                obj.addProperty("components", stack.components());
            }
            array.add(obj);
        }
        return array;
    }
}

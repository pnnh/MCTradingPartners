package pnnh.mctradingpartners.category;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import pnnh.mctradingpartners.MCTradingPartners;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Ordered tag → category mapping. First matching rule wins.
 * Loads {@code data/mctradingpartners/shop_categories.json} when available.
 */
public final class TagCategoryRules {
    public record Rule(String categoryName, List<String> matchTags, String iconItemId) {
    }

    public record Suggestion(String categoryName, String iconItemId) {
    }

    public static final String FALLBACK_CATEGORY = "杂项";
    public static final String FINANCE_CATEGORY = "金融货币";
    public static final String LIGHTMANS_CURRENCY_NAMESPACE = "lightmanscurrency";

    private static final List<Rule> BUILTIN = List.of(
            new Rule(FINANCE_CATEGORY, List.of("lightmanscurrency:coins", "c:coins"), "lightmanscurrency:coin_gold"),
            new Rule("原木与木板", List.of("minecraft:logs", "minecraft:planks", "c:logs", "c:planks"), "minecraft:oak_log"),
            new Rule("食物", List.of("c:foods", "minecraft:foods"), "minecraft:apple"),
            new Rule("种子与作物", List.of("c:seeds", "minecraft:villager_plantable_seeds"), "minecraft:wheat_seeds"),
            new Rule("工具", List.of("c:tools", "minecraft:pickaxes", "minecraft:axes", "minecraft:shovels", "minecraft:hoes"), "minecraft:iron_pickaxe"),
            new Rule("武器", List.of("c:tools/melee_weapon", "c:tools/ranged_weapon", "minecraft:swords", "minecraft:arrows"), "minecraft:iron_sword"),
            new Rule("防具", List.of("c:armors", "minecraft:head_armor", "minecraft:chest_armor", "minecraft:leg_armor", "minecraft:foot_armor"), "minecraft:iron_chestplate"),
            new Rule("矿石", List.of("c:ores"), "minecraft:iron_ore"),
            new Rule("锭与宝石", List.of("c:ingots", "c:gems", "c:raw_materials", "c:nuggets", "c:dusts", "c:plates"), "minecraft:iron_ingot"),
            new Rule("方块材料", List.of("c:storage_blocks", "c:glass_blocks", "c:cobblestones", "c:stones"), "minecraft:iron_block"),
            new Rule("红石与电路", List.of("c:dusts/redstone", "c:gems/redstone"), "minecraft:redstone"),
            new Rule("药水与炼金", List.of("c:potions", "c:drinks"), "minecraft:potion"),
            new Rule("染料", List.of("c:dyes"), "minecraft:red_dye"),
            new Rule("生物掉落", List.of("c:bones", "c:leather", "c:feathers", "c:ender_pearls", "c:slime_balls"), "minecraft:bone")
    );

    private static volatile List<Rule> rules = BUILTIN;
    private static volatile String fallback = FALLBACK_CATEGORY;
    private static volatile boolean loaded;

    private TagCategoryRules() {
    }

    public static synchronized void ensureLoaded() {
        if (loaded) {
            return;
        }
        loaded = true;
        String path = "/data/mctradingpartners/shop_categories.json";
        try (InputStream in = TagCategoryRules.class.getResourceAsStream(path)) {
            if (in == null) {
                return;
            }
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            if (root.has("fallback")) {
                fallback = root.get("fallback").getAsString();
            }
            JsonArray array = root.getAsJsonArray("rules");
            List<Rule> parsed = new ArrayList<>();
            for (JsonElement element : array) {
                JsonObject obj = element.getAsJsonObject();
                String category = obj.get("category").getAsString();
                String icon = obj.has("icon") ? obj.get("icon").getAsString() : "minecraft:chest";
                List<String> tags = new ArrayList<>();
                for (JsonElement tag : obj.getAsJsonArray("matchTags")) {
                    tags.add(tag.getAsString());
                }
                parsed.add(new Rule(category, List.copyOf(tags), icon));
            }
            if (!parsed.isEmpty()) {
                rules = List.copyOf(parsed);
            }
        } catch (Exception e) {
            MCTradingPartners.LOGGER.warn("Failed to load shop_categories.json, using builtins", e);
            rules = BUILTIN;
            fallback = FALLBACK_CATEGORY;
        }
    }

    public static Suggestion suggest(ItemStack stack) {
        ensureLoaded();
        if (stack == null || stack.isEmpty()) {
            return new Suggestion(fallback, "minecraft:chest");
        }
        Item item = stack.getItem();
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(item);
        // LC items always map to finance category (namespace match; tags are optional).
        if (LIGHTMANS_CURRENCY_NAMESPACE.equals(itemId.getNamespace())) {
            return new Suggestion(FINANCE_CATEGORY, itemId.toString());
        }
        Holder<Item> holder = BuiltInRegistries.ITEM.wrapAsHolder(item);
        List<String> tagIds = new ArrayList<>();
        holder.tags().forEach(tag -> tagIds.add(tag.location().toString()));

        for (Rule rule : rules) {
            for (String match : rule.matchTags()) {
                if (matchesTag(tagIds, holder, match)) {
                    String icon = rule.iconItemId() == null || rule.iconItemId().isBlank()
                            ? itemId.toString()
                            : rule.iconItemId();
                    return new Suggestion(rule.categoryName(), icon);
                }
            }
        }
        return new Suggestion(fallback, itemId.toString());
    }

    public static Optional<String> findExistingCategoryName(List<String> existingNames, String suggested) {
        for (String name : existingNames) {
            if (name != null && name.equalsIgnoreCase(suggested)) {
                return Optional.of(name);
            }
        }
        return Optional.empty();
    }

    /** Category names from loaded tag rules (for combo candidates). */
    public static List<String> listRuleCategoryNames() {
        ensureLoaded();
        List<String> names = new ArrayList<>(rules.size() + 1);
        for (Rule rule : rules) {
            names.add(rule.categoryName());
        }
        if (fallback != null && !fallback.isBlank() && !names.contains(fallback)) {
            names.add(fallback);
        }
        return List.copyOf(names);
    }

    private static boolean matchesTag(List<String> tagIds, Holder<Item> holder, String match) {
        String needle = match.toLowerCase(Locale.ROOT);
        for (String tagId : tagIds) {
            String lower = tagId.toLowerCase(Locale.ROOT);
            if (lower.equals(needle) || lower.contains(needle)) {
                return true;
            }
        }
        if (needle.indexOf(':') >= 0) {
            ResourceLocation id = ResourceLocation.tryParse(match);
            if (id != null) {
                TagKey<Item> key = TagKey.create(BuiltInRegistries.ITEM.key(), id);
                return holder.is(key);
            }
        }
        return false;
    }
}

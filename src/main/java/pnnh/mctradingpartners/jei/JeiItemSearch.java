package pnnh.mctradingpartners.jei;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import mezz.jei.api.runtime.IIngredientManager;
import mezz.jei.api.runtime.IJeiRuntime;

import pnnh.mctradingpartners.config.TradingConfig;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * JEI-style item search ({@code query}, {@code @mod}, {@code #tag}) backed by JEI when available.
 */
public final class JeiItemSearch {
    public record ParsedQuery(String text, String namespace, String tag) {
    }

    private JeiItemSearch() {
    }

    public static ParsedQuery parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return new ParsedQuery("", null, null);
        }
        String query = null;
        String namespace = null;
        String tag = null;
        for (String token : raw.trim().split("\\s+")) {
            if (token.startsWith("@") && token.length() > 1) {
                namespace = token.substring(1).toLowerCase(Locale.ROOT);
            } else if (token.startsWith("#") && token.length() > 1) {
                String body = token.substring(1);
                tag = body.contains(":") ? body.toLowerCase(Locale.ROOT) : ("minecraft:" + body).toLowerCase(Locale.ROOT);
            } else if (!token.isBlank()) {
                query = token.toLowerCase(Locale.ROOT);
            }
        }
        return new ParsedQuery(query == null ? "" : query, namespace, tag);
    }

    public static List<ItemStack> search(String rawQuery) {
        ParsedQuery parsed = parse(rawQuery);
        int limit = TradingConfig.SEARCH_LIMIT.get();
        List<ItemStack> source = collectCandidates();
        List<ItemStack> out = new ArrayList<>();
        for (ItemStack stack : source) {
            if (out.size() >= limit) {
                break;
            }
            if (matches(stack, parsed)) {
                out.add(stack.copyWithCount(1));
            }
        }
        return out;
    }

    private static List<ItemStack> collectCandidates() {
        Optional<IJeiRuntime> runtime = TradingJeiPlugin.runtime();
        if (runtime.isPresent()) {
            IIngredientManager manager = runtime.get().getIngredientManager();
            List<ItemStack> fromJei = new ArrayList<>();
            manager.getAllItemStacks().forEach(stack -> {
                if (stack != null && !stack.isEmpty()) {
                    fromJei.add(stack);
                }
            });
            if (!fromJei.isEmpty()) {
                return fromJei;
            }
        }
        List<ItemStack> vanilla = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            ItemStack stack = new ItemStack(item);
            if (!stack.isEmpty()) {
                vanilla.add(stack);
            }
        }
        return vanilla;
    }

    private static boolean matches(ItemStack stack, ParsedQuery parsed) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (parsed.namespace() != null && !id.getNamespace().equalsIgnoreCase(parsed.namespace())) {
            return false;
        }
        if (parsed.tag() != null) {
            ResourceLocation tagId = ResourceLocation.tryParse(parsed.tag());
            if (tagId == null) {
                return false;
            }
            TagKey<Item> key = TagKey.create(BuiltInRegistries.ITEM.key(), tagId);
            Holder<Item> holder = BuiltInRegistries.ITEM.wrapAsHolder(stack.getItem());
            if (!holder.is(key)) {
                return false;
            }
        }
        if (parsed.text().isEmpty()) {
            return parsed.namespace() != null || parsed.tag() != null;
        }
        String path = id.getPath().toLowerCase(Locale.ROOT);
        String full = id.toString().toLowerCase(Locale.ROOT);
        String display = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
        return path.contains(parsed.text()) || full.contains(parsed.text()) || display.contains(parsed.text());
    }
}

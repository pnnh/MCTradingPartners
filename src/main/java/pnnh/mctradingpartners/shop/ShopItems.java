package pnnh.mctradingpartners.shop;

import java.util.ArrayList;
import java.util.List;

import pnnh.mctradingpartners.shop.model.StoredStack;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Convert shop piles to item stacks. Component text is the stack's saved tag.
 */
public final class ShopItems {
    private ShopItems() {
    }

    public static StoredStack fromStack(ItemStack stack, net.minecraft.core.HolderLookup.Provider lookup) {
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        String components = "";
        try {
            var tag = stack.save(lookup);
            if (tag != null) {
                components = tag.toString();
            }
        } catch (RuntimeException ignored) {
            components = "";
        }
        return new StoredStack(id, stack.getCount(), components);
    }

    public static ItemStack toStack(StoredStack stored, net.minecraft.core.HolderLookup.Provider lookup) {
        if (!stored.components().isBlank()) {
            try {
                CompoundTag tag = TagParser.parseTag(stored.components());
                ItemStack parsed = ItemStack.parseOptional(lookup, tag);
                if (!parsed.isEmpty()) {
                    parsed.setCount(stored.count());
                    return parsed;
                }
            } catch (Exception ignored) {
                // fall through to a plain stack
            }
        }
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(stored.itemId()));
        if (item == null || item == Items.AIR) {
            return ItemStack.EMPTY;
        }
        return new ItemStack(item, stored.count());
    }

    public static void give(ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    public static List<StoredStack> removeByItemId(ServerPlayer player, String itemId, int qty) {
        int need = qty;
        List<ItemStack> held = new ArrayList<>();
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize() && need > 0; i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (!BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(itemId)) {
                continue;
            }
            int move = Math.min(need, stack.getCount());
            held.add(stack.split(move));
            need -= move;
        }
        if (need > 0) {
            for (ItemStack stack : held) {
                give(player, stack);
            }
            return List.of();
        }
        List<StoredStack> stored = new ArrayList<>();
        for (ItemStack stack : held) {
            stored.add(fromStack(stack, player.registryAccess()));
        }
        return stored;
    }
}

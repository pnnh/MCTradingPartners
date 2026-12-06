package pnnh.mctradingpartners.client.screen;

import java.util.ArrayList;
import java.util.List;

import pnnh.mctradingpartners.pricing.PaymentPacker;
import pnnh.mctradingpartners.pricing.PaymentTexts;
import pnnh.mctradingpartners.shop.model.PayStack;
import pnnh.mctradingpartners.shop.model.ShopOffer;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * Compact LC payment visuals: item icons + count instead of long registry ids.
 */
public final class PaymentRender {
    private PaymentRender() {
    }

    public static List<ItemStack> paymentStacks(ShopOffer offer) {
        List<ItemStack> stacks = new ArrayList<>(2);
        if (offer == null) {
            return stacks;
        }
        for (PayStack pay : offer.pay()) {
            ItemStack stack = stackOf(pay.itemId(), pay.count());
            if (!stack.isEmpty()) {
                stacks.add(stack);
            }
        }
        return stacks;
    }

    public static List<ItemStack> stacksFromPacked(PaymentPacker.PackedPayment packed) {
        List<ItemStack> stacks = new ArrayList<>(2);
        if (packed == null) {
            return stacks;
        }
        for (PaymentPacker.Tier tier : packed.tiers()) {
            ItemStack stack = stackOf(tier.itemId(), tier.count());
            if (!stack.isEmpty()) {
                stacks.add(stack);
            }
        }
        return stacks;
    }

    /** Width consumed by {@link #renderStacks} for the given stacks (icon + {@code ×N} + gaps). */
    public static int measureStacksWidth(Font font, List<ItemStack> stacks) {
        if (stacks == null || stacks.isEmpty()) {
            return 0;
        }
        int width = 0;
        for (ItemStack stack : stacks) {
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            if (width > 0) {
                width += 8;
            }
            String count = "×" + stack.getCount();
            width += 17 + font.width(count);
        }
        return width;
    }

    /**
     * Icon + plain {@code ×N} text (avoids Minecraft count overlay colliding with the next icon).
     *
     * @return x after the last drawn element
     */
    public static int renderStacks(GuiGraphics graphics, Font font, List<ItemStack> stacks, int x, int y) {
        int cx = x;
        boolean first = true;
        for (ItemStack stack : stacks) {
            if (stack.isEmpty()) {
                continue;
            }
            if (!first) {
                cx += 8;
            }
            first = false;
            graphics.renderItem(stack, cx, y);
            String count = "×" + stack.getCount();
            int textX = cx + 17;
            graphics.drawString(font, count, textX, y + 4, 0xE0E0E0, false);
            cx = textX + font.width(count);
        }
        return cx;
    }

    /**
     * Draw sell-price LC icons then buyback LC icons with a small gap (dual-lane preview).
     *
     * @return x after the last drawn element
     */
    public static int renderDualPacked(
            GuiGraphics graphics,
            Font font,
            PaymentPacker.PackedPayment sellPacked,
            PaymentPacker.PackedPayment buybackPacked,
            int x,
            int y
    ) {
        int cx = renderStacks(graphics, font, stacksFromPacked(sellPacked), x, y);
        if (buybackPacked != null && !buybackPacked.tiers().isEmpty()) {
            cx += 8;
            cx = renderStacks(graphics, font, stacksFromPacked(buybackPacked), cx, y);
        }
        return cx;
    }

    /**
     * Icon, optional item name, and {@code ×count}. Count is drawn as text so it is not clamped to a stack.
     *
     * @return x after the last drawn element
     */
    public static int renderCoinCounts(
            GuiGraphics graphics,
            Font font,
            List<PaymentPacker.CoinCount> coins,
            int x,
            int y,
            boolean withNames,
            int maxX
    ) {
        int cx = x;
        if (coins == null) {
            return cx;
        }
        for (PaymentPacker.CoinCount coin : coins) {
            if (coin == null || cx >= maxX) {
                break;
            }
            ItemStack stack = stackOf(coin.itemId(), 1);
            String label = "×" + coin.count();
            if (withNames && !stack.isEmpty()) {
                label = stack.getHoverName().getString() + " " + label;
            } else if (withNames) {
                label = PaymentTexts.shortId(coin.itemId()) + " " + label;
            }
            if (!stack.isEmpty()) {
                graphics.renderItem(stack, cx, y);
                cx += 18;
            }
            int room = Math.max(8, maxX - cx);
            String shown = font.plainSubstrByWidth(label, room);
            graphics.drawString(font, shown, cx, y + 4, 0xE0E0E0, false);
            cx += font.width(shown) + 8;
        }
        return cx;
    }

    public static int renderOfferPayment(GuiGraphics graphics, Font font, ShopOffer offer, int x, int y) {
        return renderStacks(graphics, font, paymentStacks(offer), x, y);
    }

    /** Short text for status band / logs (path × count, not full id). */
    public static String shortSummary(ShopOffer offer) {
        StringBuilder sb = new StringBuilder();
        for (ItemStack stack : paymentStacks(offer)) {
            if (!sb.isEmpty()) {
                sb.append(" + ");
            }
            sb.append(shortName(stack)).append('×').append(stack.getCount());
        }
        if (sb.isEmpty() && offer != null && offer.priceUnits() > 0) {
            return "units " + offer.priceUnits();
        }
        return sb.isEmpty() ? "-" : sb.toString();
    }

    public static String shortPackedSummary(PaymentPacker.PackedPayment packed) {
        return PaymentTexts.shortPackedSummary(packed);
    }

    public static String shortName(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return "?";
        }
        return stack.getHoverName().getString();
    }

    public static String shortId(String itemId) {
        return PaymentTexts.shortId(itemId);
    }

    public static ItemStack stackOf(String itemId, int count) {
        ResourceLocation id = ResourceLocation.tryParse(itemId);
        if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) {
            return ItemStack.EMPTY;
        }
        return new ItemStack(BuiltInRegistries.ITEM.get(id), Math.max(1, count));
    }
}

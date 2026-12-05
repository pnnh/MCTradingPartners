package pnnh.mctradingpartners.client.screen;

import java.util.List;
import java.util.function.Consumer;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Shared footer geometry: status band (foreground) + non-overlapping action rows.
 */
public final class EditorUiLayout {
    public static final int BUTTON_HEIGHT = 20;
    public static final int STATUS_HEIGHT = 24;
    public static final int MARGIN = 6;
    public static final int GAP = 4;
    /** Browse / listing footers use two button rows. */
    public static final int DEFAULT_ROWS = 2;

    public record FooterButton(Component label, Button.OnPress onPress) {
    }

    private EditorUiLayout() {
    }

    public static int footerReserve(int rows) {
        return MARGIN
                + STATUS_HEIGHT
                + GAP
                + rows * BUTTON_HEIGHT
                + Math.max(0, rows - 1) * GAP
                + MARGIN;
    }

    public static int statusTop(int screenHeight, int rows) {
        return screenHeight - footerReserve(rows);
    }

    public static int buttonRowY(int screenHeight, int rowIndexFromBottom) {
        return screenHeight - MARGIN - BUTTON_HEIGHT
                - rowIndexFromBottom * (BUTTON_HEIGHT + GAP);
    }

    public static void drawStatusBand(
            GuiGraphics graphics,
            Font font,
            int screenWidth,
            int screenHeight,
            int rows,
            String status
    ) {
        drawStatusBand(graphics, font, screenWidth, screenHeight, rows, status, List.of());
    }

    public static void drawStatusBand(
            GuiGraphics graphics,
            Font font,
            int screenWidth,
            int screenHeight,
            int rows,
            String status,
            List<ItemStack> paymentIcons
    ) {
        int top = statusTop(screenHeight, rows);
        graphics.fill(0, top, screenWidth, top + STATUS_HEIGHT, 0xEE101018);
        graphics.fill(0, top, screenWidth, top + 1, 0xFF606070);
        int iconReserve = paymentIcons == null || paymentIcons.isEmpty()
                ? 0
                : paymentIcons.size() * 18 + MARGIN;
        String text = status == null || status.isBlank() ? " " : status;
        graphics.drawString(
                font,
                font.plainSubstrByWidth(text, screenWidth - MARGIN * 2 - iconReserve),
                MARGIN,
                top + (STATUS_HEIGHT - 8) / 2,
                0xFFFFFF,
                false);
        if (paymentIcons != null && !paymentIcons.isEmpty()) {
            int iconX = screenWidth - MARGIN - paymentIcons.size() * 18;
            PaymentRender.renderStacks(graphics, font, paymentIcons, iconX, top + 3);
        }
    }

    /** Place buttons in one row with equal widths so they never overlap. */
    public static void addEvenRow(
            Consumer<Button> addWidget,
            int screenWidth,
            int y,
            List<FooterButton> buttons
    ) {
        if (buttons.isEmpty()) {
            return;
        }
        int n = buttons.size();
        int btnW = Math.max(40, (screenWidth - MARGIN * 2 - GAP * (n - 1)) / n);
        int x = MARGIN;
        for (FooterButton spec : buttons) {
            addWidget.accept(Button.builder(spec.label(), spec.onPress())
                    .bounds(x, y, btnW, BUTTON_HEIGHT)
                    .build());
            x += btnW + GAP;
        }
    }
}

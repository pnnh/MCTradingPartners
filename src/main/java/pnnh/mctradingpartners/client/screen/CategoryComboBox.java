package pnnh.mctradingpartners.client.screen;

import java.util.List;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/**
 * Searchable category field with dropdown (filter + ≤30 selectable + optional "more" hint).
 */
public final class CategoryComboBox {
    private static final int ROW_HEIGHT = 12;
    private static final int MAX_VISIBLE_ROWS = 8;

    private final EditBox field;
    private final Font font;
    private List<String> candidates = List.of();
    private CategorySuggestions.Result filtered = new CategorySuggestions.Result(List.of(), false);
    private boolean open;
    private int scroll;
    private final int dropdownMaxWidth;

    public CategoryComboBox(Font font, int x, int y, int width, int height, Component message) {
        this.font = font;
        this.dropdownMaxWidth = width;
        this.field = new EditBox(font, x, y, width, height, message);
        this.field.setMaxLength(64);
        this.field.setResponder(value -> {
            refreshFilter();
            open = true;
            scroll = 0;
        });
    }

    public EditBox field() {
        return field;
    }

    public String getValue() {
        return field.getValue();
    }

    public void setValue(String value) {
        field.setValue(value == null ? "" : value);
        refreshFilter();
    }

    public void setCandidates(List<String> candidates) {
        this.candidates = candidates == null ? List.of() : List.copyOf(candidates);
        refreshFilter();
    }

    public boolean isOpen() {
        return open;
    }

    public void setOpen(boolean open) {
        this.open = open;
        if (!open) {
            scroll = 0;
        }
    }

    public void refreshFilter() {
        filtered = CategorySuggestions.filter(candidates, field.getValue());
        int totalRows = filtered.selectable().size() + (filtered.hasMore() ? 1 : 0);
        int maxScroll = Math.max(0, totalRows - MAX_VISIBLE_ROWS);
        scroll = Math.min(scroll, maxScroll);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return false;
        }
        if (open) {
            int hit = hitDropdownRow(mouseX, mouseY);
            if (hit >= 0) {
                List<String> selectable = filtered.selectable();
                if (hit < selectable.size()) {
                    field.setValue(selectable.get(hit));
                    open = false;
                    scroll = 0;
                    return true;
                }
                // "more" hint row — not selectable
                return true;
            }
            if (!field.isMouseOver(mouseX, mouseY)) {
                open = false;
            }
        }
        if (field.isMouseOver(mouseX, mouseY)) {
            open = true;
            refreshFilter();
        }
        return false;
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
        if (!open || scrollY == 0) {
            return false;
        }
        int dropTop = field.getY() + field.getHeight() + 1;
        int dropBottom = dropTop + visibleRowCount() * ROW_HEIGHT;
        if (mouseX < field.getX() || mouseX > field.getX() + dropdownMaxWidth
                || mouseY < dropTop || mouseY > dropBottom) {
            return false;
        }
        int totalRows = filtered.selectable().size() + (filtered.hasMore() ? 1 : 0);
        int maxScroll = Math.max(0, totalRows - MAX_VISIBLE_ROWS);
        scroll = Math.max(0, Math.min(maxScroll, scroll - (int) Math.signum(scrollY)));
        return true;
    }

    public void renderDropdown(GuiGraphics graphics, int mouseX, int mouseY) {
        if (!open) {
            return;
        }
        List<String> selectable = filtered.selectable();
        boolean hasMore = filtered.hasMore();
        int totalRows = selectable.size() + (hasMore ? 1 : 0);
        if (totalRows == 0) {
            return;
        }
        int visible = visibleRowCount();
        int dropTop = field.getY() + field.getHeight() + 1;
        int dropLeft = field.getX();
        int dropRight = dropLeft + dropdownMaxWidth;
        int dropBottom = dropTop + visible * ROW_HEIGHT;
        // Fully opaque so list items behind cannot bleed through.
        graphics.fill(dropLeft - 1, dropTop - 1, dropRight + 1, dropBottom + 1, 0xFF202028);
        graphics.fill(dropLeft, dropTop, dropRight, dropBottom, 0xFF14141C);

        for (int i = 0; i < visible; i++) {
            int index = scroll + i;
            int y = dropTop + i * ROW_HEIGHT;
            boolean hover = mouseX >= dropLeft && mouseX < dropRight && mouseY >= y && mouseY < y + ROW_HEIGHT;
            if (hover) {
                graphics.fill(dropLeft, y, dropRight, y + ROW_HEIGHT, 0xFF3A3A50);
            }
            if (index < selectable.size()) {
                String name = selectable.get(index);
                graphics.drawString(font, font.plainSubstrByWidth(name, dropdownMaxWidth - 6),
                        dropLeft + 3, y + 2, 0xE0E0E0, false);
            } else if (hasMore && index == selectable.size()) {
                graphics.drawString(font,
                        Component.translatable("mctradingpartners.combo.more").getString(),
                        dropLeft + 3, y + 2, 0x808080, false);
            }
        }
    }

    /** True when a screen-space rect intersects the open dropdown panel. */
    public boolean overlapsDropdown(int x, int y, int width, int height) {
        if (!open) {
            return false;
        }
        int totalRows = filtered.selectable().size() + (filtered.hasMore() ? 1 : 0);
        if (totalRows == 0) {
            return false;
        }
        int dropTop = field.getY() + field.getHeight() + 1;
        int dropLeft = field.getX() - 1;
        int dropRight = field.getX() + dropdownMaxWidth + 1;
        int dropBottom = dropTop + visibleRowCount() * ROW_HEIGHT + 1;
        return x < dropRight && x + width > dropLeft && y < dropBottom && y + height > dropTop;
    }

    private int visibleRowCount() {
        int total = filtered.selectable().size() + (filtered.hasMore() ? 1 : 0);
        return Math.min(MAX_VISIBLE_ROWS, total);
    }

    private int hitDropdownRow(double mouseX, double mouseY) {
        int totalRows = filtered.selectable().size() + (filtered.hasMore() ? 1 : 0);
        if (totalRows == 0) {
            return -1;
        }
        int visible = visibleRowCount();
        int dropTop = field.getY() + field.getHeight() + 1;
        int dropLeft = field.getX();
        int dropRight = dropLeft + dropdownMaxWidth;
        if (mouseX < dropLeft || mouseX >= dropRight || mouseY < dropTop
                || mouseY >= dropTop + visible * ROW_HEIGHT) {
            return -1;
        }
        int row = (int) ((mouseY - dropTop) / ROW_HEIGHT);
        int index = scroll + row;
        if (index < 0 || index >= totalRows) {
            return -1;
        }
        return index;
    }
}

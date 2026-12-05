package pnnh.mctradingpartners.client.screen;

/**
 * Pure geometry for shop listing clicks so buttons are never stolen by the result list.
 */
public final class ListingHitTest {
    private ListingHitTest() {
    }

    /**
     * @return result row index, or {@code -1} if the click is outside the list band
     */
    public static int resultRowAt(
            double mouseX,
            double mouseY,
            int screenWidth,
            int listTop,
            int listBottom,
            int rowHeight,
            int hitCount,
            double listLeft,
            double listRight
    ) {
        if (mouseY < listTop || mouseY >= listBottom) {
            return -1;
        }
        if (mouseX < listLeft || mouseX > listRight) {
            return -1;
        }
        int maxRows = Math.max(0, (listBottom - listTop) / rowHeight);
        int visible = Math.min(hitCount, maxRows);
        int row = (int) ((mouseY - listTop) / rowHeight);
        if (row < 0 || row >= visible) {
            return -1;
        }
        return row;
    }
}

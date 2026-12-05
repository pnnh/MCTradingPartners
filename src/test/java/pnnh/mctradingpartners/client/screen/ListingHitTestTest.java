package pnnh.mctradingpartners.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Geometry regression for the List/Save click-theft bug:
 * when the result band reached the bottom of the screen, a click on List
 * (same X as the list, Y near the action bar) re-selected a later oak_* row
 * instead of listing — matching the fence→log price flip in screenshots.
 */
class ListingHitTestTest {
    private static final int WIDTH = 960;
    private static final int HEIGHT = 540;
    private static final int LIST_TOP = 110;
    private static final int LIST_BOTTOM = HEIGHT - 60;
    private static final double LIST_LEFT = WIDTH / 2.0 - 160;
    private static final double LIST_RIGHT = WIDTH / 2.0 + 160;

    @Test
    void actionBarClicksAreOutsideResultBand() {
        // Same X as the List button, Y on the action bar — must NOT hit a result row.
        int row = ListingHitTest.resultRowAt(
                LIST_LEFT + 10, HEIGHT - 42, WIDTH, LIST_TOP, LIST_BOTTOM, 12, 38, LIST_LEFT, LIST_RIGHT);
        assertEquals(-1, row);
    }

    @Test
    void visibleResultRowsStillSelectable() {
        int row = ListingHitTest.resultRowAt(
                LIST_LEFT + 10, LIST_TOP + 6, WIDTH, LIST_TOP, LIST_BOTTOM, 12, 38, LIST_LEFT, LIST_RIGHT);
        assertEquals(0, row);
        assertTrue(ListingHitTest.resultRowAt(
                LIST_LEFT + 10, LIST_TOP + 18, WIDTH, LIST_TOP, LIST_BOTTOM, 12, 38, LIST_LEFT, LIST_RIGHT) >= 1);
    }

    @Test
    void legacyFullHeightBandWouldStealListClick() {
        // Pre-fix behavior: listBottom == height let row ~35 (oak_fence area) steal List.
        int stolen = ListingHitTest.resultRowAt(
                LIST_LEFT + 10, HEIGHT - 42, WIDTH, LIST_TOP, HEIGHT, 12, 38, LIST_LEFT, LIST_RIGHT);
        assertTrue(stolen >= 0, "old geometry must demonstrate the regression");
        assertEquals(-1, ListingHitTest.resultRowAt(
                LIST_LEFT + 10, HEIGHT - 42, WIDTH, LIST_TOP, LIST_BOTTOM, 12, 38, LIST_LEFT, LIST_RIGHT));
    }
}

package dev.mccastle91.createcontrolling.client;

import dev.mccastle91.createcontrolling.panel.ConsoleShape;
import dev.mccastle91.createcontrolling.panel.element.AnalogElement;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The two-handle slider's layout and its one rule: the ends can meet but
 * never cross. Only the arithmetic is tested; nothing here draws.
 */
class RangeSliderTest {

    private static final int TOP = AnalogElement.MAX_VALUE;

    @Test
    void aSliderForSixteenValuesFillsTheDesignersColumn() {
        assertEquals(118, RangeSlider.width(TOP), "the selection column is 118 px wide");
        assertEquals(0, RangeSlider.lowHandleX(0), "wide open, the low handle is at the left end");
        assertEquals(RangeSlider.width(TOP), RangeSlider.highHandleX(TOP) + RangeSlider.HANDLE,
                "and the high handle at the right end");
    }

    @Test
    void handlesFlankTheRangeAndNeverOverlap() {
        for (int low = 0; low <= TOP; low++)
            for (int high = low; high <= TOP; high++) {
                int lowEnd = RangeSlider.lowHandleX(low) + RangeSlider.HANDLE;
                int highStart = RangeSlider.highHandleX(high);
                assertTrue(highStart - lowEnd >= RangeSlider.CELL, "at least one cell shows between " + low + " and " + high);
                for (int value = low; value <= high; value++) {
                    int notch = RangeSlider.notchX(value);
                    assertTrue(notch >= lowEnd && notch < highStart, "every value in the range has its notch between the handles");
                }
            }
    }

    @Test
    void aDraggedHandleGoesBackToTheValueItCameFrom() {
        for (int value = 0; value <= TOP; value++) {
            assertEquals(value, RangeSlider.lowAt(RangeSlider.lowHandleX(value), TOP));
            assertEquals(value, RangeSlider.highAt(RangeSlider.highHandleX(value), 0, TOP));
        }
    }

    @Test
    void theEndsMeetButNeverCross() {
        // the low handle dragged far right stops on the highest value, wherever the mouse goes
        assertEquals(9, RangeSlider.lowAt(RangeSlider.lowHandleX(TOP) + 40, 9));
        assertEquals(9, RangeSlider.lowAt(RangeSlider.lowHandleX(10), 9));
        // and the high handle dragged far left stops on the lowest
        assertEquals(4, RangeSlider.highAt(-40, 4, TOP));
        assertEquals(4, RangeSlider.highAt(RangeSlider.highHandleX(3), 4, TOP));
        // neither leaves the scale
        assertEquals(0, RangeSlider.lowAt(-40, 9));
        assertEquals(TOP, RangeSlider.highAt(RangeSlider.width(TOP) + 40, 4, TOP));
    }

    @Test
    void aClickTakesTheHandleOnItsSideOfTheTrack() {
        int low = 4, high = 11;
        int lowX = RangeSlider.lowHandleX(low), highX = RangeSlider.highHandleX(high);
        assertTrue(RangeSlider.grabsLow(0, low, high), "left of the low handle");
        assertTrue(RangeSlider.grabsLow(lowX + 10, low, high), "on the low handle");
        assertFalse(RangeSlider.grabsLow(highX + 10, low, high), "on the high handle");
        assertFalse(RangeSlider.grabsLow(RangeSlider.width(TOP) - 1, low, high), "right of the high handle");
        assertTrue(RangeSlider.grabsLow(lowX + RangeSlider.HANDLE + 2, low, high), "between them, nearer the low one");
        assertFalse(RangeSlider.grabsLow(highX - 2, low, high), "between them, nearer the high one");
        // where both handles stand on one value, the cell between them still splits cleanly
        assertTrue(RangeSlider.grabsLow(RangeSlider.lowHandleX(7) + RangeSlider.HANDLE, 7, 7));
        assertFalse(RangeSlider.grabsLow(RangeSlider.highHandleX(7) - 1, 7, 7));
    }

    @Test
    void aClickOnAHandleDoesNotMoveItAndOneBesideItMovesItOneStep() {
        int low = 4, high = 11;
        int lowX = RangeSlider.lowHandleX(low), highX = RangeSlider.highHandleX(high);
        for (int dx = 0; dx < RangeSlider.HANDLE; dx++) {
            assertEquals(low, RangeSlider.lowAt(lowX + dx - RangeSlider.grabOffset(lowX + dx, true, low, high), high));
            assertEquals(high, RangeSlider.highAt(highX + dx - RangeSlider.grabOffset(highX + dx, false, low, high), low, TOP));
        }
        // a click a full step outside the low handle brings its left edge there: one step down
        int outside = lowX - RangeSlider.STEP;
        assertEquals(low - 1, RangeSlider.lowAt(outside - RangeSlider.grabOffset(outside, true, low, high), high));
        // a click a full step inside it brings its right edge there: one step up
        int inside = lowX + RangeSlider.HANDLE + RangeSlider.STEP;
        assertEquals(low + 1, RangeSlider.lowAt(inside - RangeSlider.grabOffset(inside, true, low, high), high));
    }

    @Test
    void theFrontEdgesRoomFollowsTheAngle() {
        assertEquals(ConsoleShape.MIN_FLAT_THICKNESS, ConsoleShape.minFront(0f), "a flat console keeps some thickness");
        assertEquals(ConsoleShape.BLOCK_PX, ConsoleShape.maxFront(0f), "and may fill the block");
        assertEquals(0f, ConsoleShape.minFront(15f));
        assertEquals(0f, ConsoleShape.maxFront(45f), 1e-4f, "45 degrees leaves a knife edge");
        for (float angle : new float[] { 0f, 15f, 30f, 45f }) {
            assertEquals(ConsoleShape.maxFront(angle), ConsoleShape.of(angle, 99f).frontHeight(), "of() clamps to the same room");
            assertEquals(ConsoleShape.minFront(angle), ConsoleShape.of(angle, -99f).frontHeight());
        }
    }
}

package dev.mccastle91.createcontrolling.panel;

import dev.mccastle91.createcontrolling.panel.CabinetGeometry.Joins;
import dev.mccastle91.createcontrolling.panel.CabinetGeometry.Leaf;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Where a cabinet's doors are, shut and open, and what counts as its frame to a click. */
class CabinetGeometryTest {

    private static final float EPS = 1e-5f;
    private static final Joins WEST_JOINED = new Joins(false, false, true, false, false, false, false, false);

    @Test
    void bothCabinetsHaveTheSameRecessAndRoomForEveryPart() {
        for (CabinetKind kind : CabinetKind.values()) {
            assertEquals(7f, kind.rimLift(), EPS);
            // under the shut doors: more than a guarded switch's open lid, the tallest thing a part does
            float clearance = kind.doorLift() - CabinetKind.DOOR_THICKNESS;
            assertEquals(5.5f, clearance, EPS);
            assertTrue(kind.shape().isFlat());
            assertEquals(kind.plateHeight(), kind.shape().frontHeight(), EPS);
        }
        assertEquals(8f, CabinetKind.SURFACE.frontHeight(), EPS);
        assertEquals(16f, CabinetKind.EMBEDDED.frontHeight(), EPS);
    }

    @Test
    void shutDoubleDoorsFillTheOpeningAndMeetInTheMiddle() {
        List<Leaf> leaves = CabinetGeometry.leaves(CabinetKind.SURFACE, DoorStyle.DOUBLE, Joins.NONE);
        assertEquals(2, leaves.size());
        assertArrayEquals(new float[] { 1, 1, 5.5f, 8, 15, 6.5f }, leaves.get(0).box(false), EPS);
        assertArrayEquals(new float[] { 8, 1, 5.5f, 15, 15, 6.5f }, leaves.get(1).box(false), EPS);
    }

    @Test
    void openLeavesStandOnTheRimAtTheirOwnSides() {
        List<Leaf> leaves = CabinetGeometry.leaves(CabinetKind.SURFACE, DoorStyle.DOUBLE, Joins.NONE);
        // each 7 px leaf stands on the 7 px rim, in the block's outermost px
        assertArrayEquals(new float[] { 0, 1, 7, 1, 15, 14 }, leaves.get(0).box(true), EPS);
        assertArrayEquals(new float[] { 15, 1, 7, 16, 15, 14 }, leaves.get(1).box(true), EPS);
    }

    @Test
    void aSingleDoorHangsOnTheChosenSide() {
        Leaf left = CabinetGeometry.leaves(CabinetKind.EMBEDDED, DoorStyle.SINGLE_LEFT, Joins.NONE).get(0);
        Leaf right = CabinetGeometry.leaves(CabinetKind.EMBEDDED, DoorStyle.SINGLE_RIGHT, Joins.NONE).get(0);
        assertArrayEquals(left.box(false), right.box(false), EPS);
        assertArrayEquals(new float[] { 0, 1, 7, 1, 15, 21 }, left.box(true), EPS);
        assertArrayEquals(new float[] { 15, 1, 7, 16, 15, 21 }, right.box(true), EPS);
        // the handle is by the free edge: far from the hinge when shut, at the top of the open leaf
        assertTrue(left.handleBox(false)[0] > 8);
        assertTrue(right.handleBox(false)[3] < 8);
        assertTrue(left.handleBox(true)[2] > 14);
        // and stands off the outer face
        assertEquals(left.doorLift() + CabinetGeometry.HANDLE_HEIGHT, left.handleBox(false)[5], EPS);
        assertEquals(-CabinetGeometry.HANDLE_HEIGHT, left.handleBox(true)[0], EPS);
    }

    @Test
    void aJoinedEdgeHasNoRimSoTheDoorsRunToIt() {
        List<Leaf> leaves = CabinetGeometry.leaves(CabinetKind.SURFACE, DoorStyle.DOUBLE, WEST_JOINED);
        assertArrayEquals(new float[] { 0, 1, 5.5f, 7.5f, 15, 6.5f }, leaves.get(0).box(false), EPS);
        // no rim to stand on: the open leaf starts where the shut doors' underside is
        assertEquals(5.5f, leaves.get(0).box(true)[2], EPS);
        assertEquals(7f, leaves.get(1).box(true)[2], EPS);
    }

    @Test
    void onlyRimAndLeavesCountAsTheFrame() {
        CabinetKind kind = CabinetKind.SURFACE;
        // the plate, and a part standing on it
        assertFalse(CabinetGeometry.onFrame(kind, Joins.NONE, 8, 8, 0));
        assertFalse(CabinetGeometry.onFrame(kind, Joins.NONE, 8, 8, 3.5));
        assertFalse(CabinetGeometry.onFrame(kind, Joins.NONE, 8, 8, 5.4));
        // the rim's inner wall and its top
        assertTrue(CabinetGeometry.onFrame(kind, Joins.NONE, 1, 8, 3));
        assertTrue(CabinetGeometry.onFrame(kind, Joins.NONE, 8, 15, 3));
        assertTrue(CabinetGeometry.onFrame(kind, Joins.NONE, 0.5, 8, 7));
        // an open leaf
        assertTrue(CabinetGeometry.onFrame(kind, Joins.NONE, 0.5, 8, 12));
        // a joined edge is plate, not rim
        assertFalse(CabinetGeometry.onFrame(kind, WEST_JOINED, 0.5, 8, 0));
        assertFalse(CabinetGeometry.onFrame(kind, WEST_JOINED, 0.5, 8, 2));
        // the inner corner of an L keeps a post
        Joins corner = new Joins(true, false, true, false, false, false, false, false);
        assertEquals(1, corner.posts().size());
        assertTrue(CabinetGeometry.onFrame(kind, corner, 0.5, 0.5, 3));
        assertFalse(CabinetGeometry.onFrame(kind, corner, 3, 0.5, 3));
    }

    @Test
    void doorStylesGoRoundAndLoadByName() {
        assertEquals(DoorStyle.SINGLE_LEFT, DoorStyle.DOUBLE.next());
        assertEquals(DoorStyle.SINGLE_RIGHT, DoorStyle.SINGLE_LEFT.next());
        assertEquals(DoorStyle.DOUBLE, DoorStyle.SINGLE_RIGHT.next());
        for (DoorStyle style : DoorStyle.values())
            assertEquals(style, DoorStyle.byId(style.id()));
        assertEquals(DoorStyle.DOUBLE, DoorStyle.byId(""));
    }
}

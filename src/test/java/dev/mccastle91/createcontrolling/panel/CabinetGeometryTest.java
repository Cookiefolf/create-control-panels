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

    @org.junit.jupiter.api.BeforeAll
    static void bootstrap() {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        dev.mccastle91.createcontrolling.panel.element.PanelElements.init();
    }

    private static final float EPS = 1e-5f;
    private static final Joins WEST_JOINED = new Joins(false, false, true, false, false, false, false, false);

    @Test
    void bothCabinetsHaveTheSameRecessJustDeepEnoughForTheTallestPart() {
        float tallest = 0;
        for (var type : dev.mccastle91.createcontrolling.panel.element.PanelElementType.all())
            tallest = Math.max(tallest, type.height());
        for (CabinetKind kind : CabinetKind.values()) {
            assertEquals(5f, kind.rimLift(), EPS);
            // under the shut doors: the tallest part and nothing more
            assertEquals(tallest, kind.doorLift() - CabinetKind.DOOR_THICKNESS, EPS);
            assertTrue(kind.shape().isFlat());
            assertEquals(kind.plateHeight(), kind.shape().frontHeight(), EPS);
        }
        assertEquals(8f, CabinetKind.SURFACE.frontHeight(), EPS);
        assertEquals(3f, CabinetKind.SURFACE.plateHeight(), EPS);
        assertEquals(16f, CabinetKind.EMBEDDED.frontHeight(), EPS);
        assertEquals(11f, CabinetKind.EMBEDDED.plateHeight(), EPS);
    }

    @Test
    void shutDoubleDoorsFillTheOpeningAndMeetInTheMiddle() {
        List<Leaf> leaves = CabinetGeometry.leaves(CabinetKind.SURFACE, DoorStyle.DOUBLE, Joins.NONE);
        assertEquals(2, leaves.size());
        assertArrayEquals(new float[] { 1, 1, 3.5f, 8, 15, 4.5f }, leaves.get(0).box(false), EPS);
        assertArrayEquals(new float[] { 8, 1, 3.5f, 15, 15, 4.5f }, leaves.get(1).box(false), EPS);
    }

    @Test
    void openLeavesStandOnTheRimAtTheirOwnSides() {
        List<Leaf> leaves = CabinetGeometry.leaves(CabinetKind.SURFACE, DoorStyle.DOUBLE, Joins.NONE);
        // each 7 px leaf stands on the 5 px rim, in the block's outermost px
        assertArrayEquals(new float[] { 0, 1, 5, 1, 15, 12 }, leaves.get(0).box(true), EPS);
        assertArrayEquals(new float[] { 15, 1, 5, 16, 15, 12 }, leaves.get(1).box(true), EPS);
    }

    @Test
    void aSingleDoorHangsOnTheChosenSide() {
        Leaf left = CabinetGeometry.leaves(CabinetKind.EMBEDDED, DoorStyle.SINGLE_LEFT, Joins.NONE).get(0);
        Leaf right = CabinetGeometry.leaves(CabinetKind.EMBEDDED, DoorStyle.SINGLE_RIGHT, Joins.NONE).get(0);
        assertArrayEquals(left.box(false), right.box(false), EPS);
        assertArrayEquals(new float[] { 0, 1, 5, 1, 15, 19 }, left.box(true), EPS);
        assertArrayEquals(new float[] { 15, 1, 5, 16, 15, 19 }, right.box(true), EPS);
        // the handle is by the free edge: far from the hinge when shut, at the top of the open leaf
        assertTrue(left.handleBox(false)[0] > 8);
        assertTrue(right.handleBox(false)[3] < 8);
        assertTrue(left.handleBox(true)[2] > 14);
        // and stands off the outer face
        assertEquals(left.doorLift() + CabinetGeometry.HANDLE_HEIGHT, left.handleBox(false)[5], EPS);
        assertEquals(-CabinetGeometry.HANDLE_HEIGHT, left.handleBox(true)[0], EPS);
    }

    @Test
    void cabinetsJoinOnlyWhereTheirDoorsMakeSenseTogether() {
        // above and below: like with like
        for (DoorStyle a : DoorStyle.values())
            for (DoorStyle b : DoorStyle.values())
                assertEquals(a == b, a.joins(b, 0), a + " over " + b);
        // side by side: only two single doors hinged on their outer sides, one wide pair
        for (DoorStyle a : DoorStyle.values())
            for (DoorStyle b : DoorStyle.values()) {
                assertEquals(a == DoorStyle.SINGLE_LEFT && b == DoorStyle.SINGLE_RIGHT, a.joins(b, 1), a + " left of " + b);
                // and both of a pair agree
                assertEquals(a.joins(b, 1), b.joins(a, -1));
            }
    }

    @Test
    void aJoinedPairIsOneWideDoubleDoor() {
        // the right half of a pair: no rim on its left, where its leaf meets the other's
        Leaf leaf = CabinetGeometry.leaves(CabinetKind.SURFACE, DoorStyle.SINGLE_RIGHT, WEST_JOINED).get(0);
        assertArrayEquals(new float[] { 0, 1, 3.5f, 15, 15, 4.5f }, leaf.box(false), EPS);
        // and it swings out on its own rim, at the pair's outer side
        assertArrayEquals(new float[] { 15, 1, 5, 16, 15, 20 }, leaf.box(true), EPS);
    }

    @Test
    void onlyRimAndLeavesCountAsTheFrame() {
        CabinetKind kind = CabinetKind.SURFACE;
        DoorStyle doors = DoorStyle.DOUBLE;
        // the plate, and a part standing on it right up to the doors
        assertFalse(CabinetGeometry.onFrame(kind, doors, Joins.NONE, 8, 8, 0));
        assertFalse(CabinetGeometry.onFrame(kind, doors, Joins.NONE, 8, 8, 3.5));
        // the rim's inner wall and its top
        assertTrue(CabinetGeometry.onFrame(kind, doors, Joins.NONE, 1, 8, 3));
        assertTrue(CabinetGeometry.onFrame(kind, doors, Joins.NONE, 8, 15, 3));
        assertTrue(CabinetGeometry.onFrame(kind, doors, Joins.NONE, 0.5, 8, 5));
        // an open leaf
        assertTrue(CabinetGeometry.onFrame(kind, doors, Joins.NONE, 0.5, 8, 10));
        // a joined edge is plate, not rim
        assertFalse(CabinetGeometry.onFrame(kind, DoorStyle.SINGLE_RIGHT, WEST_JOINED, 0.5, 8, 0));
        assertFalse(CabinetGeometry.onFrame(kind, DoorStyle.SINGLE_RIGHT, WEST_JOINED, 0.5, 8, 2));
        // the inner corner of an L keeps a post
        Joins corner = new Joins(true, false, true, false, false, false, false, false);
        assertEquals(1, corner.posts().size());
        assertTrue(CabinetGeometry.onFrame(kind, DoorStyle.SINGLE_RIGHT, corner, 0.5, 0.5, 3));
        assertFalse(CabinetGeometry.onFrame(kind, DoorStyle.SINGLE_RIGHT, corner, 3, 0.5, 3));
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

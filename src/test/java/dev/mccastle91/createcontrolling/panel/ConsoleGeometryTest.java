package dev.mccastle91.createcontrolling.panel;

import dev.mccastle91.createcontrolling.panel.element.ButtonElement;
import dev.mccastle91.createcontrolling.panel.element.CoveredSwitchElement;
import dev.mccastle91.createcontrolling.panel.element.PanelElements;
import net.minecraft.SharedConstants;
import net.minecraft.core.Direction;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The console's shared geometry: one orientation mapping drives the body,
 * the renderer, the click ray and the outline, so these properties hold for
 * all of them at once.
 */
class ConsoleGeometryTest {

    private static final double EPS = 1e-6;

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        PanelElements.init();
        VanillaRegistries.createLookup();
    }

    /** Any face-attached block carries the same FACE/FACING properties as a console. */
    private static BlockState placement(AttachFace face, Direction facing) {
        return Blocks.LEVER.defaultBlockState()
                .setValue(FaceAttachedHorizontalDirectionalBlock.FACE, face)
                .setValue(FaceAttachedHorizontalDirectionalBlock.FACING, facing);
    }

    /**
     * A console on a physics sub-level (Sable) is hit in its own space while
     * the player's eye is in the world's. Here the sub-level is rolled 84
     * degrees about the point aimed at, the top of a button: seen from the
     * world the eye is low to one side, though over the console it is straight
     * above. Taking the eye as the world gives it, the ray still ends on the
     * button but comes in flat through the taller lever beside it, and the
     * lever is picked. Moved into the block's space first, it picks the button.
     */
    @Test
    void aimOnASubLevelNeedsTheEyeInItsSpace() {
        PanelLayout layout = new PanelLayout();
        var lever = PanelElements.ANALOG_LEVER.create();
        lever.setPos(3, 5);
        layout.addElement(lever);
        ButtonElement button = PanelElements.BUTTON.create();
        button.setPos(9, 6);
        layout.addElement(button);
        BlockState state = placement(AttachFace.FLOOR, Direction.NORTH);
        PanelFaceGeometry geometry = PanelFaceGeometry.of(state, ConsoleShape.FLAT);

        Vec3 hit = geometry.point(10.5, 7.5, button.height());
        Vec3 eyeOverConsole = hit.add(geometry.normal().scale(1.5));
        // rolled towards the lever's side of the face, whichever way the design's x runs in the block
        float roll = (float) Math.toRadians(geometry.u().x > 0 ? -84 : 84);
        Vec3 eyeInWorld = hit.add(eyeOverConsole.subtract(hit).zRot(roll));
        dev.mccastle91.createcontrolling.util.BlockSpace.Mapper subLevel = new dev.mccastle91.createcontrolling.util.BlockSpace.Mapper() {
            @Override
            public Vec3 point(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, Vec3 worldPoint) {
                return hit.add(worldPoint.subtract(hit).zRot(-roll));
            }

            @Override
            public Vec3 direction(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, Vec3 worldDirection) {
                return worldDirection.zRot(-roll);
            }
        };

        Optional<ConsolePicker.Pick> asTheWorldGivesIt = ConsolePicker.pick(state, ConsoleShape.FLAT, layout,
                eyeInWorld, hit.subtract(eyeInWorld));
        assertEquals(lever.id(), asTheWorldGivesIt.orElseThrow().element().id(), "the bug: the part beside the one aimed at");

        Vec3 eye = subLevel.point(null, net.minecraft.core.BlockPos.ZERO, eyeInWorld);
        assertEquals(0, eye.distanceTo(eyeOverConsole), 1e-3); // the game's sine table is only so exact
        Optional<ConsolePicker.Pick> inItsSpace = ConsolePicker.pick(state, ConsoleShape.FLAT, layout, eye, hit.subtract(eye));
        assertEquals(button.id(), inItsSpace.orElseThrow().element().id());
        // and a line of sight given as a direction turns with it
        Vec3 look = subLevel.direction(null, net.minecraft.core.BlockPos.ZERO, hit.subtract(eyeInWorld));
        assertEquals(button.id(), ConsolePicker.pick(state, ConsoleShape.FLAT, layout, eye, look).orElseThrow().element().id());
    }

    /**
     * Two vehicle mods can be installed together (Sable and Valkyrien Skies
     * on 1.21.1): their mappers follow one another, each leaving alone what
     * is not on one of its own vehicles, and the first that knows where a
     * block is drawn says so.
     */
    @Test
    void mappersOfTwoModsFollowOneAnother() {
        dev.mccastle91.createcontrolling.util.BlockSpace.Mapper before = dev.mccastle91.createcontrolling.util.BlockSpace.MAPPER;
        org.joml.Matrix4d drawnAt = new org.joml.Matrix4d().translate(1, 2, 3);
        try {
            dev.mccastle91.createcontrolling.util.BlockSpace.install(shifting(new Vec3(1, 0, 0), null));
            dev.mccastle91.createcontrolling.util.BlockSpace.install(shifting(new Vec3(0, 1, 0), drawnAt));
            net.minecraft.core.BlockPos pos = net.minecraft.core.BlockPos.ZERO;
            assertEquals(new Vec3(1, 1, 0), dev.mccastle91.createcontrolling.util.BlockSpace.point(null, pos, Vec3.ZERO));
            assertEquals(new Vec3(1, 1, 0), dev.mccastle91.createcontrolling.util.BlockSpace.direction(null, pos, Vec3.ZERO));
            assertEquals(drawnAt, dev.mccastle91.createcontrolling.util.BlockSpace.toWorld(null, pos));
        } finally {
            dev.mccastle91.createcontrolling.util.BlockSpace.MAPPER = before;
        }
    }

    private static dev.mccastle91.createcontrolling.util.BlockSpace.Mapper shifting(Vec3 by, org.joml.Matrix4dc drawnAt) {
        return new dev.mccastle91.createcontrolling.util.BlockSpace.Mapper() {
            @Override
            public Vec3 point(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, Vec3 worldPoint) {
                return worldPoint.add(by);
            }

            @Override
            public Vec3 direction(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, Vec3 worldDirection) {
                return worldDirection.add(by);
            }

            @Override
            public org.joml.Matrix4dc toWorld(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos) {
                return drawnAt;
            }
        };
    }

    @Test
    void everyPlacementIsAProperRotation() {
        for (AttachFace face : AttachFace.values())
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                ConsoleOrientation o = ConsoleOrientation.of(face, facing);
                assertEquals(1, o.determinant(), EPS, face + "/" + facing + " must not mirror");
                Vec3 p = new Vec3(0.1, 0.2, 0.3);
                Vec3 back = o.unapply(o.apply(p));
                assertTrue(back.distanceTo(p) < EPS, "apply/unapply are inverse");
            }
    }

    @Test
    void floorConsoleFacesUpAndWallConsoleFacesOut() {
        assertTrue(ConsoleOrientation.of(AttachFace.FLOOR, Direction.NORTH).normal().distanceTo(new Vec3(0, 1, 0)) < EPS);
        assertTrue(ConsoleOrientation.of(AttachFace.CEILING, Direction.NORTH).normal().distanceTo(new Vec3(0, -1, 0)) < EPS);
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            Vec3 n = ConsoleOrientation.of(AttachFace.WALL, facing).normal();
            assertTrue(n.distanceTo(Vec3.atLowerCornerOf(facing.getNormal())) < EPS, "wall console faces " + facing);
        }
    }

    @Test
    void designAreaIsCentredOnTheSlopeAndRisesAtTheAngle() {
        ConsoleShape shape = ConsoleShape.of(30, 2);
        PanelFaceGeometry face = PanelFaceGeometry.model(shape);
        float margin = shape.designMargin();
        assertTrue(margin > 0, "a 30° face is longer than the design area");
        Vec3 nearLeft = face.point(0, 16, 0);
        assertTrue(face.point(0, 16 + margin, 0).distanceTo(new Vec3(0, 2 / 16.0, 1)) < EPS,
                "one margin below the design area is the near edge at front height");
        assertTrue(face.point(0, -margin, 0).distanceTo(new Vec3(0, shape.backHeight() / 16.0, 0)) < EPS,
                "one margin above it is the far edge at back height");
        double slope = Math.toDegrees(Math.atan2(face.point(0, 0, 0).y - nearLeft.y, nearLeft.z - face.point(0, 0, 0).z));
        assertEquals(30, slope, 1e-4);
        assertEquals(0, face.normal().dot(face.u()), EPS);
        assertEquals(0, face.normal().dot(face.v()), EPS);
        assertTrue(shape.backHeight() <= 16 + EPS);
    }

    @Test
    void shapesStayInsideTheBlock() {
        for (float angle = 0; angle <= 45; angle += 2.5f) {
            ConsoleShape shape = ConsoleShape.of(angle, 16);
            assertTrue(shape.backHeight() <= 16 + 1e-3, "back edge within the block at " + angle);
        }
        assertEquals(ConsoleShape.MIN_FLAT_THICKNESS, ConsoleShape.of(0, 0).frontHeight(), "flat needs thickness");
        assertEquals(15, ConsoleShape.of(13.4f, 2).nextPreset().angle(), EPS);
        assertEquals(0, ConsoleShape.of(45, 0).nextPreset().angle(), EPS, "presets wrap around");
        assertEquals(30, ConsoleShape.snapAngle(31.5f, 2), EPS);
        assertEquals(27, ConsoleShape.snapAngle(27, 2), EPS);
    }

    @Test
    void lookingAtAButtonPicksItInEveryPlacement() {
        PanelLayout layout = new PanelLayout();
        ButtonElement button = PanelElements.BUTTON.create();
        button.setPos(6, 6);
        layout.addElement(button);

        for (ConsoleShape shape : SHAPES)
            for (AttachFace face : AttachFace.values())
                for (Direction facing : Direction.Plane.HORIZONTAL) {
                    BlockState state = placement(face, facing);
                    ConsoleShape actual = shape.forFace(face);
                    PanelFaceGeometry geometry = PanelFaceGeometry.of(state, actual);
                    Vec3 target = geometry.point(7, 8, 0);
                    Vec3 eye = target.add(geometry.normal().scale(1.5)).add(geometry.v().scale(0.4));
                    Optional<ConsolePicker.Pick> pick = ConsolePicker.pick(state, actual, layout, eye, target.subtract(eye));
                    String where = face + "/" + facing + " at " + actual;
                    assertTrue(pick.isPresent(), "button picked: " + where);
                    assertEquals(button.id(), pick.get().element().id(), where);
                    assertTrue(pick.get().localX() >= 0 && pick.get().localX() <= button.width(), where);
                    assertTrue(pick.get().localY() >= 0 && pick.get().localY() <= button.depth(), where);

                    // aiming at bare plate picks nothing
                    Vec3 bare = geometry.point(13, 2, 0);
                    Vec3 bareEye = bare.add(geometry.normal());
                    assertTrue(ConsolePicker.pick(state, actual, layout, bareEye, bare.subtract(bareEye)).isEmpty(),
                            "bare plate: " + where);
                }
    }

    @Test
    void anOpenGuardSplitsIntoLeverAndLid() {
        PanelLayout layout = new PanelLayout();
        CoveredSwitchElement guarded = PanelElements.COVERED_SWITCH.create(); // 2 x 3 px, lid top 2.4 px up
        guarded.setPos(6, 6);
        layout.addElement(guarded);

        for (ConsoleShape shape : SHAPES)
            for (AttachFace face : AttachFace.values())
                for (Direction facing : Direction.Plane.HORIZONTAL) {
                    BlockState state = placement(face, facing);
                    ConsoleShape actual = shape.forFace(face);
                    PanelFaceGeometry geometry = PanelFaceGeometry.of(state, actual);
                    String where = face + "/" + facing + " at " + actual;
                    Vec3 lever = geometry.point(7, 7.5, 1.5);
                    Vec3 lid = geometry.point(7, 6.1, 3.9);

                    guarded.setGuardOpen(false);
                    assertEquals(CoveredSwitchElement.ZONE_LEVER, zoneAimedAt(state, actual, layout, geometry, lever),
                            "closed, the whole part is one target: " + where);
                    assertEquals(-1, zoneAimedAt(state, actual, layout, geometry, geometry.point(7, 5.5, 3.9)),
                            "nothing stands behind a closed guard: " + where);

                    guarded.setGuardOpen(true);
                    assertEquals(CoveredSwitchElement.ZONE_LEVER, zoneAimedAt(state, actual, layout, geometry, lever),
                            "the lever under the open lid: " + where);
                    assertTrue(zoneAimedAt(state, actual, layout, geometry, lid) >= CoveredSwitchElement.ZONE_LID,
                            "the raised lid: " + where);
                }

        // the block can be aimed at as high as the open lid stands, open or not
        guarded.setGuardOpen(false);
        BlockState floor = placement(AttachFace.FLOOR, Direction.NORTH);
        double top = ConsoleShapes.selection(floor, ConsoleShape.FLAT, layout).max(Direction.Axis.Y);
        double plate = ConsoleShapes.selection(floor, ConsoleShape.FLAT, new PanelLayout()).max(Direction.Axis.Y);
        assertEquals(guarded.reach() / 16.0, top - plate, 1e-6, "selection reaches the open lid's top");
    }

    /** The click zone hit when looking at {@code target} as a player does (from above, a little to the near side), or -1. */
    private static int zoneAimedAt(BlockState state, ConsoleShape shape, PanelLayout layout,
                                   PanelFaceGeometry geometry, Vec3 target) {
        Vec3 eye = target.add(geometry.normal().scale(1.5)).add(geometry.v().scale(0.4));
        return ConsolePicker.pick(state, shape, layout, eye, target.subtract(eye))
                .map(ConsolePicker.Pick::zone).orElse(-1);
    }

    /** Every kind of slope, including the reversed ones walls may take. */
    private static final List<ConsoleShape> SHAPES = List.of(ConsoleShape.FLAT, ConsoleShape.DEFAULT,
            ConsoleShape.of(45, 0), ConsoleShape.of(15, 2, true), ConsoleShape.of(45, 0, true));

    @Test
    void theBodyLiesJustUnderTheFaceInEveryPlacement() {
        for (ConsoleShape shape : SHAPES)
            for (AttachFace face : AttachFace.values())
                for (Direction facing : Direction.Plane.HORIZONTAL) {
                    BlockState state = placement(face, facing);
                    ConsoleShape actual = shape.forFace(face);
                    PanelFaceGeometry geometry = PanelFaceGeometry.of(state, actual);
                    List<AABB> boxes = ConsoleShapes.collision(state, actual).toAabbs();
                    for (int x = 1; x <= 15; x += 7)
                        for (int y = 1; y <= 15; y += 7) {
                            Vec3 under = geometry.point(x, y, -0.25);
                            assertTrue(boxes.stream().anyMatch(box -> box.inflate(1e-6).contains(under)),
                                    "body under design (" + x + ", " + y + "): " + face + "/" + facing + " " + actual);
                        }
                }
    }

    @Test
    void ceilingFaceReadsUprightFromBelowAndKeepsItsSlope() {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            // the player faced `facing` when placing it, so stands on the opposite side looking up
            Vec3 ahead = Vec3.atLowerCornerOf(facing.getNormal());
            Vec3 right = Vec3.atLowerCornerOf(facing.getClockWise().getNormal());
            ConsoleShape shape = ConsoleShape.DEFAULT.forFace(AttachFace.CEILING);
            PanelFaceGeometry face = PanelFaceGeometry.of(placement(AttachFace.CEILING, facing), shape);
            String where = "ceiling/" + facing;
            assertTrue(face.u().distanceTo(right) < EPS, "text runs to the player's right: " + where);
            assertTrue(face.v().dot(ahead) > 0.9, "lines run away from the player, top line nearest: " + where);
            // the edge nearest the player hugs the ceiling, the far edge hangs lower: unchanged by the flip
            assertTrue(face.point(8, 0, 0).y > face.point(8, 16, 0).y, "far edge hangs lower: " + where);
            assertTrue(face.normal().y < 0 && face.normal().dot(ahead) < 0, "face looks down at the player: " + where);
        }
    }

    @Test
    void floorFaceReadsUprightFromItsFront() {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            Vec3 ahead = Vec3.atLowerCornerOf(facing.getNormal());
            Vec3 right = Vec3.atLowerCornerOf(facing.getClockWise().getNormal());
            PanelFaceGeometry face = PanelFaceGeometry.of(placement(AttachFace.FLOOR, facing), ConsoleShape.DEFAULT);
            assertTrue(face.u().distanceTo(right) < EPS, "floor/" + facing);
            assertTrue(face.v().dot(ahead) < -0.9, "floor/" + facing);
            assertTrue(face.point(8, 0, 0).y > face.point(8, 16, 0).y, "far edge raised: floor/" + facing);
        }
    }

    @Test
    void wallConsolesSlopeEitherWay() {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            Vec3 out = Vec3.atLowerCornerOf(facing.getNormal());
            BlockState state = placement(AttachFace.WALL, facing);
            String where = "wall/" + facing;

            PanelFaceGeometry topOut = PanelFaceGeometry.of(state, ConsoleShape.of(30, 2, false));
            assertTrue(topOut.v().y < 0, "design runs down the wall: " + where);
            assertTrue(topOut.point(8, 0, 0).subtract(topOut.point(8, 16, 0)).dot(out) > 0.4,
                    "top edge stands out: " + where);
            assertTrue(topOut.normal().y < 0, "top-out faces down: " + where);

            PanelFaceGeometry bottomOut = PanelFaceGeometry.of(state, ConsoleShape.of(30, 2, true));
            assertTrue(bottomOut.v().y < 0, "still reads top to bottom: " + where);
            assertTrue(bottomOut.point(8, 16, 0).subtract(bottomOut.point(8, 0, 0)).dot(out) > 0.4,
                    "bottom edge stands out: " + where);
            assertTrue(bottomOut.normal().y > 0, "bottom-out faces up: " + where);
            assertTrue(bottomOut.u().distanceTo(topOut.u()) < EPS, "same reading direction: " + where);
        }
    }

    @Test
    void eachPlacementKeepsOnlyTheSlopesItAllows() {
        ConsoleShape bottomOut = ConsoleShape.of(30, 2, true);
        assertTrue(bottomOut.forFace(AttachFace.WALL).reversed(), "walls keep either way");
        assertFalse(bottomOut.forFace(AttachFace.FLOOR).reversed(), "floors slope one way");
        assertTrue(ConsoleShape.of(30, 2).forFace(AttachFace.CEILING).reversed(), "ceilings slope one way");
        assertFalse(ConsoleShape.of(0, 2, true).reversed(), "flat is never reversed");
        assertTrue(ConsoleShape.defaultFor(AttachFace.WALL).isFlat(), "walls start flat");
        assertFalse(ConsoleShape.defaultFor(AttachFace.FLOOR).isFlat());
        assertEquals(bottomOut, ConsoleShape.load(bottomOut.save()), "the raised edge is saved");
        assertEquals(ConsoleShape.of(30, 2), ConsoleShape.load(ConsoleShape.of(30, 2).save()));

        // the wall wrench runs up the presets top-out, then bottom-out, then flat
        ConsoleShape shape = ConsoleShape.FLAT;
        StringBuilder steps = new StringBuilder();
        for (int i = 0; i < 7; i++) {
            shape = shape.nextPreset(true);
            steps.append(Math.round(shape.angle())).append(shape.reversed() ? "b " : "t ");
        }
        assertEquals("15t 30t 45t 15b 30b 45b 0t ", steps.toString());
        assertEquals(0, ConsoleShape.of(45, 0).nextPreset().angle(), EPS, "floors and ceilings never reverse");
    }

    @Test
    void pastingABlueprintChargesOnlyTheDifference() {
        // one large lamp (2 redstone lamps), paid for
        PanelLayout one = lamps(1);
        PanelEditOpsTest.Purse purse = new PanelEditOpsTest.Purse(10);

        PanelLayout two = lamps(2);
        assertTrue(ComponentCosts.settle(one, two, purse));
        assertEquals(8, purse.redstoneLamps, "only the second lamp is charged");
        assertTrue(purse.refunds.isEmpty());
        for (var element : two.elements())
            assertEquals(2, element.paid().get(0).getCount(), "each new part records what pays for it");

        PanelLayout again = lamps(2);
        assertTrue(ComponentCosts.settle(two, again, purse));
        assertEquals(8, purse.redstoneLamps, "re-pasting the same design is free");
        assertTrue(purse.refunds.isEmpty());

        assertTrue(ComponentCosts.settle(again, lamps(1), purse));
        assertEquals(2, purse.refunded(), "removed parts come back");

        PanelEditOpsTest.Purse broke = new PanelEditOpsTest.Purse(1);
        PanelLayout before = lamps(1);
        assertFalse(ComponentCosts.settle(before, lamps(3), broke), "can't cover the shortfall");
        assertEquals(1, broke.redstoneLamps, "nothing taken");
    }

    /** {@code n} large lamps, each recorded as paid for. */
    private static PanelLayout lamps(int n) {
        PanelLayout layout = new PanelLayout();
        for (int i = 0; i < n; i++) {
            var lamp = PanelElements.LARGE_LAMP.create();
            lamp.setPos(1 + 5 * i, 1);
            lamp.setPaid(List.of(new ItemStack(Items.REDSTONE_LAMP, 2)));
            layout.addElement(lamp);
        }
        return layout;
    }
}

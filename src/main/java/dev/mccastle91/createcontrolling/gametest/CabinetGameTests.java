package dev.mccastle91.createcontrolling.gametest;

import dev.mccastle91.createcontrolling.CreateControlling;
import dev.mccastle91.createcontrolling.panel.CabinetKind;
import dev.mccastle91.createcontrolling.panel.ConsolePicker;
import dev.mccastle91.createcontrolling.panel.ConsoleShape;
import dev.mccastle91.createcontrolling.panel.CostPayer;
import dev.mccastle91.createcontrolling.panel.DoorStyle;
import dev.mccastle91.createcontrolling.panel.PanelBlock;
import dev.mccastle91.createcontrolling.panel.PanelBlockEntity;
import dev.mccastle91.createcontrolling.panel.PanelEditOps;
import dev.mccastle91.createcontrolling.panel.PanelFaceGeometry;
import dev.mccastle91.createcontrolling.panel.element.CoveredSwitchElement;
import dev.mccastle91.createcontrolling.panel.element.PanelElements;
import dev.mccastle91.createcontrolling.panel.element.SwitchElement;
import dev.mccastle91.createcontrolling.registry.CCContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
//? if neoforge {
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
//?} else {
/*import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
*///?}

/**
 * Console cabinets in a running server: a console that is always flat, in a
 * recess, behind doors that a click opens and a click on the rim shuts.
 */
@GameTestHolder(CreateControlling.MOD_ID)
@PrefixGameTestTemplate(false)
public class CabinetGameTests {

    private static final String EMPTY = "empty";
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    private static void check(boolean condition, String message) {
        if (!condition)
            throw new GameTestAssertException(message);
    }

    private static PanelBlockEntity place(GameTestHelper helper, BlockPos pos, CabinetKind kind) {
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++)
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE.defaultBlockState());
        helper.setBlock(pos, (kind == CabinetKind.SURFACE ? CCContent.SURFACE_CABINET : CCContent.EMBEDDED_CABINET)
                .getDefaultState().setValue(FaceAttachedHorizontalDirectionalBlock.FACE, AttachFace.FLOOR));
        if (!(helper.getBlockEntity(pos) instanceof PanelBlockEntity cabinet))
            throw new GameTestAssertException("Cabinet block entity missing at " + pos);
        return cabinet;
    }

    /** A click from above at a point of the cabinet's face ({@code lift} px over the plate), as a player's. */
    private static boolean click(GameTestHelper helper, BlockPos pos, double x, double y, double lift) {
        BlockPos abs = helper.absolutePos(pos);
        BlockState state = helper.getLevel().getBlockState(abs);
        CabinetKind kind = PanelBlock.cabinetOf(state);
        Vec3 origin = Vec3.atLowerCornerOf(abs);
        Vec3 target = origin.add(PanelFaceGeometry.of(state, kind.shape()).point(x, y, lift));
        BlockHitResult hit = new BlockHitResult(target, Direction.UP, abs, false);
        //? if >=1.21 {
        var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        player.setPos(target.x, target.y + 1.5 - player.getEyeHeight(), target.z);
        return state.useWithoutItem(helper.getLevel(), player, hit).consumesAction();
        //?} else {
        /*var player = helper.makeMockPlayer();
        player.setPos(target.x, target.y + 1.5 - player.getEyeHeight(), target.z);
        return state.use(helper.getLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND, hit).consumesAction();
        *///?}
    }

    private static boolean open(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockState(pos).getValue(PanelBlock.OPEN);
    }

    private static double top(GameTestHelper helper, BlockPos pos) {
        BlockPos abs = helper.absolutePos(pos);
        return helper.getLevel().getBlockState(abs).getCollisionShape(helper.getLevel(), abs).max(Direction.Axis.Y);
    }

    @GameTest(template = EMPTY)
    public void cabinetOpensShutsAndKeepsItsPartsBehindItsDoors(GameTestHelper helper) {
        PanelBlockEntity cabinet = place(helper, POS, CabinetKind.SURFACE);
        SwitchElement toggle = PanelElements.TOGGLE_SWITCH.create(); // 2x3 px
        toggle.setPos(7, 6);
        cabinet.getLayout().addElement(toggle);
        CoveredSwitchElement guarded = PanelElements.COVERED_SWITCH.create(); // 2x3 px
        guarded.setPos(11, 6);
        cabinet.getLayout().addElement(guarded);
        cabinet.markLayoutChanged();
        BlockPos abs = helper.absolutePos(POS);

        // always flat, at the plate's height, whatever is asked of it
        check(cabinet.shape().equals(CabinetKind.SURFACE.shape()), "Cabinet shape: " + cabinet.shape());
        check(!cabinet.setShape(ConsoleShape.of(30, 2)), "A cabinet took a slope");

        // shut: a box half a block deep, and nothing behind the doors can be reached
        check(!open(helper, POS), "A cabinet was placed open");
        check(Math.abs(top(helper, POS) - 0.5) < 1e-6, "Shut cabinet is not half a block: " + top(helper, POS));
        Vec3 above = new Vec3(8 / 16.0, 2, 7.5 / 16.0);
        check(ConsolePicker.pick(cabinet.getBlockState(), cabinet.shape(), cabinet.getLayout(), above, new Vec3(0, -1, 0))
                .isEmpty(), "A part was aimed at through shut doors");
        check(!cabinet.clickElement(toggle.id(), 1, 1, false) && !toggle.isOn(), "A part was clicked through shut doors");
        CompoundTag delete = new CompoundTag();
        delete.putString(PanelEditOps.KEY_OP, PanelEditOps.OP_DELETE);
        delete.putUUID("Id", toggle.id());
        check(!PanelEditOps.apply(cabinet, delete, helper.getLevel().registryAccess(), CostPayer.FREE),
                "A shut cabinet was edited");

        // a click on the doors opens it and switches nothing
        check(click(helper, POS, 8, 7.5, CabinetKind.SURFACE.doorLift()), "Click on the doors was not consumed");
        check(open(helper, POS), "The click did not open the cabinet");
        check(!toggle.isOn(), "Opening the doors threw the switch under them");
        check(top(helper, POS) > 0.49, "The open cabinet lost its rim");

        // open: the switch is clicked as on any console
        check(ConsolePicker.pick(cabinet.getBlockState(), cabinet.shape(), cabinet.getLayout(), above, new Vec3(0, -1, 0))
                .isPresent(), "The switch can't be aimed at in the open cabinet");
        check(click(helper, POS, 8, 7.5, toggle.height()), "Click on the switch was not consumed");
        check(toggle.isOn(), "The switch did not switch");
        check(open(helper, POS), "Working a part shut the doors");

        // a guarded switch's lid is lifted and its lever thrown...
        check(click(helper, POS, 12, 7.5, guarded.lidTop()) && guarded.isGuardOpen(), "The guard did not lift");
        check(click(helper, POS, 12, 7.5, 1) && guarded.isOn(), "The guarded switch did not switch");

        // the bare plate does nothing; the rim shuts the doors
        check(!click(helper, POS, 3, 12, 0), "A click on the bare plate did something");
        check(open(helper, POS), "A click on the plate shut the doors");
        check(click(helper, POS, 0.5, 8, CabinetKind.SURFACE.rimLift()), "Click on the rim was not consumed");
        check(!open(helper, POS), "A click on the rim did not shut the cabinet");
        check(toggle.isOn(), "Shutting the doors changed the switch");
        // ...and the doors, with no room for an open lid, shut it as a hand would: this guard switches off
        check(!guarded.isGuardOpen() && !guarded.isOn(), "The doors shut on an open guard");

        // the doors: by the designer's op (only when open), saved with the cabinet and on its item
        CompoundTag doors = new CompoundTag();
        doors.putString(PanelEditOps.KEY_OP, PanelEditOps.OP_SET_DOORS);
        doors.putString("Style", DoorStyle.SINGLE_RIGHT.id());
        check(!PanelEditOps.apply(cabinet, doors, helper.getLevel().registryAccess(), CostPayer.FREE),
                "The doors were changed while shut");
        PanelBlock.setDoors(helper.getLevel(), abs, true);
        check(PanelEditOps.apply(cabinet, doors, helper.getLevel().registryAccess(), CostPayer.FREE)
                && cabinet.doorStyle() == DoorStyle.SINGLE_RIGHT, "The doors did not change: " + cabinet.doorStyle());
        var stack = new net.minecraft.world.item.ItemStack(CCContent.SURFACE_CABINET.get());
        cabinet.writeToItem(stack);
        helper.setBlock(POS, Blocks.AIR.defaultBlockState());
        PanelBlockEntity again = place(helper, POS, CabinetKind.SURFACE);
        check(again.doorStyle() == DoorStyle.DOUBLE, "A new cabinet does not start with double doors");
        net.minecraft.world.item.BlockItem.updateCustomBlockEntityTag(helper.getLevel(), null, abs, stack);
        check(again.doorStyle() == DoorStyle.SINGLE_RIGHT && again.getLayout().elementCount() == 2,
                "The cabinet's item lost its doors or its design");
        helper.succeed();
    }

    /** A click with a console's own casing parts it from its neighbour at the nearest edge, and joins them again. */
    @GameTest(template = EMPTY)
    public void aClickWithItsOwnCasingPartsAConsoleFromItsNeighbour(GameTestHelper helper) {
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++)
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE.defaultBlockState());
        BlockState flat = CCContent.CONTROL_PANEL.getDefaultState()
                .setValue(FaceAttachedHorizontalDirectionalBlock.FACE, AttachFace.FLOOR);
        BlockPos[] row = { new BlockPos(1, 1, 1), new BlockPos(2, 1, 1), new BlockPos(3, 1, 1) };
        for (BlockPos pos : row) {
            helper.setBlock(pos, flat);
            ((PanelBlockEntity) helper.getBlockEntity(pos)).setShape(ConsoleShape.FLAT);
            ((PanelBlockEntity) helper.getBlockEntity(pos)).markLayoutChanged();
        }
        PanelBlock block = CCContent.CONTROL_PANEL.get();
        var level = helper.getLevel();
        BlockPos first = helper.absolutePos(row[0]), middle = helper.absolutePos(row[1]), last = helper.absolutePos(row[2]);
        helper.runAfterDelay(2, () -> {
            check(PanelBlock.joinedConsoles(level, first, 16).size() == 3, "Three flat consoles in a row did not join");
            // near the middle console's east edge: it lets go of the last one, and only of that
            Vec3 east = Vec3.atLowerCornerOf(middle).add(15.5 / 16, 2 / 16.0, 0.5);
            check(block.toggleEdge(level, middle, null, east), "The edge was not parted");
            check(PanelBlock.joinedConsoles(level, first, 16).size() == 2, "Parting one edge did not leave two joined");
            check(PanelBlock.joinedConsoles(level, last, 16).size() == 1, "The parted console is still joined");
            check(!helper.getBlockState(row[1]).getValue(PanelBlock.CONNECT_E)
                    && !helper.getBlockState(row[2]).getValue(PanelBlock.CONNECT_W)
                    && helper.getBlockState(row[1]).getValue(PanelBlock.CONNECT_W), "The wrong edges changed");
            // it stays parted through a neighbour update, and joins again from the other console's side
            level.blockUpdated(middle, level.getBlockState(middle).getBlock());
            check(PanelBlock.joinedConsoles(level, last, 16).size() == 1, "A parted edge joined again by itself");
            Vec3 west = Vec3.atLowerCornerOf(last).add(0.5 / 16, 2 / 16.0, 0.5);
            check(block.toggleEdge(level, last, null, west), "The edge was not joined again");
            check(PanelBlock.joinedConsoles(level, first, 16).size() == 3, "The consoles did not join again");
            // an edge with no console beside it has nothing to part
            check(!block.toggleEdge(level, first, null, Vec3.atLowerCornerOf(first).add(0.5 / 16, 2 / 16.0, 0.5)),
                    "An edge with no neighbour was toggled");
            helper.succeed();
        });
    }

    /** Glass on the doors, and the copycat cabinets: the same cabinet, dressed differently. */
    @GameTest(template = EMPTY)
    public void cabinetsTakeGlassAndComeAsCopycats(GameTestHelper helper) {
        PanelBlockEntity cabinet = place(helper, POS, CabinetKind.SURFACE);
        SwitchElement toggle = PanelElements.TOGGLE_SWITCH.create();
        toggle.setPos(7, 6);
        cabinet.getLayout().addElement(toggle);
        cabinet.markLayoutChanged();
        BlockPos abs = helper.absolutePos(POS);
        PanelBlock block = (PanelBlock) cabinet.getBlockState().getBlock();

        // a pane glazes the doors and is used up; another click takes the glass out and hands it back
        //? if >=1.21 {
        var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        //?} else {
        /*var player = helper.makeMockPlayer();
        *///?}
        var panes = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GLASS_PANE, 3);
        check(block.toggleWindow(helper.getLevel(), abs, player, panes) && cabinet.windowed() && panes.getCount() == 2,
                "A glass pane did not glaze the doors");
        // seen through the glass, still out of reach
        check(!cabinet.clickElement(toggle.id(), 1, 1, false), "A part was clicked through glazed doors");
        check(click(helper, POS, 8, 7.5, CabinetKind.SURFACE.doorLift()) && open(helper, POS) && !toggle.isOn(),
                "Glazed doors did not open");
        check(block.toggleWindow(helper.getLevel(), abs, player, panes) && !cabinet.windowed()
                && player.getInventory().countItem(net.minecraft.world.item.Items.GLASS_PANE) == 1,
                "The glass did not come back out");
        // an ordinary console takes no glass
        BlockPos consolePos = new BlockPos(3, 1, 1);
        helper.setBlock(consolePos, CCContent.CONTROL_PANEL.getDefaultState()
                .setValue(FaceAttachedHorizontalDirectionalBlock.FACE, AttachFace.FLOOR));
        check(!CCContent.CONTROL_PANEL.get().toggleWindow(helper.getLevel(), helper.absolutePos(consolePos), player, panes),
                "A console without doors was glazed");
        check(!CCContent.CONTROL_PANEL.getDefaultState().hasProperty(PanelBlock.OPEN), "An ordinary console has doors");

        // the copycat cabinets: cabinets (doors, fixed shape) with the copycat's casing
        for (var entry : java.util.List.of(CCContent.COPYCAT_SURFACE_CABINET, CCContent.COPYCAT_EMBEDDED_CABINET)) {
            BlockPos pos = new BlockPos(1, 1, 3);
            helper.setBlock(pos, entry.getDefaultState()
                    .setValue(FaceAttachedHorizontalDirectionalBlock.FACE, AttachFace.FLOOR));
            CabinetKind kind = entry.get().cabinet();
            check(kind != null && helper.getBlockEntity(pos) instanceof PanelBlockEntity, "Not a cabinet: " + entry.getId());
            PanelBlockEntity copycat = (PanelBlockEntity) helper.getBlockEntity(pos);
            check(copycat.casing() == dev.mccastle91.createcontrolling.panel.ConsoleCasing.COPYCAT
                    && copycat.shape().equals(kind.shape()), "Copycat cabinet casing or shape: " + entry.getId());
            copycat.setMaterial(Blocks.OAK_PLANKS.defaultBlockState(), new net.minecraft.world.item.ItemStack(Blocks.OAK_PLANKS));
            // shut and already dressed, a click with a block opens it like any other click
            BlockPos at = helper.absolutePos(pos);
            BlockHitResult onDoor = new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false);
            var stone = new net.minecraft.world.item.ItemStack(Blocks.STONE);
            check(!entry.get().dressesOnPlainClick(stone, helper.getLevel(), at, onDoor),
                    "A block click on a shut, dressed copycat cabinet would not open it: " + entry.getId());
            check(!open(helper, pos) && click(helper, pos, 8, 8, kind.doorLift()) && open(helper, pos),
                    "Copycat cabinet did not open: " + entry.getId());
            check(entry.get().dressesOnPlainClick(stone, helper.getLevel(), at, onDoor),
                    "An open copycat cabinet should answer a block click itself: " + entry.getId());
            check(copycat.material() != null && copycat.material().is(Blocks.OAK_PLANKS), "Copycat cabinet lost its block");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void joinedCabinetsOpenTogetherAndTheEmbeddedOneIsAWholeBlock(GameTestHelper helper) {
        // two single doors hinged on their outer sides: one wide pair
        PanelBlockEntity left = place(helper, POS, CabinetKind.EMBEDDED);
        BlockPos beside = POS.east();
        PanelBlockEntity right = place(helper, beside, CabinetKind.EMBEDDED);
        PanelBlock.setDoors(helper.getLevel(), helper.absolutePos(POS), true);
        PanelBlock.setDoors(helper.getLevel(), helper.absolutePos(beside), true);
        left.setDoorStyle(DoorStyle.SINGLE_LEFT);
        right.setDoorStyle(DoorStyle.SINGLE_RIGHT);
        PanelBlock.setDoors(helper.getLevel(), helper.absolutePos(POS), false);
        // double doors side by side stay apart, and join only the same doors below them
        BlockPos apart = new BlockPos(1, 1, 3);
        place(helper, apart, CabinetKind.EMBEDDED);
        BlockPos apartBeside = apart.east();
        place(helper, apartBeside, CabinetKind.EMBEDDED);
        BlockPos apartBelow = apart.south();
        place(helper, apartBelow, CabinetKind.EMBEDDED);
        // a surface cabinet beside an embedded one is another block: they don't join
        BlockPos other = POS.west();
        place(helper, other, CabinetKind.SURFACE);

        helper.runAfterDelay(2, () -> {
            check(PanelBlock.joinedConsoles(helper.getLevel(), helper.absolutePos(POS), 16).size() == 2,
                    "Two embedded cabinets side by side did not join");
            check(PanelBlock.joinedConsoles(helper.getLevel(), helper.absolutePos(apartBeside), 16).size() == 1,
                    "Double doors joined side by side");
            check(PanelBlock.joinedConsoles(helper.getLevel(), helper.absolutePos(apart), 16).size() == 2,
                    "Like doors did not join one above the other");
            check(Math.abs(top(helper, POS) - 1.0) < 1e-6, "Shut embedded cabinet is not a whole block");
            check(left.shape().equals(CabinetKind.EMBEDDED.shape()), "Embedded cabinet shape: " + left.shape());

            check(click(helper, POS, 8, 8, CabinetKind.EMBEDDED.doorLift()), "Click on the doors was not consumed");
            check(open(helper, POS) && open(helper, beside), "Joined cabinets did not open together");
            check(!open(helper, apart) && !open(helper, other), "A cabinet that isn't joined opened too");
            // still joined once open, and shut together from the other one's rim
            check(PanelBlock.joinedConsoles(helper.getLevel(), helper.absolutePos(POS), 16).size() == 2,
                    "Opening the doors parted the cabinets");
            check(click(helper, beside, 8, 0.5, CabinetKind.EMBEDDED.rimLift()), "Click on the rim was not consumed");
            check(!open(helper, POS) && !open(helper, beside), "Joined cabinets did not shut together");
            helper.succeed();
        });
    }
}

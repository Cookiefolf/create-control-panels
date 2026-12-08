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
        return clickAs(helper, null, pos, x, y, lift);
    }

    /** The same click by a given player (with what they hold); null for a fresh one with empty hands. */
    private static boolean clickAs(GameTestHelper helper, @org.jetbrains.annotations.Nullable net.minecraft.world.entity.player.Player who,
                                   BlockPos pos, double x, double y, double lift) {
        BlockPos abs = helper.absolutePos(pos);
        BlockState state = helper.getLevel().getBlockState(abs);
        CabinetKind kind = PanelBlock.cabinetOf(state);
        Vec3 origin = Vec3.atLowerCornerOf(abs);
        Vec3 target = origin.add(PanelFaceGeometry.of(state, kind.shape()).point(x, y, lift));
        BlockHitResult hit = new BlockHitResult(target, Direction.UP, abs, false);
        //? if >=1.21 {
        var player = who != null ? who : helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        player.setPos(target.x, target.y + 1.5 - player.getEyeHeight(), target.z);
        return state.useWithoutItem(helper.getLevel(), player, hit).consumesAction();
        //?} else {
        /*var player = who != null ? who : helper.makeMockPlayer();
        player.setPos(target.x, target.y + 1.5 - player.getEyeHeight(), target.z);
        return state.use(helper.getLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND, hit).consumesAction();
        *///?}
    }

    /** What the crafting grid makes of two stacks side by side; empty if no recipe takes them. */
    private static net.minecraft.world.item.ItemStack craft(net.minecraft.server.level.ServerLevel level,
            net.minecraft.world.item.ItemStack first, net.minecraft.world.item.ItemStack second) {
        //? if >=1.21 {
        var input = net.minecraft.world.item.crafting.CraftingInput.of(2, 1, java.util.List.of(first, second));
        return level.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, level)
                .map(recipe -> recipe.value().assemble(input, level.registryAccess())).orElse(net.minecraft.world.item.ItemStack.EMPTY);
        //?} else {
        /*var input = new net.minecraft.world.inventory.TransientCraftingContainer(
                new net.minecraft.world.inventory.AbstractContainerMenu(null, -1) {
                    @Override
                    public net.minecraft.world.item.ItemStack quickMoveStack(net.minecraft.world.entity.player.Player who, int slot) {
                        return net.minecraft.world.item.ItemStack.EMPTY;
                    }

                    @Override
                    public boolean stillValid(net.minecraft.world.entity.player.Player who) {
                        return true;
                    }
                }, 2, 1);
        input.setItem(0, first);
        input.setItem(1, second);
        return level.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, level)
                .map(recipe -> recipe.assemble(input, level.registryAccess())).orElse(net.minecraft.world.item.ItemStack.EMPTY);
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
        CompoundTag press = new CompoundTag();
        press.putString(PanelEditOps.KEY_OP, PanelEditOps.OP_CLICK);
        press.putUUID("Id", toggle.id());
        press.putFloat("X", 1);
        press.putFloat("Y", 1);
        check(!PanelEditOps.apply(cabinet, press, helper.getLevel().registryAccess(), CostPayer.FREE) && !toggle.isOn(),
                "A click op worked a part through shut doors");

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
            // already dressed, a click with a block is a click like any other: shut, it opens
            BlockPos at = helper.absolutePos(pos);
            BlockHitResult onDoor = new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false);
            var stone = new net.minecraft.world.item.ItemStack(Blocks.STONE);
            check(!entry.get().dressesOnPlainClick(stone, helper.getLevel(), at, onDoor),
                    "A block click on a shut, dressed copycat cabinet would not open it: " + entry.getId());
            check(!open(helper, pos) && click(helper, pos, 8, 8, kind.doorLift()) && open(helper, pos),
                    "Copycat cabinet did not open: " + entry.getId());
            check(!entry.get().dressesOnPlainClick(stone, helper.getLevel(), at, onDoor),
                    "An open, dressed copycat cabinet should take a block click as any click: " + entry.getId());
            check(copycat.material() != null && copycat.material().is(Blocks.OAK_PLANKS), "Copycat cabinet lost its block");
        }
        helper.succeed();
    }

    /** Locks and keys: a blank is cut to a new lock, its key locks and unlocks, nothing else gets in. */
    @GameTest(template = EMPTY)
    public void aCabinetLocksWithItsKey(GameTestHelper helper) {
        PanelBlockEntity cabinet = place(helper, POS, CabinetKind.SURFACE);
        var level = helper.getLevel();
        BlockPos abs = helper.absolutePos(POS);
        PanelBlock block = (PanelBlock) cabinet.getBlockState().getBlock();
        //? if >=1.21 {
        var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        //?} else {
        /*var player = helper.makeMockPlayer();
        *///?}
        var keyItem = CCContent.KEY.get();
        var blanks = new net.minecraft.world.item.ItemStack(keyItem, 2);

        // an ordinary console takes no lock
        BlockPos consolePos = new BlockPos(3, 1, 1);
        helper.setBlock(consolePos, CCContent.CONTROL_PANEL.getDefaultState()
                .setValue(FaceAttachedHorizontalDirectionalBlock.FACE, AttachFace.FLOOR));
        check(!CCContent.CONTROL_PANEL.get().useKey(blanks, level, helper.absolutePos(consolePos), player),
                "A console without doors took a lock");

        // a blank key fits a lock and is cut to it; the other blank stays blank
        check(block.useKey(blanks, level, abs, player) && cabinet.hasLock() && !cabinet.locked(), "A blank key fitted no lock");
        check(blanks.getCount() == 1 && dev.mccastle91.createcontrolling.item.KeyItem.cut(blanks) == null,
                "The second blank should stay blank");
        var key = net.minecraft.world.item.ItemStack.EMPTY;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++)
            if (dev.mccastle91.createcontrolling.item.KeyItem.cut(player.getInventory().getItem(slot)) != null)
                key = player.getInventory().getItem(slot);
        java.util.UUID cut = cabinet.lockId();
        check(cut != null && cut.equals(dev.mccastle91.createcontrolling.item.KeyItem.cut(key)), "The cut key was not handed over");
        // a lock is never copied onto a blank
        block.useKey(blanks, level, abs, player);
        check(dev.mccastle91.createcontrolling.item.KeyItem.cut(blanks) == null && cut.equals(cabinet.lockId()),
                "A blank was cut at a cabinet that has a lock");

        // a console no longer drops when the block it stands on goes: nor does a cabinet, locked or not
        helper.setBlock(POS.below(), Blocks.AIR.defaultBlockState());
        helper.setBlock(consolePos.below(), Blocks.AIR.defaultBlockState());
        check(helper.getBlockEntity(POS) == cabinet && cabinet.hasLock()
                && helper.getBlockState(consolePos).is(CCContent.CONTROL_PANEL.get()),
                "A console dropped when the block under it was taken away");

        // the key shuts and locks; then no click, no edit and no other key opens it
        check(click(helper, POS, 8, 7.5, CabinetKind.SURFACE.doorLift()) && open(helper, POS), "The unlocked cabinet did not open");
        check(block.useKey(key, level, abs, player) && cabinet.locked() && !open(helper, POS), "The key did not lock the cabinet");
        click(helper, POS, 8, 7.5, CabinetKind.SURFACE.doorLift());
        check(!open(helper, POS), "A locked cabinet opened to a click");
        CompoundTag open = new CompoundTag();
        open.putString(PanelEditOps.KEY_OP, PanelEditOps.OP_SET_OPEN);
        open.putBoolean("Open", true);
        check(!PanelEditOps.apply(cabinet, open, level.registryAccess(), CostPayer.FREE) && !open(helper, POS),
                "A locked cabinet opened to an edit");
        check(PanelBlock.lockedAt(level, abs), "The cabinet does not count as locked");
        var wrong = new net.minecraft.world.item.ItemStack(keyItem);
        dev.mccastle91.createcontrolling.item.KeyItem.setCut(wrong, java.util.UUID.randomUUID());
        block.useKey(wrong, level, abs, player);
        check(cabinet.locked() && cut.equals(cabinet.lockId()), "Another key worked the lock");

        // without its key it breaks like obsidian, with it like any cabinet
        key = key.copy();
        player.getInventory().clearContent();
        float slow = cabinet.getBlockState().getDestroyProgress(player, level, abs);
        // put away in the inventory the key is no help; in a hand it is
        player.getInventory().setItem(20, key.copy());
        check(cabinet.getBlockState().getDestroyProgress(player, level, abs) == slow,
                "A key put away in the inventory counted as held");
        player.getInventory().clearContent();
        player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, key.copy());
        float fast = cabinet.getBlockState().getDestroyProgress(player, level, abs);
        player.getInventory().clearContent();
        check(slow > 0 && fast > slow * 5, "Breaking a locked cabinet: " + fast + " with the key, " + slow + " without");

        // a copy from the crafting grid is as good as the key
        var copy = craft(level, key.copy(), new net.minecraft.world.item.ItemStack(keyItem));
        check(copy.getCount() == 1 && cut.equals(dev.mccastle91.createcontrolling.item.KeyItem.cut(copy)),
                "Crafting a key with a blank gave " + copy);

        // a dye colours a key's bow and a copy keeps the colour; water cleans it; neither touches the cut
        var red = craft(level, copy.copy(), new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.RED_DYE));
        check(dev.mccastle91.createcontrolling.item.KeyItem.color(red) == net.minecraft.world.item.DyeColor.RED
                && cut.equals(dev.mccastle91.createcontrolling.item.KeyItem.cut(red)), "Dyeing a key gave " + red);
        var redCopy = craft(level, red.copy(), new net.minecraft.world.item.ItemStack(keyItem));
        check(dev.mccastle91.createcontrolling.item.KeyItem.color(redCopy) == net.minecraft.world.item.DyeColor.RED,
                "A copy of a red key is not red");
        var washed = craft(level, red.copy(), new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WATER_BUCKET));
        check(!washed.isEmpty() && dev.mccastle91.createcontrolling.item.KeyItem.color(washed) == null
                && cut.equals(dev.mccastle91.createcontrolling.item.KeyItem.cut(washed)), "Washing a key gave " + washed);
        check(craft(level, washed.copy(), new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WATER_BUCKET)).isEmpty(),
                "A plain key should not be washed");

        // the copy unlocks (and opens); a second cabinet takes a lock for the same key
        check(block.useKey(copy, level, abs, player) && !cabinet.locked() && open(helper, POS), "The copy did not unlock");
        BlockPos otherPos = new BlockPos(1, 1, 3);
        helper.setBlock(otherPos, CCContent.EMBEDDED_CABINET.getDefaultState()
                .setValue(FaceAttachedHorizontalDirectionalBlock.FACE, AttachFace.FLOOR));
        PanelBlockEntity other = (PanelBlockEntity) helper.getBlockEntity(otherPos);
        check(CCContent.EMBEDDED_CABINET.get().useKey(copy, level, helper.absolutePos(otherPos), player)
                && cut.equals(other.lockId()), "A cut key did not fit a lock keyed to itself");

        // the lock travels with the cabinet as an item
        check(block.useKey(copy, level, abs, player) && cabinet.locked(), "The cabinet did not lock again");
        var item = new net.minecraft.world.item.ItemStack(block);
        cabinet.writeToItem(item);
        helper.setBlock(POS, Blocks.AIR.defaultBlockState());
        PanelBlockEntity again = place(helper, POS, CabinetKind.SURFACE);
        //? if >=1.21 {
        again.applyComponentsFromItemStack(item);
        net.minecraft.world.item.BlockItem.updateCustomBlockEntityTag(level, null, abs, item);
        //?} else {
        /*net.minecraft.world.item.BlockItem.updateCustomBlockEntityTag(level, null, abs, item);
        *///?}
        again = (PanelBlockEntity) helper.getBlockEntity(POS);
        check(again.locked() && cut.equals(again.lockId()), "A locked cabinet set down again was not locked");

        // unlocked, a sneak-click with the key takes the lock out
        check(block.useKey(copy, level, abs, player) && !again.locked(), "The cabinet set down again did not unlock");
        player.setShiftKeyDown(true);
        check(block.useKey(copy, level, abs, player) && !again.hasLock(), "The lock was not taken out");
        helper.succeed();
    }

    /** The Key Ring: keys go on it through its menu, it works locks, and worn it opens what its keys fit. */
    @GameTest(template = EMPTY)
    public void aKeyRingCarriesKeys(GameTestHelper helper) {
        PanelBlockEntity cabinet = place(helper, POS, CabinetKind.SURFACE);
        var level = helper.getLevel();
        BlockPos abs = helper.absolutePos(POS);
        PanelBlock block = (PanelBlock) cabinet.getBlockState().getBlock();
        //? if >=1.21 {
        var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        //?} else {
        /*var player = helper.makeMockPlayer();
        *///?}
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        var key = new net.minecraft.world.item.ItemStack(CCContent.KEY.get());
        check(block.useKey(key, level, abs, player) && cabinet.hasLock(), "The key fitted no lock");
        java.util.UUID cut = cabinet.lockId();

        // the ring in the hand, opened: its slots take keys and nothing else, and the ring holds what they hold
        var ring = new net.minecraft.world.item.ItemStack(CCContent.KEY_RING.get());
        player.setItemInHand(hand, ring);
        var menu = new dev.mccastle91.createcontrolling.item.KeyRingMenu(CCContent.KEY_RING_MENU.get(), 1, player.getInventory(), hand);
        check(!menu.getSlot(0).mayPlace(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK))
                && menu.getSlot(0).mayPlace(key), "The ring's slots should take keys only");
        check(!dev.mccastle91.createcontrolling.item.KeyItem.holds(player, cut), "An empty ring counted as the key");
        menu.getSlot(3).set(key.copy());
        check(dev.mccastle91.createcontrolling.item.KeyRingItem.holds(ring, cut, level.registryAccess())
                && dev.mccastle91.createcontrolling.item.KeyRingItem.count(ring, level.registryAccess()) == 1,
                "The key put on the ring is not on the ring");
        check(dev.mccastle91.createcontrolling.item.KeyItem.holds(player, cut), "A key on a ring in the hand should count as held");
        // the open ring stays in its hand
        int heldSlot = -1;
        for (int i = 0; i < menu.slots.size(); i++)
            if (menu.getSlot(i).getItem() == ring)
                heldSlot = i;
        check(heldSlot >= 0 && !menu.getSlot(heldSlot).mayPickup(player), "The open ring could be taken out of its hand");
        menu.removed(player);

        // the ring locks and unlocks like the key on it, and takes no lock out
        check(block.useKey(ring, level, abs, player) && cabinet.locked(), "The ring did not lock the cabinet");
        check(block.useKey(ring, level, abs, player) && !cabinet.locked() && open(helper, POS), "The ring did not unlock the cabinet");
        player.setShiftKeyDown(true);
        block.useKey(ring, level, abs, player);
        player.setShiftKeyDown(false);
        check(cabinet.hasLock(), "A ring took the lock out");
        if (!cabinet.locked())
            block.useKey(ring, level, abs, player);
        check(cabinet.locked() && !open(helper, POS), "The cabinet should be locked and shut again");

        // a ring with other keys is refused
        var stranger = new net.minecraft.world.item.ItemStack(CCContent.KEY_RING.get());
        var other = new net.minecraft.world.item.ItemStack(CCContent.KEY.get());
        dev.mccastle91.createcontrolling.item.KeyItem.setCut(other, java.util.UUID.randomUUID());
        dev.mccastle91.createcontrolling.item.KeyRingItem.setKeys(stranger, java.util.List.of(other), level.registryAccess());
        block.useKey(stranger, level, abs, player);
        check(cabinet.locked(), "A ring without the key unlocked the cabinet");

        // in the off hand the ring opens the locked cabinet to a plain click, and leaves it locked
        player.setItemInHand(hand, net.minecraft.world.item.ItemStack.EMPTY);
        player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, ring);
        check(clickAs(helper, player, POS, 8, 7.5, CabinetKind.SURFACE.doorLift()) && open(helper, POS) && cabinet.locked(),
                "A ring in the off hand did not open the cabinet its key fits");
        player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, net.minecraft.world.item.ItemStack.EMPTY);
        PanelBlock.setDoors(level, abs, false);
        // put away in the inventory it opens nothing
        player.getInventory().setItem(20, ring);
        clickAs(helper, player, POS, 8, 7.5, CabinetKind.SURFACE.doorLift());
        check(!open(helper, POS), "A ring put away in the inventory opened a locked cabinet");
        player.getInventory().clearContent();

        // worn (as in a Curios slot), the ring opens a locked cabinet to a plain click and leaves it locked
        player.setItemInHand(hand, net.minecraft.world.item.ItemStack.EMPTY);
        click(helper, POS, 8, 7.5, CabinetKind.SURFACE.doorLift());
        check(!open(helper, POS), "A locked cabinet opened to someone with no key");
        var before = dev.mccastle91.createcontrolling.item.KeyItem.worn;
        try {
            dev.mccastle91.createcontrolling.item.KeyItem.worn = who -> java.util.List.of(ring);
            check(click(helper, POS, 8, 7.5, CabinetKind.SURFACE.doorLift()) && open(helper, POS) && cabinet.locked(),
                    "A worn ring did not open the cabinet its key fits");
        } finally {
            dev.mccastle91.createcontrolling.item.KeyItem.worn = before;
        }
        helper.succeed();
    }

    /** The key switch: an ordinary console's one lockable part, worked by the key that sits in it. */
    @GameTest(template = EMPTY)
    public void aKeySwitchTurnsOnlyForItsKey(GameTestHelper helper) {
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++)
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE.defaultBlockState());
        helper.setBlock(POS, CCContent.CONTROL_PANEL.getDefaultState()
                .setValue(FaceAttachedHorizontalDirectionalBlock.FACE, AttachFace.FLOOR));
        PanelBlockEntity console = (PanelBlockEntity) helper.getBlockEntity(POS);
        var part = PanelElements.KEY_SWITCH.create();
        part.setPos(7, 7);
        console.getLayout().addElement(part);
        console.markLayoutChanged();
        //? if >=1.21 {
        var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        //?} else {
        /*var player = helper.makeMockPlayer();
        *///?}
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;

        var keyItem = CCContent.KEY.get();
        var off = net.minecraft.world.InteractionHand.OFF_HAND;
        var empty = net.minecraft.world.item.ItemStack.EMPTY;
        part.setPaid(java.util.List.of(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.LEVER),
                new net.minecraft.world.item.ItemStack(keyItem)));

        // a new switch has its key in it: anyone turns it, a computer too
        check(part.keyIn() && console.clickElement(part.id(), 0, 1, 1, false, player) && part.isOn(),
                "A new key switch did not turn");
        check(part.operate(0) && !part.isOn() && part.operate(15) && part.isOn(), "A computer did not set a key switch with its key in");
        // a sneak-click takes the key out, cut to the switch; the switch stays as it was left
        part.setColor(net.minecraft.world.item.DyeColor.LIME);
        check(console.clickElement(part.id(), 0, 1, 1, true, player) && !part.keyIn() && part.isOn()
                && dev.mccastle91.createcontrolling.item.KeyItem.color(player.getItemInHand(hand)) == net.minecraft.world.item.DyeColor.LIME
                && part.wants(player.getItemInHand(hand), helper.getLevel().registryAccess())
                && part.cut() != null && part.cut().equals(dev.mccastle91.createcontrolling.item.KeyItem.cut(player.getItemInHand(hand))),
                "A sneak-click did not hand over the switch's key");
        check(part.paid().size() == 1 && part.paid().get(0).is(net.minecraft.world.item.Items.LEVER),
                "With its key out a key switch should give back only its lever");
        var key = player.getItemInHand(hand);
        // without the key nothing turns it: no hand, no other key, no blank, no computer
        player.setItemInHand(hand, empty);
        check(!console.clickElement(part.id(), 0, 1, 1, false, player) && !console.clickElement(part.id(), 1, 1, false)
                && !part.operate(0) && part.isOn() && !part.keyIn(), "A key switch turned without its key");
        var other = new net.minecraft.world.item.ItemStack(keyItem);
        dev.mccastle91.createcontrolling.item.KeyItem.setCut(other, java.util.UUID.randomUUID());
        player.setItemInHand(hand, other);
        check(!console.clickElement(part.id(), 0, 1, 1, false, player) && !part.keyIn(), "Another key went into the switch");
        player.setItemInHand(hand, new net.minecraft.world.item.ItemStack(keyItem));
        check(!console.clickElement(part.id(), 0, 1, 1, false, player) && !part.keyIn(), "A blank key went into the switch");
        check(!part.wants(other, helper.getLevel().registryAccess()), "A switch should not want another key");
        // its key in the off hand: the click takes it in, and does not turn the switch
        player.setItemInHand(hand, empty);
        player.setItemInHand(off, key);
        check(console.clickElement(part.id(), 0, 1, 1, false, player) && part.keyIn() && part.isOn()
                && player.getItemInHand(off).isEmpty(),
                "The switch did not take its key from the off hand");
        check(part.paid().size() == 2, "With its key in a key switch should give back a lever and a key");
        check(console.clickElement(part.id(), 0, 1, 1, false, player) && !part.isOn(), "The switch did not turn with its key back in");
        // saved and loaded it is the same switch, and its key comes out in the part's colour
        var copy = dev.mccastle91.createcontrolling.panel.PanelLayout.load(
                console.getLayout().save(helper.getLevel().registryAccess()), helper.getLevel().registryAccess());
        check(copy.elementById(part.id()).orElse(null) instanceof dev.mccastle91.createcontrolling.panel.element.KeySwitchElement saved
                && part.cut().equals(saved.cut()) && saved.keyIn(),
                "The switch forgot its key");
        part.setColor(net.minecraft.world.item.DyeColor.BLUE);
        check(console.clickElement(part.id(), 0, 1, 1, true, player)
                && dev.mccastle91.createcontrolling.item.KeyItem.color(player.getItemInHand(hand)) == net.minecraft.world.item.DyeColor.BLUE,
                "The key did not come out in the part's colour");
        // off a Key Ring in the hand
        var ring = new net.minecraft.world.item.ItemStack(CCContent.KEY_RING.get());
        dev.mccastle91.createcontrolling.item.KeyRingItem.setKeys(ring, java.util.List.of(other, player.getItemInHand(hand)),
                helper.getLevel().registryAccess());
        player.setItemInHand(hand, ring);
        check(console.clickElement(part.id(), 0, 1, 1, false, player) && part.keyIn()
                && dev.mccastle91.createcontrolling.item.KeyRingItem.count(ring, helper.getLevel().registryAccess()) == 1,
                "The switch did not take its key off the ring");
        // a cut key is never spent as a part's material; a blank is
        var line = dev.mccastle91.createcontrolling.panel.ComponentCosts.costOf(PanelElements.KEY_SWITCH);
        if (!line.isEmpty())
            check(line.stream().anyMatch(cost -> cost.matches(new net.minecraft.world.item.ItemStack(keyItem)))
                    && line.stream().noneMatch(cost -> cost.matches(other)), "A key switch should cost a blank key, never a cut one");
        // drawn on a blueprint it is a new switch with a new key
        part.renew();
        check(part.keyIn() && part.cut() == null && !part.isOn(), "A drawn key switch should be a new one");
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

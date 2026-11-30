//? if forge {
/*package dev.mccastle91.createcontrolling.gametest;

import dev.mccastle91.createcontrolling.CreateControlling;
import dev.mccastle91.createcontrolling.compat.drivebysable.CableChannels;
import dev.mccastle91.createcontrolling.compat.drivebywire.ConsoleWires;
import dev.mccastle91.createcontrolling.compat.drivebywire.DriveByWireCompat;
import dev.mccastle91.createcontrolling.panel.CostPayer;
import dev.mccastle91.createcontrolling.panel.PanelBlockEntity;
import dev.mccastle91.createcontrolling.panel.PanelEditOps;
import dev.mccastle91.createcontrolling.panel.element.KnobElement;
import dev.mccastle91.createcontrolling.panel.element.LampElement;
import dev.mccastle91.createcontrolling.panel.element.PanelElement;
import dev.mccastle91.createcontrolling.panel.element.PanelElements;
import dev.mccastle91.createcontrolling.registry.CCContent;
import edn.stratodonut.drivebywire.wire.MultiChannelWireSource;
import edn.stratodonut.drivebywire.wire.ShipWireNetworkManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.joml.Vector3d;
import org.valkyrienskies.core.api.ships.LoadedServerShip;
import org.valkyrienskies.core.api.ships.ServerShip;
import org.valkyrienskies.mod.common.VSGameUtilsKt;
import org.valkyrienskies.mod.common.assembly.ShipAssembler;

import java.util.Set;

/^*
 * Console parts on Drive-By-Wire's real wire network, on a real Valkyrien
 * Skies ship in a running server. These only mean something with both on the
 * dev runtime: gradlew :1.20.1-forge:runGametest -Pships (add -PoldWires for
 * Drive-By-Wire 0.1.0). Without them they pass at once.
 ^/
@GameTestHolder(CreateControlling.MOD_ID)
@PrefixGameTestTemplate(false)
public class WireGameTests {

    private static final String EMPTY = "empty";

    private static boolean absent(GameTestHelper helper) {
        if (ModList.get().isLoaded(DriveByWireCompat.MOD_ID))
            return false;
        helper.succeed();
        return true;
    }

    /^* With Drive-By-Wire installed the console blocks are the ones its wire tool recognises. ^/
    @GameTest(template = EMPTY)
    public void consolesRegisterAsWireSources(GameTestHelper helper) {
        if (absent(helper))
            return;
        OnAShip.blocksAreSources();
        helper.succeed();
    }

    /^*
     * A knob without a frequency, wired to a lamp without one on another
     * console of the same ship and to a plain block face: both follow the
     * knob. A second click takes the lamp's wire away and frees its input;
     * deleting the knob drops its wires.
     ^/
    @GameTest(template = EMPTY)
    public void knobWireDrivesLampAndBlockFace(GameTestHelper helper) {
        if (absent(helper))
            return;
        new OnAShip(helper).run();
    }

    /^*
     * Everything that names Drive-By-Wire's and Valkyrien Skies' classes, kept
     * out of the test class itself: the game looks through that one's methods
     * to find the tests, which fails on a signature whose class is not there.
     ^/
    private static final class OnAShip {

        private static final BlockPos HULL_A = new BlockPos(2, 2, 3);
        private static final BlockPos HULL_B = new BlockPos(3, 2, 3);
        private static final BlockPos HULL_C = new BlockPos(4, 2, 3);
        private static final BlockPos CONTROLS = new BlockPos(2, 3, 3);
        private static final BlockPos LAMPS = new BlockPos(4, 3, 3);

        private final GameTestHelper helper;
        private final ServerLevel level;
        private final KnobElement knob = PanelElements.KNOB.create();
        private final LampElement lamp = PanelElements.LAMP.create();
        private String knobChannel;
        private BlockPos source;
        private BlockPos sink;
        private BlockPos face;
        private PanelBlockEntity controls;
        private PanelBlockEntity lamps;

        OnAShip(GameTestHelper helper) {
            this.helper = helper;
            this.level = helper.getLevel();
        }

        static void blocksAreSources() {
            for (Block block : new Block[] { CCContent.CONTROL_PANEL.get(), CCContent.COPYCAT_CONTROL_PANEL.get() })
                if (!(block instanceof MultiChannelWireSource))
                    throw new GameTestAssertException(block + " is not a wire source");
        }

        void run() {
            for (BlockPos hull : new BlockPos[] { HULL_A, HULL_B, HULL_C })
                helper.setBlock(hull, Blocks.STONE.defaultBlockState());
            place(CONTROLS, knob);
            place(LAMPS, lamp);

            helper.startSequence()
                    .thenExecuteAfter(2, this::assemble)
                    // a ship takes a tick or two to count as loaded, and wires want a loaded one
                    .thenWaitUntil(this::network)
                    .thenExecute(this::wire)
                    .thenWaitUntil(() -> {
                        expectLamp(11);
                        expectFace(11);
                    })
                    .thenExecute(() -> controls.setSignal(knob.id(), 4))
                    .thenWaitUntil(() -> {
                        expectLamp(4);
                        expectFace(4);
                    })
                    // the same click again takes the wire away
                    .thenExecute(() -> {
                        expect(ConsoleWires.Result.DISCONNECTED, ConsoleWires.toggleSink(level, source, knobChannel, sink, lamp.id()));
                        if (lamps.hasSavedIntegrationData(ConsoleWires.DATA_KEY)
                                && !lamps.savedIntegrationData(ConsoleWires.DATA_KEY).isEmpty())
                            throw new GameTestAssertException("The lamp's input was not freed");
                    })
                    .thenExecuteAfter(2, () -> expectLamp(0))
                    .thenExecute(() -> expect(ConsoleWires.Result.CONNECTED,
                            ConsoleWires.toggleSink(level, source, knobChannel, sink, lamp.id())))
                    // a wire run from a control that is already set carries its value at once
                    .thenWaitUntil(() -> expectLamp(4))
                    .thenExecute(() -> {
                        CompoundTag op = new CompoundTag();
                        op.putString(PanelEditOps.KEY_OP, PanelEditOps.OP_DELETE);
                        op.putUUID("Id", knob.id());
                        if (!PanelEditOps.apply(controls, op, level.registryAccess(), CostPayer.FREE))
                            throw new GameTestAssertException("Knob not deleted");
                    })
                    .thenWaitUntil(() -> {
                        expectLamp(0);
                        var fromSource = network().getNetwork().get(source.asLong());
                        if (fromSource != null && fromSource.containsKey(knobChannel))
                            throw new GameTestAssertException("The deleted knob's wires are still there");
                    })
                    .thenExecute(() -> {
                        for (BlockPos pos : new BlockPos[] { source, sink, source.below(), sink.below(), face })
                            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                    })
                    .thenSucceed();
        }

        private void place(BlockPos pos, PanelElement element) {
            helper.setBlock(pos, CCContent.CONTROL_PANEL.getDefaultState()
                    .setValue(FaceAttachedHorizontalDirectionalBlock.FACE, AttachFace.FLOOR));
            if (!(helper.getBlockEntity(pos) instanceof PanelBlockEntity console))
                throw new GameTestAssertException("Panel block entity missing at " + pos);
            console.getLayout().addElement(element);
            console.markLayoutChanged();
        }

        private void assemble() {
            ServerShip ship = ShipAssembler.assembleToShip(level, Set.of(
                    helper.absolutePos(HULL_A), helper.absolutePos(HULL_B), helper.absolutePos(HULL_C),
                    helper.absolutePos(CONTROLS), helper.absolutePos(LAMPS)), 1.0);
            ship.setStatic(true);
            source = aboard(ship, CONTROLS);
            sink = aboard(ship, LAMPS);
            face = aboard(ship, HULL_B);
            if (!(level.getBlockEntity(source) instanceof PanelBlockEntity a)
                    || !(level.getBlockEntity(sink) instanceof PanelBlockEntity b))
                throw new GameTestAssertException("The consoles are not on the ship at " + source + " and " + sink);
            controls = a;
            lamps = b;
            knobChannel = CableChannels.of(controls.getLayout(), knob.id());
            if (knobChannel == null)
                throw new GameTestAssertException("The knob aboard has no channel");
        }

        private void wire() {
            expect(ConsoleWires.Result.CONNECTED, ConsoleWires.toggleSink(level, source, knobChannel, sink, lamp.id()));
            var toFace = ShipWireNetworkManager.createConnection(level, source, face, Direction.UP, knobChannel);
            if (!toFace.isSuccess())
                throw new GameTestAssertException("Knob to block face wire refused: " + toFace);
            if (!controls.setSignal(knob.id(), 11))
                throw new GameTestAssertException("Knob could not be set");
        }

        private BlockPos aboard(ServerShip ship, BlockPos relative) {
            BlockPos world = helper.absolutePos(relative);
            Vector3d centre = ship.getWorldToShip().transformPosition(
                    new Vector3d(world.getX() + 0.5, world.getY() + 0.5, world.getZ() + 0.5));
            return BlockPos.containing(centre.x, centre.y, centre.z);
        }

        private ShipWireNetworkManager network() {
            LoadedServerShip ship = VSGameUtilsKt.getShipObjectManagingPos(level, source);
            if (ship == null)
                throw new GameTestAssertException("No loaded ship at " + source);
            return ShipWireNetworkManager.getOrCreate(ship);
        }

        private static void expect(ConsoleWires.Result wanted, ConsoleWires.Outcome outcome) {
            if (outcome.result() != wanted)
                throw new GameTestAssertException("Expected " + wanted + ", got " + outcome.result() + " " + outcome.detail());
        }

        private void expectLamp(int strength) {
            PanelElement now = lamps.getLayout().elementById(lamp.id()).orElseThrow();
            if (now.displayStrength() != strength)
                throw new GameTestAssertException("Expected the wired lamp at " + strength + ", shows " + now.displayStrength());
        }

        private void expectFace(int strength) {
            int onFace = network().getSignalAt(face, Direction.UP);
            if (onFace != strength)
                throw new GameTestAssertException("Expected " + strength + " on the wired block face, got " + onFace);
        }
    }
}
*///?}

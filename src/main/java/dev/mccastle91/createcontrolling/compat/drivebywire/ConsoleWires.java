//? if forge {
/*package dev.mccastle91.createcontrolling.compat.drivebywire;

import dev.mccastle91.createcontrolling.compat.drivebysable.CableChannels;
import dev.mccastle91.createcontrolling.panel.ConsolePicker;
import dev.mccastle91.createcontrolling.panel.PanelBlockEntity;
import dev.mccastle91.createcontrolling.panel.element.PanelElement;
import dev.mccastle91.createcontrolling.util.BlockSpace;
import dev.mccastle91.createcontrolling.util.McCompat;
import edn.stratodonut.drivebywire.wire.ShipWireNetworkManager;
import edn.stratodonut.drivebywire.wire.graph.WireNetworkNode.WireNetworkSink;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.valkyrienskies.core.api.ships.LoadedServerShip;
import org.valkyrienskies.mod.common.VSGameUtilsKt;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/^*
 * Console parts on Drive-By-Wire's wire network, which lives on Valkyrien
 * Skies ships. As with Drive-By-Sable's cables (see compat/drivebysable), a
 * control is a source that puts whatever it sends on a channel named like the
 * part, and a lamp, meter or nixie is a sink that shows the stronger of its
 * wire and its frequency; neither needs a frequency.
 *
 * <p>Sources fit Drive-By-Wire as it is: a block has channels. Sinks do not:
 * it knows only the six faces of a block as places a wire can end. So a
 * console lends each wired lamp or meter one of its six faces, an "input",
 * and remembers which part has which (saved with the console); the wire is a
 * real Drive-By-Wire connection to that face, and the part shows what arrives
 * there. A console therefore takes wires on at most six of its parts.
 ^/
public final class ConsoleWires {

    /^* The key of what a console saves for this integration: its inputs, face name to part id. ^/
    public static final String DATA_KEY = "drivebywire";

    /^* Drive-By-Wire's channel of a block that has none of its own. ^/
    static final String WORLD_CHANNEL = "world";

    /^* How often every control's value is put on its channel again, in ticks (see {@link #pushSources}). ^/
    private static final int RESEND_TICKS = 20;

    // What the wire tool asks while a console is its source; filled in by WireClient on a client
    public static BiFunction<String, Boolean, String> CLIENT_NEXT = (current, forward) -> WORLD_CHANNEL;
    public static Supplier<List<String>> CLIENT_CHANNELS = List::of;
    public static BooleanSupplier CLIENT_FRESH = () -> false;

    /^* The channel each part went by when this console was last brought in step; server only. ^/
    private final Map<UUID, String> known = new HashMap<>();

    /^* Consoles whose layout was (re)connected since the last tick. ^/
    private static final Set<PanelBlockEntity> pending = new LinkedHashSet<>();

    /^* Every console in a loaded chunk of a server. ^/
    private static final Set<PanelBlockEntity> live = Collections.newSetFromMap(new WeakHashMap<>());

    private static int ticks;

    private ConsoleWires() {
    }

    // --- Reading a console ---------------------------------------------------

    @Nullable
    static PanelBlockEntity console(Level level, BlockPos pos) {
        return level != null && level.getBlockEntity(pos) instanceof PanelBlockEntity console ? console : null;
    }

    /^* The channels of a console's controls, in layout order. ^/
    static List<String> sourceChannels(Level level, BlockPos pos) {
        PanelBlockEntity console = console(level, pos);
        if (console == null)
            return List.of();
        List<String> channels = new ArrayList<>();
        CableChannels.of(console.getLayout()).forEach((channel, element) -> {
            if (element.isTransmitter())
                channels.add(channel);
        });
        return channels;
    }

    /^* The wirable part under the player's crosshair, or null on the bare face. ^/
    @Nullable
    static PanelElement aimed(Level level, BlockPos pos, Player player) {
        PanelBlockEntity console = console(level, pos);
        if (console == null || player == null)
            return null;
        Vec3 origin = Vec3.atLowerCornerOf(pos);
        Vec3 eye = BlockSpace.eye(level, pos, player).subtract(origin);
        Vec3 direction = BlockSpace.direction(level, pos, player.getLookAngle());
        // through the point the crosshair rests on, as a click on the console is read (see PanelBlock#interact)
        HitResult hit = player.pick(McCompat.blockReach(player) + 1, 1f, false);
        if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK
                && blockHit.getBlockPos().equals(pos))
            direction = BlockSpace.point(level, pos, hit.getLocation()).subtract(origin).subtract(eye);
        return ConsolePicker.pick(console.getBlockState(), console.shape(), console.getLayout(), eye, direction,
                        CableChannels::wirable)
                .map(ConsolePicker.Pick::element).orElse(null);
    }

    // --- Drive-By-Wire's network ---------------------------------------------

    /^* The wire network of the ship a block is on; null off a ship, or on one nothing was ever wired on. ^/
    @Nullable
    private static ShipWireNetworkManager network(Level level, BlockPos pos) {
        return VSGameUtilsKt.getShipObjectManagingPos(level, pos) instanceof LoadedServerShip ship
                ? ShipWireNetworkManager.get(ship).orElse(null) : null;
    }

    private static boolean connected(Level level, BlockPos source, String channel, BlockPos sink, Direction input) {
        ShipWireNetworkManager network = network(level, source);
        if (network == null)
            return false;
        Map<String, Set<WireNetworkSink>> channels = network.getNetwork().get(source.asLong());
        Set<WireNetworkSink> sinks = channels == null ? null : channels.get(channel);
        return sinks != null && sinks.contains(new WireNetworkSink(sink, input));
    }

    /^* One wire that ends on a face: where it starts and on which channel. ^/
    private record Incoming(BlockPos source, String channel) {
    }

    /^* The wires from this ship's own sources that end on a face. ^/
    private static List<Incoming> into(Level level, BlockPos sink, Direction input) {
        ShipWireNetworkManager network = network(level, sink);
        if (network == null)
            return List.of();
        WireNetworkSink end = new WireNetworkSink(sink, input);
        List<Incoming> incoming = new ArrayList<>();
        network.getNetwork().forEach((source, channels) -> channels.forEach((channel, sinks) -> {
            if (sinks.contains(end))
                incoming.add(new Incoming(BlockPos.of(source), channel));
        }));
        return incoming;
    }

    private static void dropInto(Level level, BlockPos sink, Direction input) {
        for (Incoming wire : into(level, sink, input))
            ShipWireNetworkManager.removeConnection(level, wire.source(), sink, input, wire.channel());
    }

    private static void dropSource(Level level, BlockPos source, String channel, @Nullable String movedTo) {
        ShipWireNetworkManager network = network(level, source);
        if (network == null)
            return;
        Map<String, Set<WireNetworkSink>> channels = network.getNetwork().get(source.asLong());
        Set<WireNetworkSink> sinks = channels == null ? null : channels.get(channel);
        if (sinks == null)
            return;
        for (WireNetworkSink sink : new ArrayList<>(sinks)) {
            BlockPos end = BlockPos.of(sink.getPosition());
            Direction face = Direction.from3DDataValue(sink.getDirection());
            ShipWireNetworkManager.removeConnection(level, source, end, face, channel);
            if (movedTo != null)
                ShipWireNetworkManager.createConnection(level, source, end, face, movedTo);
        }
    }

    // --- Inputs: which part has which face -----------------------------------

    @Nullable
    private static Direction inputOf(CompoundTag inputs, UUID part) {
        for (Direction face : Direction.values())
            if (inputs.hasUUID(face.getName()) && inputs.getUUID(face.getName()).equals(part))
                return face;
        return null;
    }

    @Nullable
    private static Direction freeInput(CompoundTag inputs) {
        for (Direction face : Direction.values())
            if (!inputs.hasUUID(face.getName()))
                return face;
        return null;
    }

    private static void release(PanelBlockEntity console, CompoundTag inputs, Direction face) {
        inputs.remove(face.getName());
        console.setChanged();
    }

    // --- Wiring a lamp or meter (the wire tool's click, see WireClient) ------

    public enum Result {
        CONNECTED, DISCONNECTED, NO_SUCH_PART, NO_FREE_INPUT, REFUSED
    }

    /^* What became of a click, with Drive-By-Wire's own words if it refused. ^/
    public record Outcome(Result result, String detail) {
    }

    /^*
     * Runs a wire from a source's channel to a lamp or meter, or takes that
     * very wire away again if it is there, as a second click with the wire
     * tool does on a block face.
     ^/
    public static Outcome toggleSink(ServerLevel level, BlockPos source, String channel, BlockPos sinkPos, UUID part) {
        PanelBlockEntity console = console(level, sinkPos);
        PanelElement element = console == null ? null : console.getLayout().elementById(part).orElse(null);
        if (element == null || !element.isReceiver())
            return new Outcome(Result.NO_SUCH_PART, "");
        CompoundTag inputs = console.savedIntegrationData(DATA_KEY);
        Direction input = inputOf(inputs, part);

        if (input != null && connected(level, source, channel, sinkPos, input)) {
            ShipWireNetworkManager.removeConnection(level, source, sinkPos, input, channel);
            if (into(level, sinkPos, input).isEmpty()) {
                release(console, inputs, input);
                console.setWiredSignal(part, 0);
            }
            readSinks(console, level);
            return new Outcome(Result.DISCONNECTED, "");
        }

        boolean lent = input == null;
        if (lent) {
            input = freeInput(inputs);
            if (input == null)
                return new Outcome(Result.NO_FREE_INPUT, "");
            inputs.putUUID(input.getName(), part);
            console.setChanged();
        }
        ShipWireNetworkManager.CONNECTION_RESULT made =
                ShipWireNetworkManager.createConnection(level, source, sinkPos, input, channel);
        if (!made.isSuccess()) {
            if (lent)
                release(console, inputs, input);
            return new Outcome(Result.REFUSED, made.getDescription());
        }
        // a wire carries nothing until its source next changes: send what a console's control holds now
        PanelBlockEntity from = console(level, source);
        if (from != null)
            pushSources(from, level);
        readSinks(console, level);
        return new Outcome(Result.CONNECTED, "");
    }

    // --- Keeping the wire network and the console in step --------------------

    /^* A control's signal changed: its channel carries the new one. ^/
    static void signalChanged(PanelBlockEntity console, PanelElement element, int strength) {
        if (!element.isTransmitter() || !(console.getLevel() instanceof ServerLevel level))
            return;
        String channel = CableChannels.of(console.getLayout(), element.id());
        if (channel != null)
            ShipWireNetworkManager.trySetSignalAt(level, console.getBlockPos(), channel, strength);
    }

    /^*
     * A console loaded or its layout changed. Bringing the wires in step
     * waits for the tick: this is also called while a chunk is loading, when
     * wires must not reach into other blocks yet.
     ^/
    static void layoutReady(PanelBlockEntity console) {
        pending.add(console);
    }

    static void tick() {
        ticks++;
        if (!pending.isEmpty()) {
            List<PanelBlockEntity> consoles = new ArrayList<>(pending);
            pending.clear();
            for (PanelBlockEntity console : consoles)
                if (inWorld(console)) {
                    live.add(console);
                    console.integrationData(ConsoleWires.class, ignored -> new ConsoleWires())
                            .sync(console, (ServerLevel) console.getLevel());
                }
        }
        for (PanelBlockEntity console : new ArrayList<>(live)) {
            if (!inWorld(console)) {
                live.remove(console);
                continue;
            }
            ServerLevel level = (ServerLevel) console.getLevel();
            readSinks(console, level);
            if (ticks % RESEND_TICKS == 0)
                pushSources(console, level);
        }
    }

    static void forget() {
        pending.clear();
        live.clear();
    }

    private static boolean inWorld(PanelBlockEntity console) {
        return !console.isRemoved() && console.getLevel() instanceof ServerLevel level
                && level.isLoaded(console.getBlockPos()) && level.getBlockEntity(console.getBlockPos()) == console;
    }

    /^* Shows on every wired lamp and meter what arrives at its input. ^/
    private static void readSinks(PanelBlockEntity console, ServerLevel level) {
        if (!console.hasSavedIntegrationData(DATA_KEY))
            return;
        CompoundTag inputs = console.savedIntegrationData(DATA_KEY);
        ShipWireNetworkManager network = network(level, console.getBlockPos());
        for (Direction face : Direction.values()) {
            if (!inputs.hasUUID(face.getName()))
                continue;
            int signal = network == null ? 0 : network.getSignalAt(console.getBlockPos(), face);
            console.setWiredSignal(inputs.getUUID(face.getName()), Mth.clamp(signal, 0, 15));
        }
    }

    /^*
     * Puts every control's value on its channel. Drive-By-Wire hands a value
     * on only when it is set, so a wire run from a switch that is already on
     * would stay dead until the switch moved; setting an unchanged value costs
     * it a map lookup.
     ^/
    private static void pushSources(PanelBlockEntity console, ServerLevel level) {
        BlockPos pos = console.getBlockPos();
        ShipWireNetworkManager network = network(level, pos);
        if (network == null || !network.getNetwork().containsKey(pos.asLong()))
            return;
        CableChannels.of(console.getLayout()).forEach((channel, element) -> {
            if (element.isTransmitter())
                network.setSource(level, pos, channel, PanelBlockEntity.signalOf(element));
        });
    }

    private void sync(PanelBlockEntity console, ServerLevel level) {
        BlockPos pos = console.getBlockPos();
        Map<UUID, String> current = new HashMap<>();
        CableChannels.of(console.getLayout()).forEach((channel, element) -> current.put(element.id(), channel));

        // Only what this console itself had a moment ago is ever dropped: a
        // console that has just appeared (placed, loaded, moved onto a ship)
        // may not have its parts yet, and its wires must outlast that
        boolean hadParts = !known.isEmpty();
        known.forEach((id, channel) -> {
            String now = current.get(id);
            if (now == null)
                dropSource(level, pos, channel, null);
            // a part whose channel changed (see CableChannels: only on a clash of codes) keeps its wires
            else if (!now.equals(channel))
                dropSource(level, pos, channel, now);
        });
        known.clear();
        known.putAll(current);

        // an input whose lamp or meter is gone is free again, and the wires that ended there go
        if (hadParts && console.hasSavedIntegrationData(DATA_KEY)) {
            CompoundTag inputs = console.savedIntegrationData(DATA_KEY);
            for (Direction face : Direction.values())
                if (inputs.hasUUID(face.getName()) && !current.containsKey(inputs.getUUID(face.getName()))) {
                    dropInto(level, pos, face);
                    release(console, inputs, face);
                }
        }

        pushSources(console, level);
        readSinks(console, level);
    }

    /^* The block is gone (broken or replaced): its wires go with it, both ways. ^/
    static void consoleRemoved(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel))
            return;
        ShipWireNetworkManager.removeAllFromSource(level, pos);
        for (Direction face : Direction.values())
            dropInto(level, pos, face);
    }
}
*///?}

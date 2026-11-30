//? if forge {
/*package dev.mccastle91.createcontrolling.compat.drivebywire;

import dev.mccastle91.createcontrolling.compat.drivebysable.CableChannels;
import dev.mccastle91.createcontrolling.network.CCNetwork;
import dev.mccastle91.createcontrolling.network.WireSinkPayload;
import dev.mccastle91.createcontrolling.panel.PanelBlockEntity;
import dev.mccastle91.createcontrolling.panel.element.PanelElement;
import edn.stratodonut.drivebywire.client.ClientWireNetworkHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Field;
import java.util.List;

/^*
 * The client's half of the Drive-By-Wire integration: what the wire tool is
 * told while a console is its source, and the click that ends a wire on a
 * lamp or meter.
 *
 * <p>Drive-By-Wire keeps the tool's state (the selected source, the current
 * channel) in fields of its client handler that nothing hands out, and asks a
 * source block for its channels without saying where the block is. The fields
 * are read by reflection; if a later Drive-By-Wire renames them, a console
 * still works as a source, from the console under the crosshair.
 ^/
final class WireClient {

    private static final String WIRE = "drivebywire:wire";

    private static boolean looked;
    @Nullable
    private static Field selectedSource;
    /^* Drive-By-Wire 0.1.1's current channel set; 0.1.0 has no such field. ^/
    @Nullable
    private static Field channelSet;

    private WireClient() {
    }

    static void init() {
        ConsoleWires.CLIENT_NEXT = WireClient::next;
        ConsoleWires.CLIENT_CHANNELS = WireClient::channels;
        ConsoleWires.CLIENT_FRESH = WireClient::fresh;
        // ahead of Drive-By-Wire's own handler, which would end the wire on a face of the block
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGH, false, PlayerInteractEvent.RightClickBlock.class,
                WireClient::onRightClickBlock);
    }

    // --- Drive-By-Wire's tool state ------------------------------------------

    private static void look() {
        if (looked)
            return;
        looked = true;
        selectedSource = field("selectedSource");
        channelSet = field("channelSet");
    }

    @Nullable
    private static Field field(String name) {
        try {
            Field field = ClientWireNetworkHandler.class.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /^* The source the wire tool has selected, or null. ^/
    @Nullable
    private static BlockPos selected() {
        look();
        try {
            return selectedSource == null ? null : (BlockPos) selectedSource.get(null);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /^* Whether the tool is not yet stepping through a console's channels: a source was only just selected. ^/
    private static boolean fresh() {
        look();
        try {
            return channelSet != null && channelSet.get(null) != WireChannelSet.INSTANCE;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    /^* The console the tool's questions are about: its selected source, else the block under the crosshair. ^/
    @Nullable
    private static BlockPos asked() {
        BlockPos source = selected();
        if (source != null)
            return source;
        return Minecraft.getInstance().hitResult instanceof BlockHitResult hit ? hit.getBlockPos() : null;
    }

    private static List<String> channels() {
        Level level = Minecraft.getInstance().level;
        BlockPos pos = asked();
        return level == null || pos == null ? List.of() : ConsoleWires.sourceChannels(level, pos);
    }

    /^*
     * The channel after (or before) {@code current}. A channel that is not
     * one of this console's means the source was only just selected: that
     * lands on the control under the crosshair, so aiming at a knob and
     * clicking wires that knob, as with Drive-By-Sable.
     ^/
    private static String next(String current, boolean forward) {
        Minecraft mc = Minecraft.getInstance();
        BlockPos pos = asked();
        List<String> channels = channels();
        if (channels.isEmpty() || pos == null || mc.level == null)
            return ConsoleWires.WORLD_CHANNEL;
        int index = channels.indexOf(current);
        if (index >= 0)
            return channels.get(Math.floorMod(index + (forward ? 1 : -1), channels.size()));
        PanelElement aimed = mc.player == null ? null : ConsoleWires.aimed(mc.level, pos, mc.player);
        PanelBlockEntity console = ConsoleWires.console(mc.level, pos);
        if (aimed != null && aimed.isTransmitter() && console != null) {
            String channel = CableChannels.of(console.getLayout(), aimed.id());
            if (channel != null)
                return channel;
        }
        return channels.get(0);
    }

    // --- Ending a wire on a lamp or meter ------------------------------------

    private static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        Player player = event.getEntity();
        if (!level.isClientSide || player == null || player.isSpectator())
            return;
        if (!WIRE.equals(BuiltInRegistries.ITEM.getKey(player.getMainHandItem().getItem()).toString()))
            return;
        BlockPos pos = event.getPos();
        if (ConsoleWires.console(level, pos) == null)
            return;
        BlockPos source = selected();
        PanelElement aimed = ConsoleWires.aimed(level, pos, player);

        if (source == null) {
            // the first click picks a source: Drive-By-Wire's own business, unless it is on a lamp or meter
            if (aimed == null || aimed.isTransmitter())
                return;
            refuse(event, player, "message.create_controlling.wire_pick_control");
            return;
        }
        // a click on the source itself lets go of it
        if (source.equals(pos))
            return;

        // The second click ends the wire here. Drive-By-Wire would end it on the face
        // of the block, which a console has no use for: it ends on the part aimed at
        if (aimed == null || !aimed.isReceiver()) {
            refuse(event, player, "message.create_controlling.wire_aim_at_readout");
            return;
        }
        event.setCancellationResult(InteractionResult.CONSUME);
        event.setCanceled(true);
        // the event comes once for each hand
        if (event.getHand() == InteractionHand.MAIN_HAND)
            CCNetwork.sendToServer(new WireSinkPayload(source, pos, aimed.id(), ClientWireNetworkHandler.getCurrentChannel()));
    }

    private static void refuse(PlayerInteractEvent.RightClickBlock event, Player player, String message) {
        event.setCancellationResult(InteractionResult.CONSUME);
        event.setCanceled(true);
        if (event.getHand() == InteractionHand.MAIN_HAND)
            player.displayClientMessage(Component.translatable(message).withStyle(ChatFormatting.RED), true);
    }
}
*///?}

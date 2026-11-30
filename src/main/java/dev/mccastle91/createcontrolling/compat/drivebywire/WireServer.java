//? if forge {
/*package dev.mccastle91.createcontrolling.compat.drivebywire;

import dev.mccastle91.createcontrolling.compat.drivebysable.CableChannels;
import dev.mccastle91.createcontrolling.panel.PanelBlockEntity;
import dev.mccastle91.createcontrolling.util.McCompat;
import edn.stratodonut.drivebywire.WireSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

import java.util.UUID;

/^* The server's answer to the wire tool's click on a lamp or meter (see WireClient): the wire, a sound and a word. ^/
public final class WireServer {

    private WireServer() {
    }

    public static void sinkClicked(ServerPlayer player, BlockPos source, BlockPos sink, UUID part, String channel) {
        if (!(player.level() instanceof ServerLevel level) || channel == null || channel.length() > 128
                || !level.isLoaded(source) || !level.isLoaded(sink) || !McCompat.canReach(player, sink))
            return;
        ConsoleWires.Outcome outcome = ConsoleWires.toggleSink(level, source, channel, sink, part);
        PanelBlockEntity console = ConsoleWires.console(level, sink);
        String name = console == null ? null : CableChannels.of(console.getLayout(), part);
        switch (outcome.result()) {
            case CONNECTED:
                level.playSound(null, sink, WireSounds.PLUG_IN.get(), SoundSource.BLOCKS, 1, 1);
                tell(player, "message.create_controlling.wire_connected", ChatFormatting.GREEN, channel, name);
                break;
            case DISCONNECTED:
                level.playSound(null, sink, WireSounds.PLUG_OUT.get(), SoundSource.BLOCKS, 1, 1);
                tell(player, "message.create_controlling.wire_disconnected", ChatFormatting.GREEN, channel, name);
                break;
            case NO_FREE_INPUT:
                tell(player, "message.create_controlling.wire_no_free_input", ChatFormatting.RED);
                break;
            case REFUSED:
                player.displayClientMessage(Component.literal(outcome.detail()).withStyle(ChatFormatting.RED), true);
                break;
            default:
                break;
        }
    }

    private static void tell(ServerPlayer player, String key, ChatFormatting colour, Object... args) {
        player.displayClientMessage(Component.translatable(key, args).withStyle(colour), true);
    }
}
*///?}

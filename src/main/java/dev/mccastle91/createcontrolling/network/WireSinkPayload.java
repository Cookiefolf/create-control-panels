//? if forge {
/*package dev.mccastle91.createcontrolling.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/^*
 * Client to server: Drive-By-Wire's wire tool was used on a lamp or meter of
 * a console, to end the wire from the selected source's channel there or to
 * take that wire away (Forge 1.20.1; see compat/drivebywire).
 ^/
public record WireSinkPayload(BlockPos source, BlockPos sink, UUID part, String channel) {

    public void write(FriendlyByteBuf buf) {
        buf.writeBlockPos(source);
        buf.writeBlockPos(sink);
        buf.writeUUID(part);
        buf.writeUtf(channel, 128);
    }

    public static WireSinkPayload read(FriendlyByteBuf buf) {
        return new WireSinkPayload(buf.readBlockPos(), buf.readBlockPos(), buf.readUUID(), buf.readUtf(128));
    }

    /^* Runs on the server thread. ^/
    public void handle(ServerPlayer player) {
        // the class below is only ever loaded with Drive-By-Wire present
        if (net.minecraftforge.fml.ModList.get().isLoaded("drivebywire"))
            dev.mccastle91.createcontrolling.compat.drivebywire.WireServer.sinkClicked(player, source, sink, part, channel);
    }
}
*///?}

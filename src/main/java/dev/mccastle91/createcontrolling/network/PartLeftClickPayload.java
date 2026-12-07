package dev.mccastle91.createcontrolling.network;

import dev.mccastle91.createcontrolling.panel.LeftClicks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

//? if neoforge {
public record PartLeftClickPayload(BlockPos pos, UUID elementId, int zone, float localX, float localY)
        implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {

    public static final Type<PartLeftClickPayload> TYPE = new Type<>(dev.mccastle91.createcontrolling.util.McCompat.id(
            dev.mccastle91.createcontrolling.CreateControlling.MOD_ID, "part_left_click"));

    public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, PartLeftClickPayload>
            STREAM_CODEC = net.minecraft.network.codec.StreamCodec.ofMember(PartLeftClickPayload::write, PartLeftClickPayload::read);

    @Override
    public Type<? extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> type() {
        return TYPE;
    }
//?} else {
/*public record PartLeftClickPayload(BlockPos pos, UUID elementId, int zone, float localX, float localY) {
*///?}

    public void write(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeUUID(elementId);
        buf.writeVarInt(zone);
        buf.writeFloat(localX);
        buf.writeFloat(localY);
    }

    public static PartLeftClickPayload read(FriendlyByteBuf buf) {
        return new PartLeftClickPayload(buf.readBlockPos(), buf.readUUID(), buf.readVarInt(), buf.readFloat(), buf.readFloat());
    }

    public void handle(ServerPlayer player) {
        LeftClicks.click(player, pos, elementId, zone, localX, localY);
    }
}

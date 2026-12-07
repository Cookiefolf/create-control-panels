package dev.mccastle91.createcontrolling.client;

import dev.mccastle91.createcontrolling.network.CCNetwork;
import dev.mccastle91.createcontrolling.network.ContraptionClickPayload;
import dev.mccastle91.createcontrolling.network.PartLeftClickPayload;
import dev.mccastle91.createcontrolling.panel.ConsolePicker;
import dev.mccastle91.createcontrolling.panel.LeftClicks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;
//? if neoforge {
import net.neoforged.neoforge.client.event.InputEvent;
//?} else {
/*import net.minecraftforge.client.event.InputEvent;
*///?}

import java.util.Optional;

public final class LeftClickParts {

    private static int lastAsked = Integer.MIN_VALUE;

    private LeftClickParts() {
    }

    static void onAttackKey(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isAttack())
            return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.screen != null || !LeftClicks.worksParts(player)
                || AnalogDrag.holdsCableTool(player))
            return;
        Runnable work = aimedPart(mc, player);
        if (work == null)
            return;
        event.setCanceled(true);
        event.setSwingHand(false);
        int now = player.tickCount;
        boolean held = now >= lastAsked && now - lastAsked <= 1;
        lastAsked = now;
        if (held)
            return;
        player.swing(InteractionHand.MAIN_HAND);
        work.run();
    }

    @Nullable
    private static Runnable aimedPart(Minecraft mc, LocalPlayer player) {
        ContraptionConsoles.Aim moving = ContraptionConsoles.aim();
        if (moving != null) {
            ConsolePicker.Pick pick = moving.pick();
            return () -> CCNetwork.sendToServer(new ContraptionClickPayload(moving.entity().getId(), moving.localPos(),
                    pick.element().id(), pick.zone(), pick.localX(), pick.localY(), false, true));
        }
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK)
            return null;
        BlockPos pos = hit.getBlockPos();
        Optional<ConsolePicker.Pick> part = LeftClicks.partUnder(mc.level, pos, player, hit.getLocation());
        if (part.isEmpty())
            return null;
        ConsolePicker.Pick pick = part.get();
        if (!pick.element().takesClicks())
            return () -> {
            };
        return () -> CCNetwork.sendToServer(new PartLeftClickPayload(pos, pick.element().id(), pick.zone(),
                pick.localX(), pick.localY()));
    }
}

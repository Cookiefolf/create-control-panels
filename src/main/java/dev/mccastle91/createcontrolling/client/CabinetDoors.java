package dev.mccastle91.createcontrolling.client;

import dev.mccastle91.createcontrolling.network.CCNetwork;
import dev.mccastle91.createcontrolling.panel.CabinetGeometry;
import dev.mccastle91.createcontrolling.panel.CabinetKind;
import dev.mccastle91.createcontrolling.panel.ConsoleOrientation;
import dev.mccastle91.createcontrolling.panel.ConsoleShapes;
import dev.mccastle91.createcontrolling.panel.PanelBlock;
import dev.mccastle91.createcontrolling.panel.PanelBlockEntity;
import dev.mccastle91.createcontrolling.panel.PanelEditOps;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
//? if neoforge {
import net.neoforged.neoforge.client.event.InputEvent;
//?} else {
/*import net.minecraftforge.client.event.InputEvent;
*///?}

/**
 * Clicking an open cabinet door. An open leaf stands out in front of its
 * cabinet, mostly or wholly outside the cabinet's own block, and the game
 * only looks for a block's shape inside that block: a click on the leaf goes
 * straight through it. So before a use-click goes anywhere, this looks for an
 * open leaf between the eye and whatever the crosshair rests on, and if there
 * is one, has the server shut that cabinet instead.
 */
public final class CabinetDoors {

    /** How far a hand reaches when the crosshair rests on nothing, blocks. */
    private static final double REACH = 4.5;

    private CabinetDoors() {
    }

    static void onUseKey(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem())
            return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.screen != null || mc.player.isSpectator())
            return;
        BlockPos cabinet = aimedLeaf(mc);
        if (cabinet == null)
            return;
        event.setCanceled(true);
        CompoundTag op = new CompoundTag();
        op.putString(PanelEditOps.KEY_OP, PanelEditOps.OP_SET_OPEN);
        op.putBoolean("Open", false);
        CCNetwork.sendEditToServer(cabinet, op);
    }

    /** The cabinet whose open door leaf the crosshair is on, in front of everything else; or null. */
    @Nullable
    private static BlockPos aimedLeaf(Minecraft mc) {
        Vec3 eye = mc.player.getEyePosition(1f);
        double limit = REACH;
        if (mc.hitResult != null && mc.hitResult.getType() != HitResult.Type.MISS)
            limit = Math.min(limit, eye.distanceTo(mc.hitResult.getLocation()) + 1e-4);
        Vec3 end = eye.add(mc.player.getViewVector(1f).scale(limit));

        // a leaf reaches at most a block out of its cabinet
        AABB reach = new AABB(eye, end).inflate(1.01);
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(reach.minX, reach.minY, reach.minZ),
                BlockPos.containing(reach.maxX, reach.maxY, reach.maxZ))) {
            BlockState state = mc.level.getBlockState(pos);
            CabinetKind kind = PanelBlock.cabinetOf(state);
            if (kind == null || PanelBlock.doorsClosed(state)
                    || !(mc.level.getBlockEntity(pos) instanceof PanelBlockEntity panel))
                continue;
            ConsoleOrientation orientation = ConsoleOrientation.of(state);
            for (CabinetGeometry.Leaf leaf : CabinetGeometry.leaves(kind, panel.doorStyle(), CabinetGeometry.Joins.of(state))) {
                AABB box = orientation.apply(ConsoleShapes.faceBox(kind, leaf.box(true))).move(pos);
                Vec3 hit = box.clip(eye, end).orElse(null);
                if (hit == null && !box.contains(eye))
                    continue;
                double distance = hit == null ? 0 : hit.distanceToSqr(eye);
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = pos.immutable();
                }
            }
        }
        return best;
    }
}

//? if neoforge {
package dev.mccastle91.createcontrolling.compat.sable;

import dev.mccastle91.createcontrolling.util.BlockSpace;
import dev.ryanhcode.sable.companion.ClientSubLevelAccess;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Optional Sable integration (NeoForge 1.21.1): tells {@link BlockSpace}
 * where the world's points are in the plot of a block on a physics
 * sub-level, through Sable's companion library, the API it publishes for
 * other mods. Nothing outside this package refers to Sable's classes, and
 * this class is only ever loaded when they are present: with Sable itself,
 * which carries the companion's classes, or with the companion on its own.
 *
 * <p>The pose is the one Sable casts its own rays with: on a client the one
 * the sub-level is drawn at this frame, on a server its current one.
 */
public final class SableSpace implements BlockSpace.Mapper {

    public static final String MOD_ID = "sable";
    public static final String COMPANION_ID = "sablecompanion";

    private SableSpace() {
    }

    public static void init() {
        BlockSpace.MAPPER = new SableSpace();
    }

    @Override
    public Vec3 point(Level level, BlockPos pos, Vec3 worldPoint) {
        SubLevelAccess plot = containing(level, pos);
        // a point already given in that plot's own coordinates stays as it is
        if (plot == null || SableCompanion.INSTANCE.getContaining(level, worldPoint) == plot)
            return worldPoint;
        return pose(level, plot).transformPositionInverse(worldPoint);
    }

    @Override
    public Vec3 direction(Level level, BlockPos pos, Vec3 worldDirection) {
        SubLevelAccess plot = containing(level, pos);
        return plot == null ? worldDirection : pose(level, plot).transformNormalInverse(worldDirection);
    }

    @Nullable
    private static SubLevelAccess containing(Level level, BlockPos pos) {
        return level.isClientSide ? SableCompanion.INSTANCE.getContainingClient(pos)
                : SableCompanion.INSTANCE.getContaining(level, pos);
    }

    private static Pose3dc pose(Level level, SubLevelAccess plot) {
        return level.isClientSide && plot instanceof ClientSubLevelAccess drawn ? drawn.renderPose() : plot.logicalPose();
    }
}
//?}

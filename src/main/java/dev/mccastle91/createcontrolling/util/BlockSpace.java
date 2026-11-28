package dev.mccastle91.createcontrolling.util;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;

/**
 * The space a block is in. Nearly always that is the world itself. On a
 * physics sub-level (Sable: an airship, anything Create Aeronautics builds) a
 * block sits in a plot of its own far from where it is seen, turned and moved
 * by its sub-level's pose, and a hit on it is reported in that plot's
 * coordinates while the player who aims at it stands in the world's.
 *
 * <p>Everything that measures a player's line of sight against a console goes
 * through here, so the eye and the hit are in the same space: without that
 * the ray still passes through the hit point but comes from the wrong
 * direction, and lands on whatever lies beside the part aimed at.
 *
 * <p>No other mod's types cross this seam; compat/sable installs the mapper.
 */
public final class BlockSpace {

    /** Moves points and directions of the world into the space of the block at a position. */
    public interface Mapper {
        Vec3 point(Level level, BlockPos pos, Vec3 worldPoint);

        Vec3 direction(Level level, BlockPos pos, Vec3 worldDirection);
    }

    private static final Mapper WORLD = new Mapper() {
        @Override
        public Vec3 point(Level level, BlockPos pos, Vec3 worldPoint) {
            return worldPoint;
        }

        @Override
        public Vec3 direction(Level level, BlockPos pos, Vec3 worldDirection) {
            return worldDirection;
        }
    };

    /** The world's own space unless an integration says otherwise. */
    public static Mapper MAPPER = WORLD;

    /**
     * Client only: the player's eye as this frame is drawn, between ticks,
     * which is where the game casts the crosshair's ray from. Null on a server.
     */
    @Nullable
    public static Function<Player, Vec3> FRAME_EYE;

    private BlockSpace() {
    }

    /** The player's eye, in the space of the block at {@code pos}. */
    public static Vec3 eye(Level level, BlockPos pos, Player player) {
        Vec3 eye = level.isClientSide && FRAME_EYE != null ? FRAME_EYE.apply(player) : player.getEyePosition();
        return MAPPER.point(level, pos, eye);
    }

    /** A direction of the world (where the player looks), in the space of the block at {@code pos}. */
    public static Vec3 direction(Level level, BlockPos pos, Vec3 worldDirection) {
        return MAPPER.direction(level, pos, worldDirection);
    }
}

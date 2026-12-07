package dev.mccastle91.createcontrolling.api;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

/** What a console tells its parts about its place in the world, on the server; see {@code PanelElement.tickInWorld}. */
public interface PartWorld {

    Level level();

    BlockPos position();

    Vec3 centre();

    Vec3 toConsole(Vec3 worldDirection);

    Vec3 faceRight();

    Vec3 faceOut();

    Vec3 faceDown();

    boolean onWall();

    void otherVehicles(AABB worldBox, Consumer<Vec3> out);

    boolean aboard(Entity entity);
}

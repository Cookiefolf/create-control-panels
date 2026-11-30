//? if forge {
/*package dev.mccastle91.createcontrolling.compat.drivebywire;

import dev.mccastle91.createcontrolling.compat.create.CopycatConsoleBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/^* The copycat console block registered when Drive-By-Wire is installed (see {@link WireConsoleBlock}). ^/
public class WireCopycatConsoleBlock extends CopycatConsoleBlock implements WireConsole {

    public WireCopycatConsoleBlock(Properties properties, dev.mccastle91.createcontrolling.panel.CabinetKind cabinet) {
        super(properties, cabinet);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (!state.is(newState.getBlock()))
            ConsoleWires.consoleRemoved(level, pos);
    }
}
*///?}

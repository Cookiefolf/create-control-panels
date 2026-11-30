package dev.mccastle91.createcontrolling.compat.create;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import dev.mccastle91.createcontrolling.panel.CabinetKind;
import dev.mccastle91.createcontrolling.panel.PanelBlock;
import dev.mccastle91.createcontrolling.panel.PanelBlockEntity;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/**
 * A console cabinet: the same console, always flat, at the bottom of a recess
 * and shut behind doors (see {@link CabinetKind}). A click opens it; a click
 * on its rim or on a door leaf shuts it again. Shut, its parts can be neither
 * seen nor worked. Joined cabinets open and shut together.
 *
 * It has no angle to step through, so the wrench steps through the ways it
 * can be shut instead: two doors, or one hinged on either side.
 */
public class CabinetBlock extends WrenchablePanelBlock {

    private final CabinetKind kind;

    public CabinetBlock(Properties properties, CabinetKind kind) {
        super(properties);
        this.kind = kind;
        registerDefaultState(defaultBlockState().setValue(OPEN, false));
    }

    //? if >=1.21 {
    @Override
    protected com.mojang.serialization.MapCodec<? extends PanelBlock> codec() {
        return simpleCodec(properties -> new CabinetBlock(properties, kind));
    }
    //?}

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(OPEN);
    }

    @Override
    public CabinetKind cabinet() {
        return kind;
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        if (!(level.getBlockEntity(context.getClickedPos()) instanceof PanelBlockEntity cabinet))
            return InteractionResult.PASS;
        if (!level.isClientSide && cabinet.setDoorStyle(cabinet.doorStyle().next()))
            IWrenchable.playRotateSound(level, context.getClickedPos());
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}

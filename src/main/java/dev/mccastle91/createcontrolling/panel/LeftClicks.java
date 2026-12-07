package dev.mccastle91.createcontrolling.panel;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import dev.mccastle91.createcontrolling.compat.create.ClipboardFrequencies;
import dev.mccastle91.createcontrolling.config.CCConfig;
import dev.mccastle91.createcontrolling.panel.element.PanelElement;
import dev.mccastle91.createcontrolling.util.BlockSpace;
import dev.mccastle91.createcontrolling.util.McCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;
import java.util.UUID;

public final class LeftClicks {

    private static final double REACH_SLACK = 2;

    //? if neoforge {
    private static final String COMMON_TAGS = "c";
    //?} else {
    /*private static final String COMMON_TAGS = "forge";
    *///?}

    private static final TagKey<Item> WRENCHES = TagKey.create(Registries.ITEM, McCompat.id(COMMON_TAGS, "tools/wrench"));

    private LeftClicks() {
    }

    public static boolean enabled() {
        return CCConfig.leftClickOperatesParts;
    }

    public static boolean leavesClickToBlock(ItemStack held) {
        if (held.isEmpty())
            return false;
        if (held.is(ItemTags.PICKAXES) || held.is(WRENCHES) || AllItems.WRENCH.isIn(held))
            return true;
        return AllBlocks.CLIPBOARD.isIn(held) && ClipboardFrequencies.hasFrequency(held);
    }

    public static boolean worksParts(Player player) {
        return enabled() && !player.isSpectator() && !leavesClickToBlock(player.getMainHandItem());
    }

    public static Optional<ConsolePicker.Pick> partUnder(Level level, BlockPos pos, Player player, Vec3 hit) {
        return PanelBlock.pickAt(level, pos, player, hit, element -> true);
    }

    public static boolean click(Player player, BlockPos pos, UUID elementId, int zone, float localX, float localY) {
        if (!worksParts(player) || Float.isNaN(localX) || Float.isNaN(localY))
            return false;
        Level level = player.level();
        if (!level.isLoaded(pos) || !(level.getBlockEntity(pos) instanceof PanelBlockEntity panel)
                || !(level.getBlockState(pos).getBlock() instanceof PanelBlock) || !inReach(level, pos, player))
            return false;
        PanelElement element = panel.getLayout().elementById(elementId).orElse(null);
        if (element == null || zone < 0 || zone >= element.pickBoxes().length)
            return false;
        return panel.leftClickElement(elementId, zone,
                Math.max(0, Math.min(element.width(), localX)), Math.max(0, Math.min(element.depth(), localY)));
    }

    private static boolean inReach(Level level, BlockPos pos, Player player) {
        Vec3 eye = BlockSpace.eye(level, pos, player);
        double reach = McCompat.blockReach(player) + REACH_SLACK;
        return eye.distanceToSqr(Vec3.atCenterOf(pos)) <= reach * reach;
    }
}

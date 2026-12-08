package dev.mccastle91.createcontrolling.item;

import dev.mccastle91.createcontrolling.util.McCompat;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * A cabinet's key. A new key is blank; used on a cabinet without a lock it is
 * cut to a lock fitted there and then (see {@code PanelBlock.useKey}). A cut
 * key carries its cut, an id no player sees whole: every lock with that id is
 * worked by every key with it, so one key can serve many cabinets, and a
 * copy (a cut key crafted with blanks, see {@link KeyCopyRecipe}) is as good
 * as the first.
 */
public class KeyItem extends Item {

    public static final String TAG_CUT = "Cut";
    /** The dye its bow is painted with, by name; only looks (see {@link KeyDyeRecipe}). */
    public static final String TAG_COLOR = "Color";

    public KeyItem(Properties properties) {
        super(properties.stacksTo(16));
    }

    /** The key's cut, or null for a blank. */
    @Nullable
    public static UUID cut(ItemStack stack) {
        if (!(stack.getItem() instanceof KeyItem))
            return null;
        CompoundTag data = McCompat.getCustomData(stack);
        return data != null && data.hasUUID(TAG_CUT) ? data.getUUID(TAG_CUT) : null;
    }

    public static void setCut(ItemStack stack, UUID cut) {
        CompoundTag data = McCompat.getCustomData(stack);
        if (data == null)
            data = new CompoundTag();
        data.putUUID(TAG_CUT, cut);
        McCompat.setCustomData(stack, data);
    }

    /**
     * Cuts one blank key of the stack to a new cut, which is returned. A lone
     * key is cut where it is; from a stack one is taken, cut, and handed back
     * to the player.
     */
    public static UUID cutBlank(ItemStack blanks, Player player) {
        UUID cut = UUID.randomUUID();
        if (blanks.getCount() == 1) {
            setCut(blanks, cut);
        } else {
            ItemStack key = blanks.copy();
            key.setCount(1);
            blanks.shrink(1);
            setCut(key, cut);
            player.getInventory().placeItemBackInInventory(key);
        }
        return cut;
    }

    /** The dye on the key's bow, or null for plain brass. */
    @Nullable
    public static net.minecraft.world.item.DyeColor color(ItemStack stack) {
        if (!(stack.getItem() instanceof KeyItem))
            return null;
        CompoundTag data = McCompat.getCustomData(stack);
        return data != null && data.contains(TAG_COLOR)
                ? net.minecraft.world.item.DyeColor.byName(data.getString(TAG_COLOR), null) : null;
    }

    /** Paints the bow, or (null) cleans it; a cleaned blank is again like any new key, and stacks with them. */
    public static void setColor(ItemStack stack, @Nullable net.minecraft.world.item.DyeColor color) {
        if (color != null) {
            CompoundTag data = McCompat.getCustomData(stack);
            if (data == null)
                data = new CompoundTag();
            data.putString(TAG_COLOR, color.getName());
            McCompat.setCustomData(stack, data);
            return;
        }
        //? if >=1.21 {
        CompoundTag data = McCompat.getCustomData(stack);
        if (data == null)
            return;
        data.remove(TAG_COLOR);
        if (data.isEmpty())
            stack.remove(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        else
            McCompat.setCustomData(stack, data);
        //?} else {
        /*stack.removeTagKey(TAG_COLOR);
        *///?}
    }

    /** Four characters to tell cut keys apart by: the same on every copy of a key. */
    public static String code(UUID cut) {
        return String.format(Locale.ROOT, "%04X", (int) (cut.getLeastSignificantBits() & 0xFFFF));
    }

    /**
     * The Key Rings a player wears rather than carries: none, unless a mod
     * with slots to wear things in is installed (Curios, see compat/curios).
     */
    public static java.util.function.Function<Player, List<ItemStack>> worn = player -> List.of();

    /**
     * Whether the player has a key with this cut to hand: in the main hand or
     * the off hand, loose or on a Key Ring, or on a ring they wear. A key
     * put away in the inventory does not count (the author's rule).
     */
    public static boolean holds(Player player, @Nullable UUID cut) {
        return cut != null && (fits(player.getMainHandItem(), cut, player) || ready(player, cut));
    }

    /**
     * Whether a key with this cut is in the player's off hand or on a ring
     * they wear: where a key works without being the thing clicked with.
     */
    public static boolean ready(Player player, @Nullable UUID cut) {
        if (cut == null)
            return false;
        if (fits(player.getOffhandItem(), cut, player))
            return true;
        for (ItemStack ring : worn.apply(player))
            if (fits(ring, cut, player))
                return true;
        return false;
    }

    /** Whether the stack is a key with this cut, or a Key Ring with one on it. */
    private static boolean fits(ItemStack stack, UUID cut, Player player) {
        return cut.equals(cut(stack)) || KeyRingItem.holds(stack, cut, player.level().registryAccess());
    }

    @Override
    //? if >=1.21 {
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
    //?} else {
    /*public void appendHoverText(ItemStack stack, @Nullable net.minecraft.world.level.Level context, List<Component> tooltip, TooltipFlag flag) {
    *///?}
        UUID cut = cut(stack);
        if (cut == null) {
            tooltip.add(Component.translatable("tooltip.create_controlling.key_blank").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("tooltip.create_controlling.key_blank_use").withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("tooltip.create_controlling.key_cut", code(cut)).withStyle(ChatFormatting.GRAY));
        }
        super.appendHoverText(stack, context, tooltip, flag);
    }
}

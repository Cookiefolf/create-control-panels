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
     * Whether the player carries a key with this cut: in a hand or anywhere
     * in the inventory, loose or on a Key Ring, or on a ring they wear.
     */
    public static boolean holds(Player player, @Nullable UUID cut) {
        if (cut == null)
            return false;
        var registries = player.level().registryAccess();
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (cut.equals(cut(stack)) || KeyRingItem.holds(stack, cut, registries))
                return true;
        }
        return wears(player, cut);
    }

    /** Whether a key with this cut is on a Key Ring the player wears. */
    public static boolean wears(Player player, @Nullable UUID cut) {
        if (cut == null)
            return false;
        for (ItemStack ring : worn.apply(player))
            if (KeyRingItem.holds(ring, cut, player.level().registryAccess()))
                return true;
        return false;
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

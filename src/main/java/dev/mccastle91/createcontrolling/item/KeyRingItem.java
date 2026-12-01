package dev.mccastle91.createcontrolling.item;

import dev.mccastle91.createcontrolling.registry.CCContent;
import dev.mccastle91.createcontrolling.util.McCompat;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * A ring of keys: one item that holds up to {@link #SLOTS} Cabinet Keys.
 * Sneak-use opens it to put keys on and take them off. A click on a cabinet
 * with the ring works its lock with whichever key on it fits, and its keys
 * count as carried (see {@link KeyItem#holds}). It can be worn in a Curios
 * slot of its own (see compat/curios).
 *
 * The keys are whole item stacks in the ring's own data, so a key keeps its
 * cut, its colour and any name it was given.
 */
public class KeyRingItem extends Item {

    public static final int SLOTS = 9;
    public static final String TAG_KEYS = "Keys";
    private static final String TAG_SLOT = "Slot";

    public KeyRingItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    /** The ring's slots, {@link #SLOTS} long, empty stacks where it holds nothing. */
    public static List<ItemStack> keys(ItemStack ring, @Nullable HolderLookup.Provider registries) {
        List<ItemStack> keys = new ArrayList<>(SLOTS);
        for (int i = 0; i < SLOTS; i++)
            keys.add(ItemStack.EMPTY);
        CompoundTag data = ring.getItem() instanceof KeyRingItem ? McCompat.getCustomData(ring) : null;
        if (data == null)
            return keys;
        ListTag list = data.getList(TAG_KEYS, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            int slot = entry.getInt(TAG_SLOT);
            if (slot >= 0 && slot < SLOTS)
                keys.set(slot, McCompat.loadStack(entry, registries));
        }
        return keys;
    }

    public static void setKeys(ItemStack ring, List<ItemStack> keys, @Nullable HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (int slot = 0; slot < Math.min(SLOTS, keys.size()); slot++) {
            ItemStack key = keys.get(slot);
            if (key.isEmpty())
                continue;
            CompoundTag entry = (CompoundTag) McCompat.saveStack(key, registries);
            entry.putInt(TAG_SLOT, slot);
            list.add(entry);
        }
        CompoundTag data = McCompat.getCustomData(ring);
        if (data == null)
            data = new CompoundTag();
        data.put(TAG_KEYS, list);
        McCompat.setCustomData(ring, data);
    }

    /** Whether a key with this cut hangs on the ring. */
    public static boolean holds(ItemStack ring, @Nullable UUID cut, @Nullable HolderLookup.Provider registries) {
        if (cut == null || !(ring.getItem() instanceof KeyRingItem))
            return false;
        for (ItemStack key : keys(ring, registries))
            if (cut.equals(KeyItem.cut(key)))
                return true;
        return false;
    }

    public static int count(ItemStack ring, @Nullable HolderLookup.Provider registries) {
        int count = 0;
        for (ItemStack key : keys(ring, registries))
            if (!key.isEmpty())
                count++;
        return count;
    }

    private static void open(Player player, InteractionHand hand) {
        if (player.level().isClientSide)
            return;
        ItemStack ring = player.getItemInHand(hand);
        player.openMenu(new SimpleMenuProvider(
                (id, inventory, opener) -> new KeyRingMenu(CCContent.KEY_RING_MENU.get(), id, inventory, hand),
                ring.getHoverName()));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack ring = player.getItemInHand(hand);
        if (!player.isShiftKeyDown())
            return InteractionResultHolder.pass(ring);
        open(player, hand);
        return InteractionResultHolder.sidedSuccess(ring, level.isClientSide);
    }

    // a sneaking click on a block: the ring opens all the same
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !player.isShiftKeyDown())
            return InteractionResult.PASS;
        open(player, context.getHand());
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    @Override
    //? if >=1.21 {
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        HolderLookup.Provider registries = context.registries();
    //?} else {
    /*public void appendHoverText(ItemStack stack, @Nullable Level context, List<Component> tooltip, TooltipFlag flag) {
        HolderLookup.Provider registries = context == null ? null : context.registryAccess();
    *///?}
        List<ItemStack> keys = registries == null ? List.of() : keys(stack, registries);
        boolean any = false;
        for (ItemStack key : keys) {
            if (key.isEmpty())
                continue;
            any = true;
            UUID cut = KeyItem.cut(key);
            Component line = cut == null ? key.getHoverName()
                    : Component.translatable("tooltip.create_controlling.key_ring_key", key.getHoverName(), KeyItem.code(cut));
            tooltip.add(Component.literal(" ").append(line).withStyle(ChatFormatting.GRAY));
        }
        if (!any)
            tooltip.add(Component.translatable("tooltip.create_controlling.key_ring_empty").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.create_controlling.key_ring_open").withStyle(ChatFormatting.DARK_GRAY));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}

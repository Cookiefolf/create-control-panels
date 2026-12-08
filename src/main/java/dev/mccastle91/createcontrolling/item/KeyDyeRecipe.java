package dev.mccastle91.createcontrolling.item;

import dev.mccastle91.createcontrolling.registry.CCContent;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
//? if >=1.21 {
import net.minecraft.world.item.crafting.CraftingInput;
//?} else {
/*import net.minecraft.world.inventory.CraftingContainer;
*///?}

/**
 * Colours a key's bow (the ring at its top), to tell keys apart at a glance:
 * a key with one dye takes that colour; a coloured key with a water bucket or
 * a water bottle is plain brass again, and the water is not used up. The
 * colour is only looks: it has no part in which locks a key works.
 *
 * The idea of colouring keys is Coslevan's, from their fork of this mod.
 */
public class KeyDyeRecipe extends CustomRecipe {

    //? if >=1.21 {
    public KeyDyeRecipe(CraftingBookCategory category) {
        super(category);
    }
    //?} else {
    /*public KeyDyeRecipe(net.minecraft.resources.ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }
    *///?}

    private static boolean isWater(ItemStack stack) {
        if (stack.is(Items.WATER_BUCKET))
            return true;
        if (!stack.is(Items.POTION))
            return false;
        //? if >=1.21 {
        var contents = stack.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS);
        return contents != null && contents.is(net.minecraft.world.item.alchemy.Potions.WATER);
        //?} else {
        /*return net.minecraft.world.item.alchemy.PotionUtils.getPotion(stack) == net.minecraft.world.item.alchemy.Potions.WATER;
        *///?}
    }

    /** The key as it comes out of the grid: one key with one dye, or one coloured key with water; empty for anything else. */
    private static ItemStack result(java.util.function.IntFunction<ItemStack> grid, int size) {
        ItemStack key = ItemStack.EMPTY;
        DyeColor dye = null;
        boolean water = false;
        int others = 0;
        for (int slot = 0; slot < size; slot++) {
            ItemStack stack = grid.apply(slot);
            if (stack.isEmpty())
                continue;
            if (stack.getItem() instanceof KeyItem) {
                if (!key.isEmpty())
                    return ItemStack.EMPTY;
                key = stack;
            } else if (isWater(stack)) {
                water = true;
                others++;
            } else if ((dye = DyeColor.getColor(stack)) != null) {
                others++;
            } else {
                return ItemStack.EMPTY;
            }
        }
        if (key.isEmpty() || others != 1 || (water && KeyItem.color(key) == null))
            return ItemStack.EMPTY;
        ItemStack result = key.copy();
        result.setCount(1);
        KeyItem.setColor(result, water ? null : dye);
        return result;
    }

    /** The water stays: a bucket would otherwise come back empty. */
    private static NonNullList<ItemStack> remaining(java.util.function.IntFunction<ItemStack> grid, int size) {
        NonNullList<ItemStack> left = NonNullList.withSize(size, ItemStack.EMPTY);
        for (int slot = 0; slot < size; slot++)
            if (isWater(grid.apply(slot)))
                left.set(slot, grid.apply(slot).copy());
        return left;
    }

    //? if >=1.21 {
    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !result(input::getItem, input.size()).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, net.minecraft.core.HolderLookup.Provider registries) {
        return result(input::getItem, input.size());
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        return remaining(input::getItem, input.size());
    }
    //?} else {
    /*@Override
    public boolean matches(CraftingContainer input, Level level) {
        return !result(input::getItem, input.getContainerSize()).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingContainer input, net.minecraft.core.RegistryAccess registries) {
        return result(input::getItem, input.getContainerSize());
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer input) {
        return remaining(input::getItem, input.getContainerSize());
    }
    *///?}

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return CCContent.KEY_DYE.get();
    }
}

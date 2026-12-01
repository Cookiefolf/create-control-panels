package dev.mccastle91.createcontrolling.item;

import dev.mccastle91.createcontrolling.registry.CCContent;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
//? if >=1.21 {
import net.minecraft.world.item.crafting.CraftingInput;
//?} else {
/*import net.minecraft.world.inventory.CraftingContainer;
*///?}

import java.util.UUID;

/**
 * Copies a key, as a written book is copied: one cut key with any number of
 * blanks gives that many keys with its cut, and the cut key stays.
 */
public class KeyCopyRecipe extends CustomRecipe {

    //? if >=1.21 {
    public KeyCopyRecipe(CraftingBookCategory category) {
        super(category);
    }
    //?} else {
    /*public KeyCopyRecipe(net.minecraft.resources.ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }
    *///?}

    /** The cut key and the number of blanks in the grid, or null if it holds anything else. */
    private static Object[] read(java.util.function.IntFunction<ItemStack> grid, int size) {
        ItemStack original = ItemStack.EMPTY;
        int blanks = 0;
        for (int slot = 0; slot < size; slot++) {
            ItemStack stack = grid.apply(slot);
            if (stack.isEmpty())
                continue;
            if (!(stack.getItem() instanceof KeyItem))
                return null;
            if (KeyItem.cut(stack) == null) {
                blanks++;
            } else {
                if (!original.isEmpty())
                    return null;
                original = stack;
            }
        }
        return original.isEmpty() || blanks == 0 ? null : new Object[] { original, blanks };
    }

    private static ItemStack copies(Object[] read) {
        if (read == null)
            return ItemStack.EMPTY;
        ItemStack result = new ItemStack(CCContent.KEY.get(), (Integer) read[1]);
        UUID cut = KeyItem.cut((ItemStack) read[0]);
        if (cut != null)
            KeyItem.setCut(result, cut);
        return result;
    }

    private static NonNullList<ItemStack> remaining(java.util.function.IntFunction<ItemStack> grid, int size) {
        NonNullList<ItemStack> left = NonNullList.withSize(size, ItemStack.EMPTY);
        for (int slot = 0; slot < size; slot++) {
            ItemStack stack = grid.apply(slot);
            if (KeyItem.cut(stack) != null) {
                ItemStack kept = stack.copy();
                kept.setCount(1);
                left.set(slot, kept);
            }
        }
        return left;
    }

    //? if >=1.21 {
    @Override
    public boolean matches(CraftingInput input, Level level) {
        return read(input::getItem, input.size()) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input, net.minecraft.core.HolderLookup.Provider registries) {
        return copies(read(input::getItem, input.size()));
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        return remaining(input::getItem, input.size());
    }
    //?} else {
    /*@Override
    public boolean matches(CraftingContainer input, Level level) {
        return read(input::getItem, input.getContainerSize()) != null;
    }

    @Override
    public ItemStack assemble(CraftingContainer input, net.minecraft.core.RegistryAccess registries) {
        return copies(read(input::getItem, input.getContainerSize()));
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
        return CCContent.KEY_COPY.get();
    }
}

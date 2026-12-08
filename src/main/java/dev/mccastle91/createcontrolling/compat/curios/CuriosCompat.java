package dev.mccastle91.createcontrolling.compat.curios;

import dev.mccastle91.createcontrolling.item.KeyItem;
import dev.mccastle91.createcontrolling.item.KeyRingItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Curios (optional): the Key Ring has a slot of its own there. The slot
 * itself is data (data/create_controlling/curios and the item tag
 * curios:key_ring); this class only tells the keys where to look for a worn
 * ring. Loaded only when Curios is.
 */
public final class CuriosCompat {

    public static final String MOD_ID = "curios";

    private CuriosCompat() {
    }

    public static void init() {
        KeyItem.worn = CuriosCompat::wornRings;
    }

    private static List<ItemStack> wornRings(Player player) {
        //? if neoforge {
        Optional<ICuriosItemHandler> curios = CuriosApi.getCuriosInventory(player);
        //?} else {
        /*Optional<ICuriosItemHandler> curios = CuriosApi.getCuriosInventory(player).resolve();
        *///?}
        List<ItemStack> rings = new ArrayList<>();
        if (curios.isPresent())
            for (SlotResult found : curios.get().findCurios(stack -> stack.getItem() instanceof KeyRingItem))
                rings.add(found.stack());
        return rings;
    }
}

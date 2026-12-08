package dev.mccastle91.createcontrolling.item;

import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A Key Ring's inventory: one row of slots that take only keys, one key each,
 * over the player's own. The ring is the item in the hand that opened it;
 * every change is written back to it at once, and the ring itself can't be
 * moved while it is open.
 */
public class KeyRingMenu extends AbstractContainerMenu {

    private final Container keys;
    /** The open ring; null on the client, where the server's slots are mirrored. */
    @Nullable
    private final ItemStack ring;
    @Nullable
    private final InteractionHand hand;
    private final Player player;

    /** Client side. */
    public KeyRingMenu(MenuType<?> type, int id, Inventory inventory) {
        this(type, id, inventory, null);
    }

    public KeyRingMenu(MenuType<?> type, int id, Inventory inventory, @Nullable InteractionHand hand) {
        super(type, id);
        this.player = inventory.player;
        this.hand = hand;
        this.ring = hand == null ? null : player.getItemInHand(hand);
        SimpleContainer container = new SimpleContainer(KeyRingItem.SLOTS);
        if (ring != null) {
            List<ItemStack> held = KeyRingItem.keys(ring, player.level().registryAccess());
            for (int slot = 0; slot < KeyRingItem.SLOTS; slot++)
                container.setItem(slot, held.get(slot));
            container.addListener(changed -> save());
        }
        this.keys = container;

        for (int slot = 0; slot < KeyRingItem.SLOTS; slot++)
            addSlot(new Slot(keys, slot, 8 + slot * 18, 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.getItem() instanceof KeyItem;
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        // the player's inventory, laid out as under a one-row chest
        for (int row = 0; row < 3; row++)
            for (int column = 0; column < 9; column++)
                addSlot(new HeldSlot(inventory, column + row * 9 + 9, 8 + column * 18, 49 + row * 18));
        for (int column = 0; column < 9; column++)
            addSlot(new HeldSlot(inventory, column, 8 + column * 18, 107));
    }

    /** A slot of the player's inventory; the one holding the open ring gives nothing up. */
    private final class HeldSlot extends Slot {
        HeldSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public boolean mayPickup(Player who) {
            return ring == null || getItem() != ring;
        }
    }

    private void save() {
        if (ring == null)
            return;
        List<ItemStack> held = new ArrayList<>(KeyRingItem.SLOTS);
        for (int slot = 0; slot < KeyRingItem.SLOTS; slot++)
            held.add(keys.getItem(slot));
        KeyRingItem.setKeys(ring, held, player.level().registryAccess());
    }

    @Override
    public void clicked(int slot, int button, ClickType type, Player who) {
        // a number key (or the off-hand key) would swap the open ring out of its hand
        if (type == ClickType.SWAP && ring != null && hand != null) {
            int held = hand == InteractionHand.OFF_HAND ? Inventory.SLOT_OFFHAND : who.getInventory().selected;
            if (button == held)
                return;
        }
        super.clicked(slot, button, type, who);
    }

    @Override
    public ItemStack quickMoveStack(Player who, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(who))
            return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        if (index < KeyRingItem.SLOTS) {
            if (!moveItemStackTo(stack, KeyRingItem.SLOTS, slots.size(), true))
                return ItemStack.EMPTY;
        } else if (!(stack.getItem() instanceof KeyItem) || !moveItemStackTo(stack, 0, KeyRingItem.SLOTS, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty())
            slot.set(ItemStack.EMPTY);
        else
            slot.setChanged();
        return before;
    }

    @Override
    public boolean stillValid(Player who) {
        return ring == null || hand == null || who.getItemInHand(hand) == ring;
    }

    @Override
    public void removed(Player who) {
        super.removed(who);
        save();
    }
}

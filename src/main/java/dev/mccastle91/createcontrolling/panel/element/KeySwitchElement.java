package dev.mccastle91.createcontrolling.panel.element;

import dev.mccastle91.createcontrolling.item.KeyItem;
import dev.mccastle91.createcontrolling.item.KeyRingItem;
import dev.mccastle91.createcontrolling.registry.CCContent;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Key switch: a toggle switch worked by a key that sits in it. The one
 * lockable part on an ordinary console.
 *
 * It is built from a lever and a blank Cabinet Key, and starts with that key
 * in it. While the key is in, it is a switch like any other: a click turns
 * it, by anyone, and a computer can set it. A sneak-click takes the key out,
 * cut to this switch, and then nothing turns it, whichever way it was left,
 * until that key (or a copy, crafted as any key is copied) is clicked back
 * in. The key is taken from a hand, or off a Key Ring in a hand or worn.
 *
 * A switch keeps its cut for life: to give it another key, remove it and
 * mount a new one. The blank key paid for it is given back with the part
 * only while the key is in (see {@link #paid}): taken out, the player
 * already has it.
 */
public class KeySwitchElement extends SwitchElement {

    public static final String TAG_CUT = "Cut";
    public static final String TAG_KEY_IN = "KeyIn";
    public static final String TAG_KEY_COLOR = "KeyColor";

    /** The cut of its key; null until the key is first taken out. */
    @Nullable
    private UUID cut;
    private boolean keyIn = true;
    /** The dye on the bow of the key that is in it, if any. */
    @Nullable
    private DyeColor keyColor;

    public KeySwitchElement(PanelElementType<? extends KeySwitchElement> type) {
        super(type);
    }

    /** The cut of the key that fits it, or null while its first key has never been out. */
    @Nullable
    public UUID cut() {
        return cut;
    }

    public void setCut(@Nullable UUID cut) {
        this.cut = cut;
    }

    /** Whether its key is in it: only then does it turn. */
    public boolean keyIn() {
        return keyIn;
    }

    /** The dye on the bow of the key in it, or null for plain brass (or no key). */
    @Nullable
    public DyeColor keyColor() {
        return keyIn ? keyColor : null;
    }

    /**
     * As drawn on a blueprint: a new switch with a new key in it, off. A copy
     * of a console must not hand out a key to the console it was copied from.
     */
    public void renew() {
        cut = null;
        keyIn = true;
        keyColor = null;
        setOn(false);
    }

    /** With the key in, a sneak-click takes it out rather than opening the designer. */
    @Override
    public boolean takesSneakClicks() {
        return keyIn;
    }

    @Override
    public boolean click(float localX, float localY, boolean sneaking) {
        return keyIn && !sneaking && super.click(localX, localY, false);
    }

    @Override
    public boolean click(int zone, float localX, float localY, boolean sneaking, @Nullable Player actor) {
        if (keyIn && !sneaking)
            return super.click(localX, localY, false);
        if (actor == null)
            return false;
        if (keyIn) {
            takeKeyOut(actor);
            return true;
        }
        ItemStack key = takeFrom(actor);
        if (key.isEmpty()) {
            tell(actor, "key_switch_refused");
            return false;
        }
        keyIn = true;
        keyColor = KeyItem.color(key);
        // the key is the part's again: it comes back, blank, when the part is removed
        List<ItemStack> paid = new ArrayList<>(paid());
        paid.add(new ItemStack(CCContent.KEY.get()));
        setPaid(paid);
        sound(PartSound.lid(false));
        return true;
    }

    private void takeKeyOut(Player actor) {
        if (cut == null)
            cut = UUID.randomUUID();
        ItemStack key = new ItemStack(CCContent.KEY.get());
        KeyItem.setCut(key, cut);
        if (keyColor != null)
            KeyItem.setColor(key, keyColor);
        if (actor.getMainHandItem().isEmpty())
            actor.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, key);
        else
            actor.getInventory().placeItemBackInInventory(key);
        keyIn = false;
        keyColor = null;
        // the player has the key now: only the rest is given back with the part
        List<ItemStack> paid = new ArrayList<>();
        boolean taken = false;
        for (ItemStack stack : paid()) {
            if (!taken && stack.getItem() instanceof KeyItem) {
                taken = true;
                if (stack.getCount() > 1) {
                    ItemStack rest = stack.copy();
                    rest.shrink(1);
                    paid.add(rest);
                }
            } else {
                paid.add(stack);
            }
        }
        setPaid(paid);
        sound(PartSound.lid(true));
    }

    /**
     * Takes this switch's key from the player: from the main hand, the off
     * hand, or a Key Ring in a hand or worn. Empty if they have none to hand.
     */
    private ItemStack takeFrom(Player actor) {
        if (cut == null)
            return ItemStack.EMPTY;
        List<ItemStack> places = new ArrayList<>();
        places.add(actor.getMainHandItem());
        places.add(actor.getOffhandItem());
        places.addAll(KeyItem.worn.apply(actor));
        for (ItemStack stack : places)
            if (cut.equals(KeyItem.cut(stack)))
                return stack.split(1);
        HolderLookup.Provider registries = actor.level().registryAccess();
        for (ItemStack ring : places) {
            if (!(ring.getItem() instanceof KeyRingItem))
                continue;
            List<ItemStack> keys = new ArrayList<>(KeyRingItem.keys(ring, registries));
            for (int i = 0; i < keys.size(); i++) {
                if (cut.equals(KeyItem.cut(keys.get(i)))) {
                    ItemStack key = keys.get(i).copy();
                    keys.set(i, ItemStack.EMPTY);
                    KeyRingItem.setKeys(ring, keys, registries);
                    return key;
                }
            }
        }
        return ItemStack.EMPTY;
    }

    /** With its key in, a computer sets it like any switch; without, nothing does. */
    @Override
    public boolean operate(int strength) {
        return keyIn && super.operate(strength);
    }

    private static void tell(Player player, String key) {
        player.displayClientMessage(Component.translatable("gui.create_controlling." + key), true);
    }

    @Override
    protected void saveOptions(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveOptions(tag, registries);
        if (cut != null)
            tag.putUUID(TAG_CUT, cut);
        tag.putBoolean(TAG_KEY_IN, keyIn);
        if (keyColor != null)
            tag.putString(TAG_KEY_COLOR, keyColor.getName());
    }

    @Override
    protected void loadOptions(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadOptions(tag, registries);
        cut = tag.hasUUID(TAG_CUT) ? tag.getUUID(TAG_CUT) : null;
        keyIn = !tag.contains(TAG_KEY_IN) || tag.getBoolean(TAG_KEY_IN);
        keyColor = tag.contains(TAG_KEY_COLOR) ? DyeColor.byName(tag.getString(TAG_KEY_COLOR), null) : null;
    }
}

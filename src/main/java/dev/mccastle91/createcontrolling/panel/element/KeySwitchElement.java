package dev.mccastle91.createcontrolling.panel.element;

import dev.mccastle91.createcontrolling.item.KeyItem;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Key switch: a toggle switch that only turns for whoever holds its key (a
 * Cabinet Key, in a hand or on a Key Ring in a hand or worn, see
 * {@link KeyItem#holds}). The one lockable part on an ordinary console.
 *
 * A new key switch has no key yet. The first click on it with a key in the
 * main hand makes that key its key: a cut key is taken as it is (so a switch
 * can share a key with a cabinet or another switch), a blank is cut to it.
 * Nothing but a hand with the key turns it: no computer, and no click
 * without a player behind it.
 */
public class KeySwitchElement extends SwitchElement {

    public static final String TAG_CUT = "Cut";

    @Nullable
    private UUID cut;

    public KeySwitchElement(PanelElementType<? extends KeySwitchElement> type) {
        super(type);
    }

    /** The cut of the key that turns it, or null while it has none. */
    @Nullable
    public UUID cut() {
        return cut;
    }

    public void setCut(@Nullable UUID cut) {
        this.cut = cut;
    }

    @Override
    public boolean click(float localX, float localY, boolean sneaking) {
        return false;
    }

    @Override
    public boolean click(int zone, float localX, float localY, boolean sneaking, @Nullable Player actor) {
        if (actor == null)
            return false;
        if (cut == null) {
            ItemStack held = actor.getMainHandItem();
            if (!(held.getItem() instanceof KeyItem)) {
                tell(actor, "key_switch_no_key");
                return false;
            }
            cut = KeyItem.cut(held);
            if (cut == null)
                cut = KeyItem.cutBlank(held, actor);
            tell(actor, "key_switch_keyed");
            return true;
        }
        if (!KeyItem.holds(actor, cut)) {
            tell(actor, "key_switch_refused");
            return false;
        }
        return super.click(localX, localY, sneaking);
    }

    /** A key is turned by a hand: nothing else operates it. */
    @Override
    public boolean operate(int strength) {
        return false;
    }

    private static void tell(Player player, String key) {
        player.displayClientMessage(Component.translatable("gui.create_controlling." + key), true);
    }

    @Override
    protected void saveOptions(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveOptions(tag, registries);
        if (cut != null)
            tag.putUUID(TAG_CUT, cut);
    }

    @Override
    protected void loadOptions(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadOptions(tag, registries);
        cut = tag.hasUUID(TAG_CUT) ? tag.getUUID(TAG_CUT) : null;
    }
}

package dev.mccastle91.createcontrolling.panel.element;

import dev.mccastle91.createcontrolling.api.PartOption;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;

import java.util.List;
import java.util.Map;

/**
 * An elevator's call button: on a console that rides a Create elevator, a
 * press sends the cabin to the floor that has the button's number as its
 * name. Create numbers a shaft's floors itself, from 0 at the lowest unless a
 * player names one otherwise, and a name may be negative, so the number runs
 * either side of 0. The button glows while its floor is where the cabin
 * stands or is heading.
 *
 * <p>It has no frequency. The part only knows its floor and that it was
 * pressed; what carries the console calls the floor and lights the button
 * (see compat/create/contraption). Anywhere but on an elevator it is a button
 * that does nothing.
 */
public class FloorButtonElement extends PanelElement implements ColorableElement {

    /** Until 0.2.10: the floor counted from the lowest, which was 1. Read, never written. */
    public static final String TAG_FLOOR = "Floor";
    public static final String TAG_NUMBER = "FloorNumber";
    public static final String TAG_COLOR = "Color";
    public static final String TAG_DARK_NUMBER = "DarkNumber";
    public static final String OPTION_FLOOR = "floor";
    public static final String OPTION_LIGHT_NUMBER = "light_number";
    public static final int MIN_FLOOR = -64;
    public static final int MAX_FLOOR = 64;
    public static final DyeColor DEFAULT_COLOR = DyeColor.GRAY;
    /** How long the cap stays down after a press. */
    private static final int PRESS_TICKS = 6;

    private static final int PRESSED = 1;
    private static final int LIT = 2;

    private int floor = 0;
    private DyeColor color = DEFAULT_COLOR;
    /** The number glows light, as on Create's Contraption Controls, or is printed dark (for a pale cap). */
    private boolean lightNumber = true;

    /** Runtime only; never saved. */
    private int pressTicks;
    private boolean lit;

    public FloorButtonElement(PanelElementType<? extends FloorButtonElement> type) {
        super(type);
    }

    @Override
    public boolean isTransmitter() {
        return false;
    }

    @Override
    public boolean isReceiver() {
        return false;
    }

    @Override
    public boolean takesClicks() {
        return true;
    }

    /** Every press counts, also one on a button still down: the floor is called again. */
    @Override
    public boolean click(float localX, float localY, boolean sneaking) {
        if (pressTicks == 0)
            sound(PartSound.button(true, false));
        pressTicks = PRESS_TICKS;
        return true;
    }

    @Override
    public boolean tick() {
        if (pressTicks <= 0)
            return false;
        pressTicks--;
        if (pressTicks == 0)
            sound(PartSound.button(false, false));
        return pressTicks == 0;
    }

    /** The number of the floor this button calls: the floor's short name on the elevator, read as a number. */
    public int floor() {
        return floor;
    }

    public void setFloor(int floor) {
        this.floor = Mth.clamp(floor, MIN_FLOOR, MAX_FLOOR);
    }

    /** Whether a floor's short name is this button's number ("0", "-1", "12"; "G" is no number). */
    public boolean calls(String shortName) {
        try {
            return shortName != null && Integer.parseInt(shortName.trim(), 10) == floor;
        } catch (NumberFormatException notANumber) {
            return false;
        }
    }

    public boolean lightNumber() {
        return lightNumber;
    }

    public void setLightNumber(boolean lightNumber) {
        this.lightNumber = lightNumber;
    }

    public boolean isPressed() {
        return pressTicks > 0;
    }

    public boolean isLit() {
        return lit;
    }

    /** True if that changed it (the caller syncs). */
    public boolean setLit(boolean lit) {
        if (this.lit == lit)
            return false;
        this.lit = lit;
        return true;
    }

    @Override
    public int displayStrength() {
        return (pressTicks > 0 ? PRESSED : 0) | (lit ? LIT : 0);
    }

    @Override
    public void applyDisplayStrength(int strength) {
        pressTicks = (strength & PRESSED) != 0 ? 1 : 0;
        lit = (strength & LIT) != 0;
    }

    @Override
    public DyeColor color() {
        return color;
    }

    @Override
    public void setColor(DyeColor color) {
        this.color = color == null ? DEFAULT_COLOR : color;
    }

    @Override
    public List<PartOption> options() {
        return List.of(
                PartOption.stepper(OPTION_FLOOR,
                        Component.translatable("gui.create_controlling.floor", floor), floor, MIN_FLOOR, MAX_FLOOR, 1),
                PartOption.toggle(OPTION_LIGHT_NUMBER, Component.translatable(lightNumber
                        ? "gui.create_controlling.floor_number.light" : "gui.create_controlling.floor_number.dark"),
                        lightNumber));
    }

    @Override
    public boolean setOption(String key, int value) {
        if (OPTION_FLOOR.equals(key))
            setFloor(value);
        else if (OPTION_LIGHT_NUMBER.equals(key))
            lightNumber = value != 0;
        else
            return false;
        return true;
    }

    @Override
    public void describe(Map<String, Object> out) {
        out.put("floor", floor);
    }

    @Override
    protected void saveOptions(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt(TAG_NUMBER, floor);
        tag.putString(TAG_COLOR, color.getName());
        if (!lightNumber)
            tag.putBoolean(TAG_DARK_NUMBER, true);
    }

    @Override
    protected void loadOptions(CompoundTag tag, HolderLookup.Provider registries) {
        // a button saved before floors went by their numbers counted from 1 at the lowest floor,
        // which Create numbers 0: one less calls the same floor in a shaft nobody renumbered
        if (tag.contains(TAG_NUMBER))
            setFloor(tag.getInt(TAG_NUMBER));
        else
            setFloor(tag.contains(TAG_FLOOR) ? tag.getInt(TAG_FLOOR) - 1 : 0);
        setColor(DyeColor.byName(tag.getString(TAG_COLOR), DEFAULT_COLOR));
        lightNumber = !tag.getBoolean(TAG_DARK_NUMBER);
    }
}

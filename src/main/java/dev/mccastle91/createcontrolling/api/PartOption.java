package dev.mccastle91.createcontrolling.api;

import net.minecraft.network.chat.Component;

/**
 * One setting of a component that the Console Designer shows when the
 * component is selected, without the designer knowing the component. A
 * component lists its options from {@code PanelElement.options()} and takes
 * the new value in {@code PanelElement.setOption(key, value)}, on the server.
 *
 * A toggle is one button that reads {@code label} and is green while on; a
 * stepper is {@code label} between a - and a + button. In both, the label is
 * the whole text shown, so it carries the value where that helps
 * ("Delay: 5 t"). The designer shows up to four options per component.
 * A text is a box with an Apply button (two rows); a picture or sound steps
 * through what the client's packs offer. These three arrive in
 * {@code setTextOption(key, value)}.
 *
 * @param key   what {@code setOption} is called with; unique within the component
 * @param value the current value; a toggle's is 0 or 1
 * @param min   lowest value a stepper sends
 * @param max   highest value a stepper sends; a text's longest length
 * @param step  how far one click of - or + moves a stepper
 * @param text   a text's, picture's or sound's current value
 * @param source a picture's texture folder or a sound's event prefix
 */
public record PartOption(String key, Kind kind, Component label, int value, int min, int max, int step,
                         String text, String source, boolean allowsNone) {

    public enum Kind { TOGGLE, STEPPER, TEXT, PICTURE, SOUND }

    public PartOption(String key, Kind kind, Component label, int value, int min, int max, int step) {
        this(key, kind, label, value, min, max, step, "", "", false);
    }

    public static PartOption toggle(String key, Component label, boolean on) {
        return new PartOption(key, Kind.TOGGLE, label, on ? 1 : 0, 0, 1, 1);
    }

    public static PartOption stepper(String key, Component label, int value, int min, int max, int step) {
        return new PartOption(key, Kind.STEPPER, label, value, min, max, Math.max(1, step));
    }

    public static PartOption text(String key, Component label, String current, int maxLength) {
        return new PartOption(key, Kind.TEXT, label, 0, 0, Math.max(1, maxLength), 1,
                current == null ? "" : current, "", true);
    }

    public static PartOption picture(String key, Component label, String currentId, String folder, boolean allowsNone) {
        return new PartOption(key, Kind.PICTURE, label, 0, 0, 0, 1, currentId == null ? "" : currentId, folder,
                allowsNone);
    }

    public static PartOption sound(String key, Component label, String currentId, String prefix, boolean allowsNone) {
        return new PartOption(key, Kind.SOUND, label, 0, 0, 0, 1, currentId == null ? "" : currentId, prefix,
                allowsNone);
    }

    public boolean takesText() {
        return kind == Kind.TEXT || kind == Kind.PICTURE || kind == Kind.SOUND;
    }

    public int rows() {
        return kind == Kind.TEXT ? 2 : 1;
    }

    /** The value a click sends: a toggle flips; a stepper moves one step, staying within its range. */
    public int next(boolean up) {
        if (kind == Kind.TOGGLE)
            return value == 0 ? 1 : 0;
        return Math.max(min, Math.min(max, value + (up ? step : -step)));
    }
}

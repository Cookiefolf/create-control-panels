package dev.mccastle91.createcontrolling.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * One track with two handles: the lowest and the highest of a range of whole
 * numbers from 0 up. The handles stand either side of the range, each carrying
 * its number, so they can come together on one value without ever lying on top
 * of each other, and neither can be dragged past the other. The track outside
 * them is hatched ({@link ConsoleGui#sliderBlocked}).
 *
 * Create's Threshold Switch had this idea before Create 6 (two bounds on a
 * lane, moved with the mouse wheel, the part outside them greyed); Create 6
 * replaced it with two number boxes. The wheel works here as it did there:
 * over a handle, or on the side of the track nearer to it, it steps that end
 * by one.
 *
 * Laid out in whole screen pixels: every value is a 3 px cell with a notch in
 * its middle, cells are 2 px apart, and the handles are 20 px wide.
 */
public class RangeSlider extends AbstractWidget {

    /** Told of each change as it is made: which end moved, and where to. */
    public interface Listener {
        void changed(boolean lowEnd, int value);
    }

    public static final int HEIGHT = 14;
    /** A handle's width: room for two digits. */
    static final int HANDLE = 20;
    /** From one value's cell to the next. */
    static final int STEP = 5;
    /** A value's cell on the track: what is left between the handles when they meet. */
    static final int CELL = 3;

    private final int top;
    private final Listener listener;
    private Supplier<CasingTheme> theme = () -> null;
    /** Whether the mouse button that grabbed a handle is still down (the screen knows; see the designer's {@code held}). */
    private BooleanSupplier held = () -> false;

    private int low;
    private int high;
    /** The end being dragged, as of the last click on the widget. */
    private boolean grabbedLow;
    /** Where on the grabbed handle the mouse holds it, px from the handle's left edge. */
    private int grabOffset;

    /** A slider for 0 to {@code top}; it is {@link #width(int)} wide. */
    public RangeSlider(int x, int y, int top, Component name, Listener listener) {
        super(x, y, width(top), HEIGHT, name);
        this.top = top;
        this.high = top;
        this.listener = listener;
    }

    public RangeSlider themed(Supplier<CasingTheme> theme) {
        this.theme = theme;
        return this;
    }

    public RangeSlider heldWhen(BooleanSupplier held) {
        this.held = held;
        return this;
    }

    /** Shows a range that was set elsewhere; the screen calls this while the slider isn't being dragged. */
    public void sync(int low, int high) {
        this.low = Mth.clamp(low, 0, top);
        this.high = Mth.clamp(high, this.low, top);
    }

    public int low() {
        return low;
    }

    public int high() {
        return high;
    }

    // --- Geometry, in px from the slider's left edge ---------------------------------

    /** How wide a slider for 0 to {@code top} is. */
    public static int width(int top) {
        return 2 * HANDLE + top * STEP + CELL;
    }

    /** Left edge of the low handle: it ends where the cell of its value begins. */
    static int lowHandleX(int low) {
        return low * STEP;
    }

    /** Left edge of the high handle: it begins where the cell of its value ends. */
    static int highHandleX(int high) {
        return HANDLE + high * STEP + CELL;
    }

    /** The notch in the middle of a value's cell. */
    static int notchX(int value) {
        return HANDLE + value * STEP + CELL / 2;
    }

    /** The lowest value for a low handle whose left edge is dragged to {@code handleX}: never past the highest. */
    static int lowAt(int handleX, int high) {
        return Mth.clamp(Math.round(handleX / (float) STEP), 0, high);
    }

    /** The highest value for a high handle whose left edge is dragged to {@code handleX}: never below the lowest. */
    static int highAt(int handleX, int low, int top) {
        return Mth.clamp(Math.round((handleX - HANDLE - CELL) / (float) STEP), low, top);
    }

    /**
     * Which end a click at {@code x} takes hold of: the handle under it, else
     * the handle on that side, and between the two the nearer one.
     */
    static boolean grabsLow(int x, int low, int high) {
        int lowEnd = lowHandleX(low) + HANDLE, highStart = highHandleX(high);
        if (x < lowEnd)
            return true;
        if (x >= highStart)
            return false;
        return x - lowEnd < highStart - x;
    }

    /**
     * Where a click at {@code x} holds the handle it grabs. On the handle
     * itself, where it was clicked. Off it, by the edge that brings the handle
     * just up to the mouse, so a click beside a handle moves it one step, not three.
     */
    static int grabOffset(int x, boolean lowEnd, int low, int high) {
        int handleX = lowEnd ? lowHandleX(low) : highHandleX(high);
        if (x >= handleX && x < handleX + HANDLE)
            return x - handleX;
        return x < handleX ? 0 : HANDLE;
    }

    // --- Input -------------------------------------------------------------------------

    @Override
    public void onClick(double mouseX, double mouseY) {
        int x = (int) Math.floor(mouseX) - getX();
        grabbedLow = grabsLow(x, low, high);
        grabOffset = grabOffset(x, grabbedLow, low, high);
        dragTo(mouseX);
    }

    @Override
    protected void onDrag(double mouseX, double mouseY, double dragX, double dragY) {
        dragTo(mouseX);
    }

    private void dragTo(double mouseX) {
        int handleX = (int) Math.floor(mouseX) - getX() - grabOffset;
        if (grabbedLow)
            setLow(lowAt(handleX, high));
        else
            setHigh(highAt(handleX, low, top));
    }

    /** One notch of the wheel steps the end the mouse is nearer to; a step that would cross the other end does nothing. */
    private boolean scroll(double mouseX, double delta) {
        int step = (int) Math.signum(delta);
        if (step == 0 || !visible || !active)
            return false;
        if (grabsLow((int) Math.floor(mouseX) - getX(), low, high))
            setLow(Mth.clamp(low + step, 0, high));
        else
            setHigh(Mth.clamp(high + step, low, top));
        return true;
    }

    //? if >=1.21 {
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return scroll(mouseX, scrollY);
    }
    //?} else {
    /*@Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        return scroll(mouseX, delta);
    }
    *///?}

    private void setLow(int value) {
        if (value == low)
            return;
        low = value;
        listener.changed(true, value);
    }

    private void setHigh(int value) {
        if (value == high)
            return;
        high = value;
        listener.changed(false, value);
    }

    // --- Drawing -----------------------------------------------------------------------

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int x0 = getX(), y = getY(), trackY = y + 3;
        CasingTheme theme = this.theme.get();
        ConsoleGui.sliderTrack(graphics, theme, x0, trackY, width);
        for (int value = low; value <= high; value++) {
            int notch = x0 + notchX(value);
            graphics.fill(notch, trackY + 1, notch + 1, trackY + 7, StyleColor.SLIDER_NOTCH.argb());
        }
        int lowX = x0 + lowHandleX(low), highX = x0 + highHandleX(high);
        // what lies outside the handles is out of the range
        ConsoleGui.sliderBlocked(graphics, theme, x0 + 1, trackY, lowX - x0 - 1);
        ConsoleGui.sliderBlocked(graphics, theme, highX + HANDLE, trackY, x0 + width - 1 - highX - HANDLE);

        boolean dragging = held.getAsBoolean();
        boolean over = isHovered() && !dragging;
        boolean overLow = over && grabsLow(mouseX - x0, low, high);
        handle(graphics, theme, lowX, y, low, dragging ? grabbedLow : overLow);
        handle(graphics, theme, highX, y, high, dragging ? !grabbedLow : over && !overLow);
    }

    private static void handle(GuiGraphics graphics, CasingTheme theme, int x, int y, int value, boolean lit) {
        Font font = Minecraft.getInstance().font;
        String text = Integer.toString(value);
        ConsoleGui.sliderHandle(graphics, theme, x, y, HANDLE, lit);
        // the last column of a glyph is its spacing: leave it out when centring
        graphics.drawString(font, text, x + (HANDLE - (font.width(text) - 1) + 1) / 2, y + 3, StyleColor.SLIDER_TEXT.argb(), false);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}

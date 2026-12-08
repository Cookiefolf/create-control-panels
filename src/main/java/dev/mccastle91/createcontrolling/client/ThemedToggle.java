package dev.mccastle91.createcontrolling.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * An on/off switch in the look of the designer's sliders: its name on the
 * left, and on the right a short track with a handle that stands at the left
 * end while off and at the right end, on a green track, while on. Built from
 * the slider's own textures, so it follows the theme and any resource pack
 * that redraws them. A click anywhere on it, the name included, flips it.
 */
public class ThemedToggle extends ThemedButton {

    /** The switch itself: its track, and the handle that slides along it. */
    static final int TRACK = 22;
    static final int HANDLE = 10;
    /** Between the name and the track. */
    private static final int GAP = 3;

    public ThemedToggle(int x, int y, int width, Component name, OnPress onPress) {
        super(x, y, width, 14, name, onPress);
    }

    /** Switched on: the handle stands at the right end, on green. */
    public void setOn(boolean on) {
        setGreen(on);
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        Font font = Minecraft.getInstance().font;
        CasingTheme theme = theme();
        boolean on = isGreen();
        int trackX = getX() + width - TRACK, trackY = getY() + 3;
        ConsoleGui.sliderTrack(graphics, theme, trackX, trackY, TRACK);
        if (on)
            graphics.fill(trackX + 1, trackY + 1, trackX + TRACK - 1, trackY + 7, StyleColor.TOGGLE_ON.argb());
        ConsoleGui.sliderHandle(graphics, theme, on ? trackX + TRACK - HANDLE : trackX, getY(), HANDLE,
                active && isHovered());

        // the name, drawn smaller rather than run under the switch (a translation, usually)
        int room = width - TRACK - GAP;
        Component name = getMessage();
        int textWidth = font.width(name);
        float scale = ConsoleGui.fitScale(textWidth, room);
        String text = textWidth * scale <= room + 0.5f ? name.getString()
                : ConsoleGui.cutToFit(font, name.getString(), (int) (room / scale));
        graphics.pose().pushPose();
        graphics.pose().translate(getX(), getY() + 3 + (1 - scale) * 4, 0);
        graphics.pose().scale(scale, scale, 1f);
        graphics.drawString(font, text, 0, 0, (active ? StyleColor.TEXT : StyleColor.BUTTON_TEXT_DISABLED).argb());
        graphics.pose().popPose();
    }
}

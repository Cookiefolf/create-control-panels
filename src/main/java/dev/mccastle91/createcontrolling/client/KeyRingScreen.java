package dev.mccastle91.createcontrolling.client;

import dev.mccastle91.createcontrolling.item.KeyRingMenu;
import dev.mccastle91.createcontrolling.util.McCompat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** The Key Ring's window: a one-row chest, drawn from the game's own chest texture. */
public class KeyRingScreen extends AbstractContainerScreen<KeyRingMenu> {

    private static final ResourceLocation CHEST = McCompat.id("minecraft", "textures/gui/container/generic_54.png");
    /** Title and one row of slots, as the chest screen cuts its texture. */
    private static final int TOP = 18 + 17;

    public KeyRingScreen(KeyRingMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = 114 + 18;
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        //? if <1.21 {
        /*renderBackground(graphics);
        *///?}
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = (width - imageWidth) / 2, y = (height - imageHeight) / 2;
        graphics.blit(CHEST, x, y, 0, 0, imageWidth, TOP);
        graphics.blit(CHEST, x, y + TOP, 0, 126, imageWidth, 96);
    }
}

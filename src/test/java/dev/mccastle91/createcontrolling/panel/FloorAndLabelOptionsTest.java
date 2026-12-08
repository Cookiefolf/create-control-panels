package dev.mccastle91.createcontrolling.panel;

import dev.mccastle91.createcontrolling.panel.element.FloorButtonElement;
import dev.mccastle91.createcontrolling.panel.element.LabelElement;
import dev.mccastle91.createcontrolling.panel.element.PanelElements;
import net.minecraft.SharedConstants;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A floor button's number (0 and below included) and a label's glow. */
class FloorAndLabelOptionsTest {

    private static HolderLookup.Provider registries;

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        PanelElements.init();
        registries = VanillaRegistries.createLookup();
    }

    @Test
    void floorNumbersRunEitherSideOfZero() {
        FloorButtonElement button = PanelElements.FLOOR_BUTTON.create();
        assertEquals(0, button.floor(), "a new button calls floor 0, Create's number for the lowest floor");
        button.setFloor(-3);
        assertEquals(-3, button.floor());
        button.setFloor(-1000);
        assertEquals(FloorButtonElement.MIN_FLOOR, button.floor());
        button.setFloor(1000);
        assertEquals(FloorButtonElement.MAX_FLOOR, button.floor());

        PanelLayout layout = new PanelLayout();
        layout.addElement(button);
        for (int floor : new int[] { 0, -1, -12, 7 }) {
            CompoundTag op = new CompoundTag();
            op.putString(PanelEditOps.KEY_OP, PanelEditOps.OP_SET_OPTION);
            op.putUUID("Id", button.id());
            op.putString("Key", FloorButtonElement.OPTION_FLOOR);
            op.putInt("Value", floor);
            assertTrue(PanelEditOps.applyToLayout(layout, op, registries, CostPayer.FREE));
            PanelLayout loaded = PanelLayout.load(layout.save(registries), registries);
            assertEquals(floor, ((FloorButtonElement) loaded.elements().get(0)).floor(), "floor " + floor + " survives a save");
        }
    }

    @Test
    void aButtonCallsTheFloorNamedByItsNumber() {
        FloorButtonElement button = PanelElements.FLOOR_BUTTON.create();
        button.setFloor(0);
        assertTrue(button.calls("0"));
        assertFalse(button.calls("1"));
        assertFalse(button.calls("G"), "a floor named in letters has no number");
        assertFalse(button.calls(""));
        button.setFloor(-1);
        assertTrue(button.calls("-1"));
        assertTrue(button.calls(" -1 "));
        assertFalse(button.calls("1"));
    }

    @Test
    void aButtonSavedBeforeFloorNumbersKeepsItsFloor() {
        PanelLayout layout = new PanelLayout();
        FloorButtonElement button = PanelElements.FLOOR_BUTTON.create();
        button.setFloor(5);
        layout.addElement(button);
        CompoundTag saved = layout.save(registries);
        // as 0.2.9 and 0.2.10 wrote it: the third floor from the bottom, counted from 1
        assertTrue(rewrite(saved), "the saved layout should hold the button's floor");
        PanelLayout loaded = PanelLayout.load(saved, registries);
        assertEquals(2, ((FloorButtonElement) loaded.elements().get(0)).floor(),
                "third from the bottom is the floor Create numbers 2");
    }

    /** Swaps the new floor tag for the old one holding 3, wherever in the tag the button is saved. */
    private static boolean rewrite(Tag tag) {
        if (tag instanceof CompoundTag compound) {
            if (compound.contains(FloorButtonElement.TAG_NUMBER)) {
                compound.remove(FloorButtonElement.TAG_NUMBER);
                compound.putInt(FloorButtonElement.TAG_FLOOR, 3);
                return true;
            }
            for (String key : compound.getAllKeys())
                if (rewrite(compound.get(key)))
                    return true;
        } else if (tag instanceof ListTag list) {
            for (Tag entry : list)
                if (rewrite(entry))
                    return true;
        }
        return false;
    }

    @Test
    void aLabelGlowsWhenToldToAndStaysSo() {
        PanelLayout layout = new PanelLayout();
        LabelElement label = PanelElements.LABEL.create();
        layout.addElement(label);
        assertFalse(label.glowing(), "labels start unlit");

        CompoundTag op = new CompoundTag();
        op.putString(PanelEditOps.KEY_OP, PanelEditOps.OP_SET_OPTION);
        op.putUUID("Id", label.id());
        op.putString("Key", "glow");
        op.putBoolean("Value", true);
        assertTrue(PanelEditOps.applyToLayout(layout, op, registries, CostPayer.FREE));
        assertTrue(label.glowing());
        PanelLayout loaded = PanelLayout.load(layout.save(registries), registries);
        assertTrue(((LabelElement) loaded.elements().get(0)).glowing(), "the glow survives a save");

        op.putBoolean("Value", false);
        assertTrue(PanelEditOps.applyToLayout(layout, op, registries, CostPayer.FREE));
        loaded = PanelLayout.load(layout.save(registries), registries);
        assertFalse(((LabelElement) loaded.elements().get(0)).glowing());
    }
}

package dev.mccastle91.createcontrolling.config;

import java.util.function.Supplier;

/** Client config (each player's own preferences); values flow into the CCConfig holder. */
public final class CCClientConfigSpec {

    //? if neoforge {
    private static final net.neoforged.neoforge.common.ModConfigSpec.Builder BUILDER =
            new net.neoforged.neoforge.common.ModConfigSpec.Builder();
    //?} else {
    /*private static final net.minecraftforge.common.ForgeConfigSpec.Builder BUILDER =
            new net.minecraftforge.common.ForgeConfigSpec.Builder();
    *///?}

    private static final Supplier<Boolean> ANALOG_POPUP = BUILDER
            .comment("Holding right-click on a knob or slider lets you drag the mouse to set it.",
                    "false: the part on the console moves as you drag.",
                    "true: a small window with a copy of the part opens while you hold, and closes when you let go.")
            .define("analogPopup", false);

    private static final Supplier<Boolean> DESIGNER_PREVIEW = BUILDER
            .comment("Draws the console in 3D beside the Console Designer when the window leaves room for it.")
            .define("designerPreview", true);
    private static final Supplier<Boolean> PART_SOUNDS = BUILDER
            .comment("Whether you hear buttons, switches and knobs on consoles being worked. Other players still hear them.")
            .define("partSounds", true);
    private static final Supplier<Boolean> LEFT_CLICK_OPERATES_PARTS = BUILDER
            .comment("A left click on a button, switch, knob or slider works it instead of starting to break the console.",
                    "On a knob or slider it steps down one, where the use key steps up.",
                    "With a pickaxe, an axe, a wrench or a clipboard in hand the click is left alone.",
                    "The Operate Console Part key (Controls) works parts whatever this is set to.")
            .define("leftClickOperatesParts", false);
    private static final Supplier<Boolean> CREATIVE_LEFT_CLICK_BREAKS = BUILDER
            .comment("Only matters with leftClickOperatesParts on, in creative mode, where one left click breaks a block.",
                    "false: a left click on a console that misses its buttons and switches does nothing,",
                    "so a near miss can't break it. Hold a pickaxe, an axe or a wrench to break it.",
                    "true: such a click breaks the console, as it does with leftClickOperatesParts off.")
            .define("creativeLeftClickBreaksConsoles", false);

    // Built last: static initializers run in declaration order
    //? if neoforge {
    public static final net.neoforged.neoforge.common.ModConfigSpec SPEC = BUILDER.build();
    //?} else {
    /*public static final net.minecraftforge.common.ForgeConfigSpec SPEC = BUILDER.build();
    *///?}

    private CCClientConfigSpec() {
    }

    public static void apply() {
        CCConfig.analogPopup = ANALOG_POPUP.get();
        CCConfig.designerPreview = DESIGNER_PREVIEW.get();
        CCConfig.partSounds = PART_SOUNDS.get();
        CCConfig.leftClickOperatesParts = LEFT_CLICK_OPERATES_PARTS.get();
        CCConfig.creativeLeftClickBreaksConsoles = CREATIVE_LEFT_CLICK_BREAKS.get();
    }
}

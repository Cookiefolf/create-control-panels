//? if forge {
/*package dev.mccastle91.createcontrolling.compat.drivebywire;

import dev.mccastle91.createcontrolling.compat.create.CopycatConsoleBlock;
import dev.mccastle91.createcontrolling.compat.create.WrenchablePanelBlock;
import dev.mccastle91.createcontrolling.panel.PanelBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

/^*
 * Optional Drive-By-Wire integration (Forge 1.20.1, the only version that mod
 * exists for; it works on Valkyrien Skies ships): every control on a console
 * is a wire source of its own and every lamp and meter a place a wire can
 * end, as with Drive-By-Sable's cables on 1.21.1. Nothing outside this
 * package refers to Drive-By-Wire's classes, and this class is only ever
 * loaded when the mod is present: check {@link #MOD_ID} first.
 ^/
public final class DriveByWireCompat {

    public static final String MOD_ID = "drivebywire";

    private DriveByWireCompat() {
    }

    public static void init() {
        PanelBlockEntity.addLayoutListener(ConsoleWires::layoutReady);
        PanelBlockEntity.addSignalListener(ConsoleWires::signalChanged);
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END)
                ConsoleWires.tick();
        });
        MinecraftForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> ConsoleWires.forget());
        if (FMLEnvironment.dist == Dist.CLIENT)
            WireClient.init();
    }

    // Drive-By-Wire finds its sources by an interface on the block, so with it
    // installed the consoles register as these subclasses; same ids, same block entity

    public static WrenchablePanelBlock consoleBlock(BlockBehaviour.Properties properties, dev.mccastle91.createcontrolling.panel.CabinetKind cabinet) {
        return new WireConsoleBlock(properties, cabinet);
    }

    public static CopycatConsoleBlock copycatConsoleBlock(BlockBehaviour.Properties properties, dev.mccastle91.createcontrolling.panel.CabinetKind cabinet) {
        return new WireCopycatConsoleBlock(properties, cabinet);
    }
}
*///?}

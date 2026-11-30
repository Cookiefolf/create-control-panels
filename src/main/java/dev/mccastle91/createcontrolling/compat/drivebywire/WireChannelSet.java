//? if forge {
/*package dev.mccastle91.createcontrolling.compat.drivebywire;

import edn.stratodonut.drivebywire.wire.IChannelSet;

import javax.annotation.Nonnull;

/^*
 * The channel set Drive-By-Wire 0.1.1's wire tool steps through while a
 * console is its source: the console's controls. There is one for the client,
 * since the tool has one source at a time. Only ever loaded with 0.1.1 or
 * later: 0.1.0 has no such interface.
 ^/
final class WireChannelSet implements IChannelSet {

    static final WireChannelSet INSTANCE = new WireChannelSet();

    /^* Empty until the tool first steps: the first step then lands on the control aimed at. ^/
    private String current = "";

    private WireChannelSet() {
    }

    /^* The set for the source the wire tool has selected, starting over if that is a new selection. ^/
    static IChannelSet forSelection() {
        if (ConsoleWires.CLIENT_FRESH.getAsBoolean())
            INSTANCE.current = "";
        return INSTANCE;
    }

    @Nonnull
    @Override
    public String currentChannel() {
        return current.isEmpty() ? ConsoleWires.WORLD_CHANNEL : current;
    }

    @Nonnull
    @Override
    public String nextChannel() {
        current = ConsoleWires.CLIENT_NEXT.apply(current, true);
        return currentChannel();
    }

    @Nonnull
    @Override
    public String previousChannel() {
        current = ConsoleWires.CLIENT_NEXT.apply(current, false);
        return currentChannel();
    }
}
*///?}

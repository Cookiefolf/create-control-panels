//? if forge {
/*package dev.mccastle91.createcontrolling.compat.drivebywire;

import edn.stratodonut.drivebywire.wire.IChannelSet;
import edn.stratodonut.drivebywire.wire.MultiChannelWireSource;

import javax.annotation.Nonnull;
import java.util.List;

/^*
 * What makes a console block a Drive-By-Wire source with one channel per
 * control: the interface its wire tool looks for on a block. That interface
 * changed between Drive-By-Wire 0.1.0 (a list of channels and a "next" that
 * is handed the current one) and 0.1.1 (a channel set that keeps its own
 * place), and both are in use, so a console answers both. The methods of the
 * older one are plain methods here: 0.1.1, which this is built against, no
 * longer declares them, and 0.1.0 finds them by their names.
 *
 * <p>Neither form says which block is asked, only which kind, and a console's
 * channels are its own parts. The wire tool only ever asks on a client, about
 * the source it has just selected, so the answers come from there (see
 * WireClient).
 ^/
public interface WireConsole extends MultiChannelWireSource {

    // --- Drive-By-Wire 0.1.1 -------------------------------------------------

    @Nonnull
    @Override
    default IChannelSet wire$getChannelSet() {
        return WireChannelSet.forSelection();
    }

    // --- Drive-By-Wire 0.1.0 -------------------------------------------------

    default List<String> wire$getChannels() {
        return ConsoleWires.CLIENT_CHANNELS.get();
    }

    default String wire$nextChannel(String current, boolean forward) {
        return ConsoleWires.CLIENT_NEXT.apply(current, forward);
    }
}
*///?}

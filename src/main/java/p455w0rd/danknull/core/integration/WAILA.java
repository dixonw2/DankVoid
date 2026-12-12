package p455w0rd.danknull.core.integration;

import mcp.mobius.waila.api.IWailaRegistrar;
import net.minecraftforge.fml.common.event.FMLInterModComms;
import p455w0rd.danknull.DankNull;
import p455w0rd.danknull.blocks.tiles.TileDankNullDock;
import p455w0rd.danknull.core.integration.waila.WAILADankNullDockProvider;

/**
 * @author p455w0rd
 */
public class WAILA {

    public static void init() {
        DankNull.log.info("WAILA integration: Enabled");
        FMLInterModComms.sendMessage("waila", "register", WAILA.class.getName() + ".callbackRegister");
    }

    public static void callbackRegister(final IWailaRegistrar registrar) {
        final WAILADankNullDockProvider dockProvider = new WAILADankNullDockProvider();
        registrar.registerBodyProvider(dockProvider, TileDankNullDock.class);
        registrar.registerNBTProvider(dockProvider, TileDankNullDock.class);
    }

}

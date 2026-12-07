package p455w0rd.danknull.core.integration;

import mcp.mobius.waila.api.IWailaRegistrar;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.common.event.FMLInterModComms;
import p455w0rd.danknull.DankNull;
import p455w0rd.danknull.blocks.tiles.TileDankNullDock;
import p455w0rd.danknull.blocks.tiles.TileDankNullDockReplica;
import p455w0rd.danknull.core.integration.waila.WAILADankNullDockProvider;
import p455w0rdslib.LibGlobals.Mods;

/**
 * @author p455w0rd
 */
public class WAILA {

    public static String toolTipEnclose = TextFormatting.BOLD + "" + TextFormatting.GREEN + "=====================";

    public static void init() {
        DankNull.log.info("Waila Integation: Enabled");
        FMLInterModComms.sendMessage(Mods.WAILA.getId(), "register", WAILA.class.getName() + ".callbackRegister");
    }

    public static void callbackRegister(final IWailaRegistrar registrar) {
        final WAILADankNullDockProvider dockProvider = new WAILADankNullDockProvider();
        registrar.registerBodyProvider(dockProvider, TileDankNullDock.class);
        registrar.registerStackProvider(dockProvider, TileDankNullDock.class);
        registrar.registerBodyProvider(dockProvider, TileDankNullDockReplica.class);
        registrar.registerNBTProvider(dockProvider, TileDankNullDockReplica.class);
    }

}

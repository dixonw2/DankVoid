package p455w0rd.danknull;

import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.event.FMLServerStoppingEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import p455w0rd.danknull.core.CommonProxy;
import p455w0rd.danknull.core.Events;

@Mod(modid = DankNull.MOD_ID, name = DankNull.NAME, version = DankNull.VERSION, dependencies = DankNull.DEPENDENCIES, guiFactory = DankNull.GUI_FACTORY, acceptedMinecraftVersions = "[1.12.2]", certificateFingerprint = "@FINGERPRINT@")
public class DankNull {

    public static final String MOD_ID = "danknull";
    public static final String NAME = "/dank/void";
    public static final String VERSION = "@VERSION@";

    public static final String DEPENDENCIES = "after:stg;after:jei;after:waila;after:theoneprobe;after:nei;after:bogosorter;after:modularui";
    public static final String CLIENT_PROXY = "p455w0rd.danknull.client.ClientProxy";
    public static final String SERVER_PROXY = "p455w0rd.danknull.core.CommonProxy";
    public static final String GUI_FACTORY = "p455w0rd.danknull.core.config.GuiFactory";

    public static final Logger log = LogManager.getLogger(DankNull.MOD_ID);

    @SidedProxy(clientSide = DankNull.CLIENT_PROXY, serverSide = DankNull.SERVER_PROXY)
    public static CommonProxy proxy;

    @Mod.Instance(DankNull.MOD_ID)
    public static DankNull instance;

    @Mod.EventHandler
    public void preInit(final FMLPreInitializationEvent event) {
        proxy.preInit(event);
    }

    @Mod.EventHandler
    public void init(final FMLInitializationEvent event) {
        proxy.init(event);
    }

    @Mod.EventHandler
    public void postInit(final FMLPostInitializationEvent event) {
        proxy.postInit(event);
    }

    @Mod.EventHandler
    public void serverStarting(final FMLServerStartingEvent event) {
        proxy.serverStarting(event);
    }

    @Mod.EventHandler
    public void serverStopping(final FMLServerStoppingEvent event) {
        // release the auto sort pause a player could be holding
        FMLCommonHandler.instance().getMinecraftServerInstance().getPlayerList().getPlayers()
                .forEach(Events::resumeAutoSort);
    }
}

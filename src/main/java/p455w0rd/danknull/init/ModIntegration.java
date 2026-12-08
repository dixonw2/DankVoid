package p455w0rd.danknull.init;

import net.minecraftforge.fml.common.Loader;
import p455w0rd.danknull.DankNull;
import p455w0rd.danknull.core.integration.BogoSorter;
import p455w0rd.danknull.core.integration.ItemScroller;
import p455w0rd.danknull.core.integration.MouseTweaks;
import p455w0rd.danknull.core.integration.TOP;
import p455w0rd.danknull.core.integration.WAILA;

import net.minecraftforge.fml.common.event.FMLInterModComms;
import p455w0rd.danknull.inventory.slot.SlotDankNull;

/**
 * @author p455w0rd
 */
public class ModIntegration {

    public static void preInit() {
        if (Loader.isModLoaded("theoneprobe")) {
            TOP.init();
        } else {
            DankNull.log.info("The One Probe integration: Disabled");
        }

        // forcefully blacklist dank in cpw's Inventory Sorter to prevent dank
        // corruption
        FMLInterModComms.sendMessage("inventorysorter", "slotblacklist",
                SlotDankNull.class.getName());
    }

    public static void init() {
        if (Loader.isModLoaded("waila")) {
            WAILA.init();
        } else {
            DankNull.log.info("Waila Integation: Disabled");
        }
    }

    public static void postInit() {
        if (Loader.isModLoaded("mousetweaks")) {
            MouseTweaks.init();
        }
        if (Loader.isModLoaded("itemscroller")) {
            ItemScroller.blackListSlots();
        }
        if (Loader.isModLoaded("bogosorter") && Loader.isModLoaded("modularui")) {
            BogoSorter.init();
        }
    }

}

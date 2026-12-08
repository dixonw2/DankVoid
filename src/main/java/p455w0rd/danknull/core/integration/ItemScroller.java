package p455w0rd.danknull.core.integration;

import net.minecraftforge.fml.common.Loader;
import p455w0rd.danknull.inventory.slot.SlotDankNull;

/**
 * @author p455w0rd
 */
public class ItemScroller {

    public static void blackListSlots() {
        if (Loader.isModLoaded("itemscroller")) {
            fi.dy.masa.itemscroller.config.Configs.SLOT_BLACKLIST.add(SlotDankNull.class.getName());
        }
    }

}

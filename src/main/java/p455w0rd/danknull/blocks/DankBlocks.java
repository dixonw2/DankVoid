package p455w0rd.danknull.blocks;

import net.minecraft.block.Block;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import p455w0rd.danknull.DankNull;

/**
 * @author p455w0rd
 */
@EventBusSubscriber(modid = DankNull.MOD_ID)
public class DankBlocks {

    public static final BlockDankNullDock DANKNULL_DOCK = new BlockDankNullDock();
    @SubscribeEvent
    public static void registerBlocks(final RegistryEvent.Register<Block> event) {
        event.getRegistry().register(DANKNULL_DOCK);
    }

}

package p455w0rd.danknull.blocks;

import net.minecraft.block.Block;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import p455w0rd.danknull.DankNull;
import p455w0rdslib.api.client.IModelHolder;

/**
 * @author p455w0rd
 */
@EventBusSubscriber(modid = DankNull.MOD_ID)
public class DankBlocks {

    public static final BlockDankNullDock DANKNULL_DOCK = new BlockDankNullDock();
    public static final BlockDankNullDockReplica DANKNULL_DOCK_REPLICA = new BlockDankNullDockReplica();
    private static final Block[] BLOCK_ARRAY = new Block[]{
            DANKNULL_DOCK, DANKNULL_DOCK_REPLICA
    };

    public static void registerModels() {
        for (final Block block : getBlocks()) {
            if (block instanceof IModelHolder) {
                ((IModelHolder) block).initModel();
            }
        }
    }

    public static Block[] getBlocks() {
        return BLOCK_ARRAY;
    }

    @SubscribeEvent
    public static void registerBlocks(final RegistryEvent.Register<Block> event) {
        event.getRegistry().registerAll(getBlocks());
    }

}

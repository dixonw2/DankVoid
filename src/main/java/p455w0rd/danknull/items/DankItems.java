package p455w0rd.danknull.items;

import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import p455w0rd.danknull.DankNull;
import p455w0rd.danknull.blocks.DankBlocks;
import p455w0rdslib.api.client.IModelHolder;
import p455w0rdslib.api.client.ItemRenderingRegistry;


@EventBusSubscriber(modid = DankNull.MOD_ID)
public class DankItems {

    public static final ItemDankNull REDSTONE_DANKNULL = new ItemDankNull(DankNullTier.REDSTONE);
    public static final ItemDankNull LAPIS_DANKNULL = new ItemDankNull(DankNullTier.LAPIS);
    public static final ItemDankNull IRON_DANKNULL = new ItemDankNull(DankNullTier.IRON);
    public static final ItemDankNull GOLD_DANKNULL = new ItemDankNull(DankNullTier.GOLD);
    public static final ItemDankNull DIAMOND_DANKNULL = new ItemDankNull(DankNullTier.DIAMOND);
    public static final ItemDankNull EMERALD_DANKNULL = new ItemDankNull(DankNullTier.EMERALD);
    public static final ItemDankNull CREATIVE_DANKNULL = new ItemDankNull(DankNullTier.CREATIVE);

    public static final ItemDankNullPanel REDSTONE_PANEL = new ItemDankNullPanel(DankNullTier.REDSTONE);
    public static final ItemDankNullPanel LAPIS_PANEL = new ItemDankNullPanel(DankNullTier.LAPIS);
    public static final ItemDankNullPanel IRON_PANEL = new ItemDankNullPanel(DankNullTier.IRON);
    public static final ItemDankNullPanel GOLD_PANEL = new ItemDankNullPanel(DankNullTier.GOLD);
    public static final ItemDankNullPanel DIAMOND_PANEL = new ItemDankNullPanel(DankNullTier.DIAMOND);
    public static final ItemDankNullPanel EMERALD_PANEL = new ItemDankNullPanel(DankNullTier.EMERALD);

    // TODO: REMOVE THESE TEST ITEMS
    public static final ItemDankNullReplica REDSTONE_REPLICA = new ItemDankNullReplica(DankNullTier.REDSTONE);
    public static final ItemDankNullReplica LAPIS_REPLICA = new ItemDankNullReplica(DankNullTier.LAPIS);
    public static final ItemDankNullReplica IRON_REPLICA = new ItemDankNullReplica(DankNullTier.IRON);
    public static final ItemDankNullReplica GOLD_REPLICA = new ItemDankNullReplica(DankNullTier.GOLD);
    public static final ItemDankNullReplica DIAMOND_REPLICA = new ItemDankNullReplica(DankNullTier.DIAMOND);
    public static final ItemDankNullReplica EMERALD_REPLICA = new ItemDankNullReplica(DankNullTier.EMERALD);
    public static final ItemDankNullReplica CREATIVE_REPLICA = new ItemDankNullReplica(DankNullTier.CREATIVE);

    public static final ItemDankNullPanelCore PANEL_CORE = new ItemDankNullPanelCore();
    public static final ItemDankNullPanelReplica REDSTONE_PANEL_REPLICA = new ItemDankNullPanelReplica(
            DankNullTier.REDSTONE);
    public static final ItemDankNullPanelReplica LAPIS_PANEL_REPLICA = new ItemDankNullPanelReplica(
            DankNullTier.LAPIS);
    public static final ItemDankNullPanelReplica IRON_PANEL_REPLICA = new ItemDankNullPanelReplica(DankNullTier.IRON);
    public static final ItemDankNullPanelReplica GOLD_PANEL_REPLICA = new ItemDankNullPanelReplica(DankNullTier.GOLD);
    public static final ItemDankNullPanelReplica DIAMOND_PANEL_REPLICA = new ItemDankNullPanelReplica(
            DankNullTier.DIAMOND);
    public static final ItemDankNullPanelReplica EMERALD_PANEL_REPLICA = new ItemDankNullPanelReplica(
            DankNullTier.EMERALD);

    public static final ItemBlockDankNullDock DANK_NULL_DOCK_ITEM = new ItemBlockDankNullDock();
    public static final Item DANKNULL_DOCK_REPLICA_ITEM = new ItemBlock(DankBlocks.DANKNULL_DOCK_REPLICA)
            .setRegistryName(DankBlocks.DANKNULL_DOCK_REPLICA.getRegistryName());

    private static final Item[] ITEM_ARRAY = new Item[] {
            //@formatter:off
            REDSTONE_DANKNULL, LAPIS_DANKNULL, IRON_DANKNULL, GOLD_DANKNULL, DIAMOND_DANKNULL, EMERALD_DANKNULL, CREATIVE_DANKNULL,
            REDSTONE_PANEL, LAPIS_PANEL, IRON_PANEL, GOLD_PANEL, DIAMOND_PANEL, EMERALD_PANEL,
            REDSTONE_REPLICA, LAPIS_REPLICA, IRON_REPLICA, GOLD_REPLICA, DIAMOND_REPLICA, EMERALD_REPLICA, CREATIVE_REPLICA,
            PANEL_CORE, REDSTONE_PANEL_REPLICA, LAPIS_PANEL_REPLICA, IRON_PANEL_REPLICA, GOLD_PANEL_REPLICA, DIAMOND_PANEL_REPLICA, EMERALD_PANEL_REPLICA,
            DANK_NULL_DOCK_ITEM, DANKNULL_DOCK_REPLICA_ITEM
            //@formatter:on
    };

    public static Item[] getItems() {
        return ITEM_ARRAY;
    }

    @SubscribeEvent
    public static void registerItems(final RegistryEvent.Register<Item> event) {
        event.getRegistry().registerAll(getItems());
    }

    public static void registerCustomRenderedItems() {
        for (final Item item : ITEM_ARRAY) {
            if (item instanceof IModelHolder) {
                ItemRenderingRegistry.registerCustomRenderingItem((IModelHolder) item);
            }
        }
    }

}

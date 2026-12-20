package p455w0rd.danknull.network;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;
import p455w0rd.danknull.DankNull;
import p455w0rd.danknull.core.config.Config;

@Mod.EventBusSubscriber(modid = DankNull.MOD_ID)
public final class PacketHandler {

    private static int id = 0;

    private static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE
            .newSimpleChannel(DankNull.MOD_ID);

    public static void init() {
        CHANNEL.registerMessage(PacketUpdateSlot.Handler.class,
                PacketUpdateSlot.class, id++, Side.CLIENT);
        CHANNEL.registerMessage(PacketDankAction.Handler.class,
                PacketDankAction.class, id++, Side.SERVER);
        CHANNEL.registerMessage(PacketDankUpdate.Handler.class,
                PacketDankUpdate.class, id++, Side.CLIENT);
        CHANNEL.registerMessage(PacketDankConfig.Handler.class,
                PacketDankConfig.class, id++, Side.CLIENT);
        CHANNEL.registerMessage(PacketHeldSelection.Handler.class,
                PacketHeldSelection.class, id++, Side.SERVER);
        CHANNEL.registerMessage(PacketOpenGui.Handler.class,
                PacketOpenGui.class, id++, Side.SERVER);
        CHANNEL.registerMessage(PacketInventoryMove.Handler.class,
                PacketInventoryMove.class, id++, Side.SERVER);
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(final PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            final EntityPlayerMP player = (EntityPlayerMP) event.player;
            if (!player.connection.netManager.isLocalChannel()) {
                sendTo(player, new PacketDankConfig(Config.General.Capacity.getMaxStackSizes(),
                        Config.General.getOreDict(), Config.General.disableBucketInteractions,
                        Config.General.getItemFilter()));
            }
        }
    }

    public static void sendTo(final EntityPlayerMP player, final IMessage message) {
        CHANNEL.sendTo(message, player);
    }

    public static void sendToServer(final IMessage message) {
        CHANNEL.sendToServer(message);
    }
}

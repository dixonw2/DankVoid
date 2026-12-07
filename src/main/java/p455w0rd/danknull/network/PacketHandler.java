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
            .newSimpleChannel(DankNull.MOD_ID + "_replica");

    public static void init() {
        CHANNEL.registerMessage(PacketUpdateSlotReplica.Handler.class,
                PacketUpdateSlotReplica.class, id++, Side.CLIENT);
        CHANNEL.registerMessage(PacketDankActionReplica.Handler.class,
                PacketDankActionReplica.class, id++, Side.SERVER);
        CHANNEL.registerMessage(PacketDankUpdateReplica.Handler.class,
                PacketDankUpdateReplica.class, id++, Side.CLIENT);
        CHANNEL.registerMessage(PacketDankConfigReplica.Handler.class,
                PacketDankConfigReplica.class, id++, Side.CLIENT);
        CHANNEL.registerMessage(PacketHeldSelectionReplica.Handler.class,
                PacketHeldSelectionReplica.class, id++, Side.SERVER);
        CHANNEL.registerMessage(PacketOpenGuiReplica.Handler.class,
                PacketOpenGuiReplica.class, id++, Side.SERVER);
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(final PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            final EntityPlayerMP player = (EntityPlayerMP) event.player;
            if (!player.connection.netManager.isLocalChannel()) {
                sendTo(player, new PacketDankConfigReplica(Config.General.Capacity.getMaxStackSizes(),
                        Config.General.getOreDict(), Config.General.disableBucketInteractions));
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

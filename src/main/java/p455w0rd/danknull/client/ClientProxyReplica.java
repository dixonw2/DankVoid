package p455w0rd.danknull.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.relauncher.Side;
import p455w0rd.danknull.DankNull;
import p455w0rd.danknull.core.CommonProxyReplica;
import p455w0rd.danknull.core.config.Config;
import p455w0rd.danknull.inventory.DankNullReplicaHandler;
import p455w0rd.danknull.items.ItemDankNullReplica;
import p455w0rd.danknull.network.PacketCycleSelectionReplica;
import p455w0rd.danknull.network.PacketHandler;

@Mod.EventBusSubscriber(modid = DankNull.MOD_ID, value = Side.CLIENT)
public class ClientProxyReplica extends CommonProxyReplica {

    @SubscribeEvent
    public static void onMouseScroll(final MouseEvent event) {
        final Minecraft mc = Minecraft.getMinecraft();
        final EntityPlayerSP player = mc.player;
        final int wheel = event.getDwheel();
        if (wheel == 0 || mc.currentScreen != null || player == null || !player.isSneaking() || player.isSpectator()) {
            return;
        }

        final int slot = player.getHeldItemMainhand().getItem() instanceof ItemDankNullReplica
                ? player.inventory.currentItem : ItemDankNullReplica.OFFHAND_SLOT;
        final DankNullReplicaHandler handler = ItemDankNullReplica.getHandler(player.inventory.getStackInSlot(slot));
        final boolean forward = wheel < 0;
        if (handler != null && handler.getNextSelectedSlot(forward) >= 0) {
            PacketHandler.sendToServer(new PacketCycleSelectionReplica(slot, forward));
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onClientDisconnect(final FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        Minecraft.getMinecraft().addScheduledTask(() -> Config.Client.clearServerSettings(event.getManager()));
    }
}

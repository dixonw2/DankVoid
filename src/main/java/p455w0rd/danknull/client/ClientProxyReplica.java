package p455w0rd.danknull.client;

import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.relauncher.Side;
import p455w0rd.danknull.DankNull;
import p455w0rd.danknull.core.CommonProxyReplica;
import p455w0rd.danknull.core.config.Config;

@Mod.EventBusSubscriber(modid = DankNull.MOD_ID, value = Side.CLIENT)
public class ClientProxyReplica extends CommonProxyReplica {

    @SubscribeEvent
    public static void onClientDisconnect(final FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        Minecraft.getMinecraft().addScheduledTask(() -> Config.Client.clearServerMaxStackSizes(event.getManager()));
    }
}

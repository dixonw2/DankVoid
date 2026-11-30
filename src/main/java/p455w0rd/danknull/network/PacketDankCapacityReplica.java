package p455w0rd.danknull.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraft.network.NetworkManager;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import p455w0rd.danknull.core.config.Config;
import p455w0rd.danknull.items.DankNullTier;

public class PacketDankCapacityReplica implements IMessage {

    private int[] maxStacks;

    public PacketDankCapacityReplica() {
    }

    public PacketDankCapacityReplica(final int[] maxStacks) {
        this.maxStacks = maxStacks;
    }

    @Override
    public void fromBytes(final ByteBuf buf) {
        this.maxStacks = new int[DankNullTier.VALUES.length];
        for (final DankNullTier tier : DankNullTier.VALUES) {
            if (!tier.isCreative()) {
                this.maxStacks[tier.ordinal()] = buf.readInt();
            }
        }
    }

    @Override
    public void toBytes(final ByteBuf buf) {
        for (final DankNullTier tier : DankNullTier.VALUES) {
            if (!tier.isCreative()) {
                buf.writeInt(this.maxStacks[tier.ordinal()]);
            }
        }
    }

    public static class Handler implements IMessageHandler<PacketDankCapacityReplica, IMessage> {

        @Override
        public IMessage onMessage(final PacketDankCapacityReplica message, final MessageContext ctx) {
            FMLCommonHandler.instance().getWorldThread(ctx.netHandler).addScheduledTask(() -> {
                final NetworkManager connection = ctx.getClientHandler().getNetworkManager();
                if (Minecraft.getMinecraft().getConnection() == ctx.netHandler
                        && connection.isChannelOpen()) {
                    Config.Client.setServerMaxStackSizes(connection, message.maxStacks);
                }
            });
            return null;
        }
    }
}

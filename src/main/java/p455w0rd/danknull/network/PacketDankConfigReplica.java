package p455w0rd.danknull.network;

import java.util.Set;

import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import net.minecraft.client.Minecraft;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import p455w0rd.danknull.core.config.Config;
import p455w0rd.danknull.items.DankNullTier;

public class PacketDankConfigReplica implements IMessage {

    private int[] maxStacks;
    private Config.OreDict oreDict;
    private boolean disableBucketInteractions;

    public PacketDankConfigReplica() {
    }

    public PacketDankConfigReplica(final int[] maxStacks, final Config.OreDict oreDict,
            final boolean disableBucketInteractions) {
        this.maxStacks = maxStacks;
        this.oreDict = oreDict;
        this.disableBucketInteractions = disableBucketInteractions;
    }

    @Override
    public void fromBytes(final ByteBuf buf) {
        this.maxStacks = new int[DankNullTier.VALUES.length];
        for (final DankNullTier tier : DankNullTier.VALUES) {
            if (!tier.isCreative()) {
                this.maxStacks[tier.ordinal()] = buf.readInt();
            }
        }
        final PacketBuffer packet = new PacketBuffer(buf);
        this.oreDict = new Config.OreDict(packet.readBoolean(), readOreNames(packet), readOreNames(packet));
        this.disableBucketInteractions = packet.readBoolean();
    }

    @Override
    public void toBytes(final ByteBuf buf) {
        for (final DankNullTier tier : DankNullTier.VALUES) {
            if (!tier.isCreative()) {
                buf.writeInt(this.maxStacks[tier.ordinal()]);
            }
        }
        buf.writeBoolean(this.oreDict.disabled);
        final PacketBuffer packet = new PacketBuffer(buf);
        writeOreNames(packet, this.oreDict.blacklist);
        writeOreNames(packet, this.oreDict.whitelist);
        packet.writeBoolean(this.disableBucketInteractions);
    }

    private static String[] readOreNames(final PacketBuffer packet) {
        final int count = packet.readVarInt();
        if (count < 0 || count > packet.readableBytes()) {
            throw new DecoderException("Invalid Ore Dictionary entry count: " + count);
        }

        final String[] names = new String[count];
        for (int i = 0; i < names.length; i++) {
            names[i] = packet.readString(Short.MAX_VALUE);
        }
        return names;
    }

    private static void writeOreNames(final PacketBuffer packet, final Set<String> names) {
        packet.writeVarInt(names.size());
        for (final String name : names) {
            packet.writeString(name);
        }
    }

    public static class Handler implements IMessageHandler<PacketDankConfigReplica, IMessage> {

        @Override
        public IMessage onMessage(final PacketDankConfigReplica message, final MessageContext ctx) {
            FMLCommonHandler.instance().getWorldThread(ctx.netHandler).addScheduledTask(() -> {
                final NetworkManager connection = ctx.getClientHandler().getNetworkManager();
                if (Minecraft.getMinecraft().getConnection() == ctx.netHandler
                        && connection.isChannelOpen()) {
                    Config.Client.setServerSettings(connection, message.maxStacks, message.oreDict,
                            message.disableBucketInteractions);
                }
            });
            return null;
        }
    }
}

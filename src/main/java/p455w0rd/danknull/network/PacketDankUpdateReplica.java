package p455w0rd.danknull.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraft.inventory.Container;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import p455w0rd.danknull.container.ContainerDankNullReplica;

public class PacketDankUpdateReplica implements IMessage {

    private int windowId;
    private NBTTagCompound update;
    private boolean full;

    public PacketDankUpdateReplica() {
    }

    public PacketDankUpdateReplica(final int windowId, final NBTTagCompound update, final boolean full) {
        this.windowId = windowId;
        this.update = update;
        this.full = full;
    }

    @Override
    public void fromBytes(final ByteBuf buf) {
        this.windowId = buf.readInt();
        this.full = buf.readBoolean();
        this.update = ByteBufUtils.readTag(buf);
    }

    @Override
    public void toBytes(final ByteBuf buf) {
        buf.writeInt(this.windowId);
        buf.writeBoolean(this.full);
        ByteBufUtils.writeTag(buf, this.update);
    }

    public static class Handler implements IMessageHandler<PacketDankUpdateReplica, IMessage> {

        @Override
        public IMessage onMessage(final PacketDankUpdateReplica message, final MessageContext ctx) {
            if (message.update == null) {
                return null;
            }

            FMLCommonHandler.instance().getWorldThread(ctx.netHandler).addScheduledTask(() -> {
                final Minecraft minecraft = Minecraft.getMinecraft();
                if (minecraft.player == null) {
                    return;
                }

                final Container container = minecraft.player.openContainer;
                if (container instanceof ContainerDankNullReplica && container.windowId == message.windowId) {
                    ((ContainerDankNullReplica) container).applyDankUpdate(message.update, message.full);
                }
            });
            return null;
        }
    }
}

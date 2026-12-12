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
import p455w0rd.danknull.client.gui.GuiDankNull;
import p455w0rd.danknull.container.ContainerDankNull;

public class PacketDankUpdate implements IMessage {

    private int windowId;
    private NBTTagCompound update;
    private boolean full;
    private boolean manualMoveComplete;

    public PacketDankUpdate() {
    }

    public PacketDankUpdate(final int windowId, final NBTTagCompound update, final boolean full,
            final boolean manualMoveComplete) {
        this.windowId = windowId;
        this.update = update;
        this.full = full;
        this.manualMoveComplete = manualMoveComplete;
    }

    @Override
    public void fromBytes(final ByteBuf buf) {
        this.windowId = buf.readInt();
        this.full = buf.readBoolean();
        this.manualMoveComplete = buf.readBoolean();
        this.update = ByteBufUtils.readTag(buf);
    }

    @Override
    public void toBytes(final ByteBuf buf) {
        buf.writeInt(this.windowId);
        buf.writeBoolean(this.full);
        buf.writeBoolean(this.manualMoveComplete);
        ByteBufUtils.writeTag(buf, this.update);
    }

    public static class Handler implements IMessageHandler<PacketDankUpdate, IMessage> {

        @Override
        public IMessage onMessage(final PacketDankUpdate message, final MessageContext ctx) {
            if (message.update == null) {
                return null;
            }

            FMLCommonHandler.instance().getWorldThread(ctx.netHandler).addScheduledTask(() -> {
                final Minecraft minecraft = Minecraft.getMinecraft();
                if (minecraft.player == null) {
                    return;
                }

                final Container container = minecraft.player.openContainer;
                if (container instanceof ContainerDankNull && container.windowId == message.windowId) {
                    if (message.full || !message.update.isEmpty()) {
                        ((ContainerDankNull) container).applyDankUpdate(message.update, message.full);
                    }
                    if (message.manualMoveComplete && minecraft.currentScreen instanceof GuiDankNull) {
                        ((GuiDankNull) minecraft.currentScreen).finishManualMove();
                    }
                }
            });
            return null;
        }
    }
}

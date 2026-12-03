package p455w0rd.danknull.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import p455w0rd.danknull.inventory.DankNullReplicaHandler;
import p455w0rd.danknull.items.ItemDankNullReplica;

public class PacketCycleSelectionReplica implements IMessage {

    private int inventorySlot;
    private boolean forward;

    public PacketCycleSelectionReplica() {
    }

    public PacketCycleSelectionReplica(final int inventorySlot, final boolean forward) {
        this.inventorySlot = inventorySlot;
        this.forward = forward;
    }

    @Override
    public void fromBytes(final ByteBuf buf) {
        this.inventorySlot = buf.readUnsignedByte();
        this.forward = buf.readBoolean();
    }

    @Override
    public void toBytes(final ByteBuf buf) {
        buf.writeByte(this.inventorySlot);
        buf.writeBoolean(this.forward);
    }

    public static class Handler implements IMessageHandler<PacketCycleSelectionReplica, IMessage> {

        @Override
        public IMessage onMessage(final PacketCycleSelectionReplica message, final MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                if (!player.isSneaking() || player.isSpectator() || player.openContainer != player.inventoryContainer
                        || (message.inventorySlot != player.inventory.currentItem
                                && message.inventorySlot != ItemDankNullReplica.OFFHAND_SLOT)) {
                    return;
                }

                final DankNullReplicaHandler handler = ItemDankNullReplica.getHandler(
                        player.inventory.getStackInSlot(message.inventorySlot));
                if (handler != null) {
                    handler.setSelected(handler.getNextSelectedSlot(message.forward));
                }
            });
            return null;
        }
    }
}

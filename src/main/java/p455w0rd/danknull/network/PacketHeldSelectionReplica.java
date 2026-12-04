package p455w0rd.danknull.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import p455w0rd.danknull.inventory.DankNullReplicaHandler;
import p455w0rd.danknull.items.ItemDankNullReplica;

public class PacketHeldSelectionReplica implements IMessage {

    public enum Action {
        PREVIOUS,
        NEXT,
        PICK_BLOCK;

        private static final Action[] VALUES = values();
    }

    private int inventorySlot;
    private Action action;
    private int selectedSlot;
    private boolean onlyCycleBlocks;

    public PacketHeldSelectionReplica() {
    }

    public PacketHeldSelectionReplica(final int inventorySlot, final Action action, final boolean onlyCycleBlocks) {
        this(inventorySlot, action, -1);
        this.onlyCycleBlocks = onlyCycleBlocks;
    }

    public PacketHeldSelectionReplica(final int inventorySlot, final Action action, final int selectedSlot) {
        this.inventorySlot = inventorySlot;
        this.action = action;
        this.selectedSlot = selectedSlot;
    }

    @Override
    public void fromBytes(final ByteBuf buf) {
        this.inventorySlot = buf.readUnsignedByte();
        final int actionId = buf.readUnsignedByte();
        this.action = actionId < Action.VALUES.length ? Action.VALUES[actionId] : null;
        if (this.action == Action.PICK_BLOCK) {
            this.selectedSlot = buf.readUnsignedByte();
        } else if (this.action != null) {
            this.onlyCycleBlocks = buf.readBoolean();
        }
    }

    @Override
    public void toBytes(final ByteBuf buf) {
        buf.writeByte(this.inventorySlot);
        buf.writeByte(this.action.ordinal());
        if (this.action == Action.PICK_BLOCK) {
            buf.writeByte(this.selectedSlot);
        } else {
            buf.writeBoolean(this.onlyCycleBlocks);
        }
    }

    public static class Handler implements IMessageHandler<PacketHeldSelectionReplica, IMessage> {

        @Override
        public IMessage onMessage(final PacketHeldSelectionReplica message, final MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                if (message.action == null || player.isSpectator() || player.openContainer != player.inventoryContainer
                        || (message.inventorySlot != player.inventory.currentItem
                                && message.inventorySlot != ItemDankNullReplica.OFFHAND_SLOT)) {
                    return;
                }

                final DankNullReplicaHandler handler = ItemDankNullReplica.getHandler(
                        player.inventory.getStackInSlot(message.inventorySlot));
                if (handler == null) {
                    return;
                }

                if (message.action == Action.PICK_BLOCK) {
                    final int slot = message.selectedSlot;
                    if (slot >= 0 && slot < handler.getSlots() && !handler.getSlotItem(slot).isEmpty()) {
                        handler.setSelected(slot);
                    }
                } else if (player.isSneaking()) {
                    handler.setSelected(handler.getNextSelectedSlot(message.action == Action.NEXT,
                            message.onlyCycleBlocks));
                }
            });
            return null;
        }
    }
}

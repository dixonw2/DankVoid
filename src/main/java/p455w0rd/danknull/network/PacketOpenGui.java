package p455w0rd.danknull.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import p455w0rd.danknull.items.ItemDankNull;

public class PacketOpenGui implements IMessage {

    private static final int WORLD_USE = -1;

    private int inventorySlot;
    private int windowId;

    public PacketOpenGui() {
    }

    public PacketOpenGui(final int inventorySlot) {
        this(inventorySlot, WORLD_USE);
    }

    public PacketOpenGui(final int inventorySlot, final int windowId) {
        this.inventorySlot = inventorySlot;
        this.windowId = windowId;
    }

    @Override
    public void fromBytes(final ByteBuf buf) {
        this.inventorySlot = buf.readUnsignedByte();
        this.windowId = buf.readInt();
    }

    @Override
    public void toBytes(final ByteBuf buf) {
        buf.writeByte(this.inventorySlot);
        buf.writeInt(this.windowId);
    }

    public static class Handler implements IMessageHandler<PacketOpenGui, IMessage> {

        @Override
        public IMessage onMessage(final PacketOpenGui message, final MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                final boolean worldUse = message.windowId == WORLD_USE;
                final boolean mayOpen = worldUse ? ItemDankNull.canOpenInWorld(player)
                        : player.openContainer.windowId == message.windowId;
                final boolean heldSlot = message.inventorySlot == player.inventory.currentItem
                        || message.inventorySlot == ItemDankNull.OFFHAND_SLOT;
                if (mayOpen && (heldSlot || (!worldUse && player.openContainer == player.inventoryContainer))) {
                    ItemDankNull.openDank(player, message.inventorySlot);
                }
            });
            return null;
        }
    }
}

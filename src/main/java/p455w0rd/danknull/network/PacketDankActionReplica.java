package p455w0rd.danknull.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import p455w0rd.danknull.container.ContainerDankNullReplica;
import p455w0rd.danknull.inventory.DankNullReplicaHandler;

public class PacketDankActionReplica implements IMessage {

    public enum Action {
        TOGGLE_AUTO_SORT(false, false),
        SELECT_SLOT(true, false),
        CYCLE_EXTRACTION_MODE(true, true),
        CYCLE_PLACEMENT_MODE(true, true),
        CYCLE_SORT_MODE(false, true),
        TOGGLE_ORE_DICT(true, false),
        QUICK_MOVE_MATCHING(true, false),
        SORT(false, false),
        SET_AUTO_SORT_PAUSED(false, false),
        MOVE_MANUAL_SLOT(true, false),
        SCROLL_TRANSFER(true, true),
        DELETE_CREATIVE_SLOT(true, false);

        private static final Action[] VALUES = values();

        private final boolean usesSlot;
        private final boolean usesDirection;

        Action(final boolean usesSlot, final boolean usesDirection) {
            this.usesSlot = usesSlot;
            this.usesDirection = usesDirection;
        }
    }

    private int windowId;
    private int slot;
    private int destinationSlot;
    private int scrollAmount;
    private Action action;
    private boolean forward;
    private boolean autoSortPaused;

    public PacketDankActionReplica() {
    }

    public PacketDankActionReplica(final int windowId, final Action action) {
        this(windowId, action, false);
    }

    public PacketDankActionReplica(final int windowId, final Action action, final boolean forward) {
        this(windowId, action, -1, forward);
    }

    public PacketDankActionReplica(final int windowId, final Action action, final int slot, final boolean forward) {
        this.windowId = windowId;
        this.slot = slot;
        this.action = action;
        this.forward = forward;
    }

    public static PacketDankActionReplica setAutoSortPaused(final int windowId, final boolean paused) {
        final PacketDankActionReplica packet = new PacketDankActionReplica(windowId, Action.SET_AUTO_SORT_PAUSED);
        packet.autoSortPaused = paused;
        return packet;
    }

    public static PacketDankActionReplica moveManualSlot(final int windowId, final int source, final int destination) {
        final PacketDankActionReplica packet = new PacketDankActionReplica(windowId, Action.MOVE_MANUAL_SLOT, source, false);
        packet.destinationSlot = destination;
        return packet;
    }

    public static PacketDankActionReplica scrollTransfer(final int windowId, final int slot, final int amount,
            final boolean forward) {
        final PacketDankActionReplica packet = new PacketDankActionReplica(windowId, Action.SCROLL_TRANSFER, slot, forward);
        packet.scrollAmount = amount;
        return packet;
    }

    @Override
    public void fromBytes(final ByteBuf buf) {
        this.windowId = buf.readInt();
        final int actionId = buf.readUnsignedByte();
        this.action = actionId < Action.VALUES.length ? Action.VALUES[actionId] : null;
        if (this.action == null) {
            return;
        }
        this.slot = this.action.usesSlot ? buf.readInt() : -1;
        this.forward = this.action.usesDirection && buf.readBoolean();
        this.autoSortPaused = this.action == Action.SET_AUTO_SORT_PAUSED && buf.readBoolean();
        if (this.action == Action.MOVE_MANUAL_SLOT) {
            this.destinationSlot = buf.readInt();
        } else if (this.action == Action.SCROLL_TRANSFER) {
            this.scrollAmount = buf.readInt();
        }
    }

    @Override
    public void toBytes(final ByteBuf buf) {
        buf.writeInt(this.windowId);
        buf.writeByte(this.action.ordinal());
        if (this.action.usesSlot) {
            buf.writeInt(this.slot);
        }
        if (this.action.usesDirection) {
            buf.writeBoolean(this.forward);
        }
        if (this.action == Action.SET_AUTO_SORT_PAUSED) {
            buf.writeBoolean(this.autoSortPaused);
        }
        if (this.action == Action.MOVE_MANUAL_SLOT) {
            buf.writeInt(this.destinationSlot);
        } else if (this.action == Action.SCROLL_TRANSFER) {
            buf.writeInt(this.scrollAmount);
        }
    }

    public static class Handler implements IMessageHandler<PacketDankActionReplica, IMessage> {

        @Override
        public IMessage onMessage(final PacketDankActionReplica message, final MessageContext ctx) {
            if (message.action == null) {
                return null;
            }

            final EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                final Container container = player.openContainer;
                if (!(container instanceof ContainerDankNullReplica) || container.windowId != message.windowId
                        || !container.canInteractWith(player)) {
                    return;
                }

                final boolean quickMoveMatching = message.action == Action.QUICK_MOVE_MATCHING;
                final boolean hasCursorStack = !player.inventory.getItemStack().isEmpty();
                final boolean manualMove = message.action == Action.MOVE_MANUAL_SLOT;
                final boolean scrollTransfer = message.action == Action.SCROLL_TRANSFER;
                if (!manualMove && (player.isSpectator() || (message.action != Action.SET_AUTO_SORT_PAUSED
                        && (!container.getCanCraft(player) || !scrollTransfer && (hasCursorStack ^ quickMoveMatching))))) {
                    return;
                }

                final ContainerDankNullReplica dank = (ContainerDankNullReplica) container;
                final DankNullReplicaHandler handler = dank.getHandler();
                ItemStack stack = ItemStack.EMPTY;
                if (message.action.usesSlot && !manualMove && !scrollTransfer) {
                    if (message.slot < 0 || message.slot >= handler.getSlots()) {
                        return;
                    }
                    stack = quickMoveMatching ? handler.getStackInSlot(message.slot)
                            : handler.getSlotItem(message.slot);
                    if (stack.isEmpty()) {
                        return;
                    }
                }

                switch (message.action) {
                    case SELECT_SLOT:
                        handler.setSelected(message.slot);
                        break;
                    case CYCLE_EXTRACTION_MODE:
                        handler.cycleExtractionMode(stack, message.forward);
                        break;
                    case CYCLE_PLACEMENT_MODE:
                        handler.cyclePlacementMode(stack, message.forward);
                        break;
                    case CYCLE_SORT_MODE:
                        handler.cycleSortMode(message.forward);
                        break;
                    case MOVE_MANUAL_SLOT:
                        dank.moveManualSlot(player, message.slot, message.destinationSlot);
                        break;
                    case TOGGLE_AUTO_SORT:
                        handler.setAutoSort(!handler.getAutoSort());
                        break;
                    case SET_AUTO_SORT_PAUSED:
                        dank.setAutoSortPaused(message.autoSortPaused);
                        break;
                    case SORT:
                        handler.sortContents();
                        break;
                    case TOGGLE_ORE_DICT:
                        handler.toggleOreDict(stack);
                        break;
                    case QUICK_MOVE_MATCHING:
                        dank.transferMatchingToPlayer(stack);
                        break;
                    case SCROLL_TRANSFER:
                        dank.scrollTransfer(message.slot, message.scrollAmount, message.forward);
                        break;
                    case DELETE_CREATIVE_SLOT:
                        handler.deleteCreativeSlot(message.slot);
                        break;
                }
            });
            return null;
        }
    }
}

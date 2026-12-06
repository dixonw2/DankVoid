package p455w0rd.danknull.core.integration;

import com.cleanroommc.bogosorter.common.lock.LockSlotCapability;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.items.ItemHandlerHelper;
import p455w0rd.danknull.container.ContainerDankNull;
import p455w0rd.danknull.container.ContainerDankNullReplica;
import p455w0rd.danknull.inventory.BulkExtraction;
import p455w0rd.danknull.inventory.DankNullReplicaHandler;
import p455w0rd.danknull.inventory.slot.SlotDankNull;
import p455w0rd.danknull.inventory.slot.SlotDankNullReplica;
import p455w0rd.danknull.network.PacketInventoryMove.Action;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.UnaryOperator;

public final class BogoInventoryMoves {
    private BogoInventoryMoves() {
    }

    public static void execute(final Container container, final EntityPlayerMP player,
            final int slotId, final Action action) {
        final Slot clicked = container.getSlot(slotId);
        if (clicked == null || !canTake(clicked, player) || !clicked.getHasStack()) {
            return;
        }

        final boolean fromDank = isDankSlot(clicked);
        if ((fromDank && action == Action.MOVE_ALL)
                || (!fromDank && !isPlayerSlot(clicked, player))) {
            return;
        }

        final DankNullReplicaHandler handler = container instanceof ContainerDankNullReplica
                ? ((ContainerDankNullReplica) container).getHandler()
                : null;
        if (handler != null) {
            handler.beginContentsUpdate();
        }
        try {
            if (fromDank) {
                moveToPlayer(container, player, clicked, action);
            } else {
                moveToDank(container, player, clicked, action, handler != null
                        ? handler::insertAndVoidOverflow
                        : ((ContainerDankNull) container)::addStack);
            }
        } finally {
            if (handler != null) {
                handler.endContentsUpdate();
            }
        }

        player.inventory.markDirty();
        container.detectAndSendChanges();
        if (handler == null) {
            player.updateHeldItem();
        }
    }

    private static void moveToDank(final Container container, final EntityPlayerMP player, final Slot clicked,
            final Action action, final UnaryOperator<ItemStack> insert) {
        final ItemStack selected = clicked.getStack().copy();
        final boolean fromHotbar = clicked.getSlotIndex() < 9;
        for (final Slot source : container.inventorySlots) {
            if (!isPlayerSlot(source, player) || !canTake(source, player)
                    || (source.getSlotIndex() < 9) != fromHotbar
                    || !source.getHasStack()
                    || (action == Action.MOVE_SINGLE && source != clicked)
                    || (action == Action.MOVE_SIMILAR
                            && !ItemStack.areItemsEqual(source.getStack(), selected))) {
                continue;
            }

            final ItemStack original = source.getStack().copy();
            final int amount = action == Action.MOVE_SINGLE ? 1 : original.getCount();
            final ItemStack remainder = insert.apply(ItemHandlerHelper.copyStackWithSize(original, amount));
            final int moved = amount - remainder.getCount();
            if (moved > 0) {
                source.putStack(ItemHandlerHelper.copyStackWithSize(original, original.getCount() - moved));
                source.onTake(player, ItemHandlerHelper.copyStackWithSize(original, moved));
            }
        }
    }

    private static void moveToPlayer(final Container container, final EntityPlayerMP player,
            final Slot clicked, final Action action) {
        final boolean single = action == Action.MOVE_SINGLE;
        final List<Slot> sources = single && clicked instanceof SlotDankNullReplica
                ? Collections.singletonList(clicked)
                : container.inventorySlots;
        final ItemStack selected = clicked.getStack();
        // Snapshot item identities, not slot indices: each extraction may sort or
        // compact the dank.
        final List<ItemStack> types = new ArrayList<>();
        for (final Slot source : sources) {
            if (!isDankSlot(source) || !source.getHasStack()
                    || (single && !BulkExtraction.matches(source.getStack(), selected))
                    || (action == Action.MOVE_SIMILAR
                            && !ItemStack.areItemsEqual(source.getStack(), selected))) {
                continue;
            }
            final ItemStack stack = source.getStack();
            if (types.stream().noneMatch(type -> BulkExtraction.matches(type, stack))) {
                types.add(ItemHandlerHelper.copyStackWithSize(stack, 1));
            }
        }

        for (final ItemStack type : types) {
            // Merge into existing player stacks before filling empty slots.
            for (int pass = 0; pass < 2; pass++) {
                for (final Slot destination : container.inventorySlots) {
                    if (!isPlayerSlot(destination, player) || isLocked(destination, player)
                            || !destination.isItemValid(type)) {
                        continue;
                    }
                    ItemStack current = destination.getStack();
                    if (current.isEmpty() != (pass == 1)
                            || (!current.isEmpty() && !BulkExtraction.matches(current, type))) {
                        continue;
                    }

                    final int limit = Math.min(type.getMaxStackSize(), destination.getItemStackLimit(type));
                    int space = limit - current.getCount();
                    for (int sourceIndex = 0; sourceIndex < sources.size() && space > 0;) {
                        final Slot source = sources.get(sourceIndex);
                        if (!isDankSlot(source) || !canTake(source, player)
                                || !BulkExtraction.matches(source.getStack(), type)) {
                            sourceIndex++;
                            continue;
                        }

                        final int amount = single ? 1 : space;
                        final ItemStack extracted = source instanceof SlotDankNullReplica
                                ? ((SlotDankNullReplica) source).getItemHandler()
                                        .extractItemForTransfer(source.getSlotIndex(), amount)
                                : source.decrStackSize(amount);
                        if (extracted.isEmpty()) {
                            sourceIndex++;
                            continue;
                        }
                        final ItemStack updated = current.isEmpty() ? extracted.copy() : current.copy();
                        if (!current.isEmpty()) {
                            updated.grow(extracted.getCount());
                        }
                        destination.putStack(updated);
                        source.onTake(player, extracted);
                        if (single) {
                            return;
                        }
                        current = updated;
                        space -= extracted.getCount();
                        sourceIndex = 0;
                    }
                }
            }
        }
    }

    private static boolean isDankSlot(final Slot slot) {
        return slot instanceof SlotDankNull || slot instanceof SlotDankNullReplica;
    }

    private static boolean isPlayerSlot(final Slot slot, final EntityPlayer player) {
        return slot.inventory == player.inventory && slot.getSlotIndex() >= 0
                && slot.getSlotIndex() < player.inventory.mainInventory.size();
    }

    private static boolean canTake(final Slot slot, final EntityPlayerMP player) {
        return !isLocked(slot, player) && slot.canTakeStack(player);
    }

    public static boolean isLocked(final Slot slot, final EntityPlayer player) {
        return isPlayerSlot(slot, player)
                && Loader.isModLoaded("bogosorter")
                && LockSlotCapability.getForPlayer(player).isSlotLocked(slot.getSlotIndex());
    }
}

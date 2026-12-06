package p455w0rd.danknull.container;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import invtweaks.api.container.ChestContainer;
import invtweaks.api.container.ContainerSection;
import invtweaks.api.container.ContainerSectionCallback;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.SPacketSetSlot;
import net.minecraft.util.NonNullList;
import net.minecraftforge.fml.common.Optional;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.items.ItemHandlerHelper;
import p455w0rd.danknull.blocks.tiles.TileDankNullDockReplica;
import p455w0rd.danknull.core.integration.BogoInventoryMoves;
import p455w0rd.danknull.inventory.DankNullReplicaHandler;
import p455w0rd.danknull.inventory.slot.SlotDankNullReplica;
import p455w0rd.danknull.inventory.slot.SlotLocked;
import p455w0rd.danknull.items.ItemDankNullReplica;
import p455w0rd.danknull.network.PacketDankUpdateReplica;
import p455w0rd.danknull.network.PacketHandler;
import p455w0rd.danknull.network.PacketUpdateSlotReplica;

@ChestContainer(showButtons = false)
public class ContainerDankNullReplica extends Container {

    private static final int SLOTS_PER_ROW = 9;
    private static final int PLAYER_INVENTORY_ROWS = 3;
    private static final int HOTBAR_SLOT_COUNT = 9;

    // From left of one slot to the next one
    // slot is 16 pixels, space between slots 5 pixels
    private static final int SLOT_SPACING = 21;
    private static final int SLOTS_START_X = 9;
    // pixels from top to beginning of pixel for the top slot in dank
    private static final int DANK_SLOTS_START_Y = 19;
    // added to the vertical space occupied by the Dank's rows
    private static final int PLAYER_INVENTORY_Y_OFFSET = 28;
    // offset starting from top
    private static final int HOTBAR_Y_OFFSET = 95;

    // private static final int MOUSE_LEFT_CLICK = 0;
    private static final int MOUSE_RIGHT_CLICK = 1;

    private final EntityPlayer player;
    private final int inventorySlot;
    private final TileDankNullDockReplica dock;
    private final ItemStack dank;
    private final DankNullReplicaHandler handler;
    private NBTTagCompound lastSentDank;

    public ContainerDankNullReplica(final EntityPlayer player, final int inventorySlot) {
        this(player, inventorySlot, null);
    }

    public ContainerDankNullReplica(final EntityPlayer player, final TileDankNullDockReplica dock) {
        this(player, -1, dock);
    }

    private ContainerDankNullReplica(final EntityPlayer player, final int inventorySlot, final TileDankNullDockReplica dock) {
        this.player = player;
        this.inventorySlot = inventorySlot;
        this.dock = dock;
        this.dank = dock == null ? player.inventory.getStackInSlot(inventorySlot) : dock.getDank();

        this.handler = ItemDankNullReplica.getHandler(this.dank);
        if (this.handler == null) {
            throw new IllegalStateException("The open Dank must provide a DankNullReplicaHandler");
        }
        final int rows = this.handler.getSlots() / SLOTS_PER_ROW;

        // create dank slots
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < SLOTS_PER_ROW; column++) {
                final int index = row * SLOTS_PER_ROW + column;

                this.addSlotToContainer(new SlotDankNullReplica(
                        this.handler,
                        index,
                        SLOTS_START_X + column * SLOT_SPACING,
                        DANK_SLOTS_START_Y + row * SLOT_SPACING));
            }
        }

        // create player hotbar slots
        for (int column = 0; column < HOTBAR_SLOT_COUNT; column++) {
            final int x = SLOTS_START_X + column * SLOT_SPACING;
            final int y = HOTBAR_Y_OFFSET + rows * SLOT_SPACING;

            this.addPlayerSlot(column, x, y);
        }

        // create player inv slots
        for (int row = 0; row < PLAYER_INVENTORY_ROWS; row++) {
            for (int column = 0; column < SLOTS_PER_ROW; column++) {
                final int slot = SLOTS_PER_ROW + row * SLOTS_PER_ROW + column;
                final int x = SLOTS_START_X + column * SLOT_SPACING;
                final int y = PLAYER_INVENTORY_Y_OFFSET + (rows + row) * SLOT_SPACING;
                this.addPlayerSlot(slot, x, y);
            }
        }
    }

    private void addPlayerSlot(final int slot, final int x, final int y) {
        this.addSlotToContainer(slot == this.inventorySlot
                ? new SlotLocked(this.player.inventory, slot, x, y)
                : new Slot(this.player.inventory, slot, x, y));
    }

    @Optional.Method(modid = "inventorytweaks")
    @ContainerSectionCallback
    public Map<ContainerSection, List<Slot>> getInventoryTweaksSlots() {
        final int hotbarStart = this.handler.getSlots();
        final int inventoryStart = hotbarStart + HOTBAR_SLOT_COUNT;
        final List<Slot> hotbar = this.inventorySlots.subList(hotbarStart, inventoryStart);
        final List<Slot> mainInventory = this.inventorySlots.subList(inventoryStart, this.inventorySlots.size());

        final List<Slot> playerInventory = new ArrayList<>(mainInventory);
        playerInventory.addAll(hotbar);

        // Inventory Tweaks uses the hovered section to choose what to sort.
        final Map<ContainerSection, List<Slot>> sections = new EnumMap<>(ContainerSection.class);
        sections.put(ContainerSection.INVENTORY, playerInventory);
        sections.put(ContainerSection.INVENTORY_NOT_HOTBAR, mainInventory);
        sections.put(ContainerSection.INVENTORY_HOTBAR, hotbar);
        return sections;
    }

    public DankNullReplicaHandler getHandler() {
        return this.handler;
    }

    public int getInventorySlot() {
        return this.inventorySlot;
    }

    public void transferMatchingToPlayer(final ItemStack stack) {
        final ItemStack matching = stack.copy();
        boolean transferred = false;
        this.handler.beginContentsUpdate();
        try {
            for (int index = this.handler.getSlots() - 1; index >= 0; index--) {
                while (ItemHandlerHelper.canItemStacksStack(this.handler.getStackInSlot(index), matching)) {
                    if (this.transferStackInSlot(this.player, index).isEmpty()) {
                        break;
                    }
                    transferred = true;
                }
            }
        } finally {
            this.handler.endContentsUpdate();
        }

        if (transferred) {
            this.player.inventory.markDirty();
            this.detectAndSendChanges();
        }
    }

    @Override
    public boolean canDragIntoSlot(final Slot slot) {
        return !(slot instanceof SlotDankNullReplica);
    }

    @Override
    public boolean canInteractWith(final EntityPlayer player) {
        if (player != this.player || this.dank.isEmpty()) {
            return false;
        }
        if (this.dock == null) {
            return player.inventory.getStackInSlot(this.inventorySlot) == this.dank;
        }
        return this.dock.getWorld() == player.world && this.dock.canAccessDank()
                && this.dock.getDank() == this.dank
                && this.dock.getDistanceSq(player.posX, player.posY, player.posZ) <= 64D;
    }

    public void setAutoSortPaused(final boolean paused) {
        if (this.dock == null) {
            this.handler.setAutoSortPaused(paused);
        } else if (this.dock.getDank() == this.dank) {
            this.dock.setAutoSortPaused(this.player, paused);
        }
    }

    @Override
    public boolean canMergeSlot(final ItemStack stack, final Slot slot) {
        return !(slot instanceof SlotDankNullReplica);
    }

    @Override
    public void addListener(final IContainerListener listener) {
        if (listener != this.player || !(listener instanceof EntityPlayerMP)) {
            super.addListener(listener);
            return;
        }
        if (this.listeners.contains(listener)) {
            throw new IllegalArgumentException("Listener already listening");
        }

        this.listeners.add(listener);
        final NonNullList<ItemStack> stacks = this.getInventory();
        // The Dank has its own sync, including counts that do not fit in a vanilla slot.
        for (int index = 0; index < stacks.size(); index++) {
            final Slot slot = this.getSlot(index);
            if (slot instanceof SlotDankNullReplica || slot instanceof SlotLocked) {
                stacks.set(index, ItemStack.EMPTY);
            }
        }
        listener.sendAllContents(this, stacks);
        this.detectAndSendChanges();
    }

    @Override
    public void onContainerClosed(final EntityPlayer player) {
        super.onContainerClosed(player);
        if (!player.world.isRemote) {
            this.setAutoSortPaused(false);
        }
        if (this.dock == null && player instanceof EntityPlayerMP && this.canInteractWith(player)) {
            // A client that closed the screen may have ignored the last window update.
            this.setPlayerInventoryDankSnapshot(ItemStack.EMPTY);
        }
    }

    @SideOnly(Side.CLIENT)
    public void applyDankUpdate(final NBTTagCompound update, final boolean full) {
        if (this.canInteractWith(this.player)) {
            this.handler.applySync(update, full);
        }
    }

    public void moveManualSlot(final EntityPlayerMP player, final int source, final int destination) {
        if (!player.isSpectator() && this.getCanCraft(player) && player.inventory.getItemStack().isEmpty()) {
            this.handler.moveManualSlot(source, destination);
        }
        this.sendDankChanges(player, true);
    }

    @Override
    public void setCanCraft(final EntityPlayer player, final boolean canCraft) {
        super.setCanCraft(player, canCraft);
        if (player == this.player && !canCraft) {
            // The vanilla correction only updates the player slots.
            this.lastSentDank = null;
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void setAll(final List<ItemStack> stacks) {
        // The Dank's slots and selection are applied together by its own packet.
        for (int index = 0; index < stacks.size(); index++) {
            final Slot slot = this.getSlot(index);
            if (!(slot instanceof SlotDankNullReplica) && !(slot instanceof SlotLocked)) {
                slot.putStack(stacks.get(index));
            }
        }
    }

    @Override
    public void detectAndSendChanges() {
        // Vanilla checks validity after this callback; close before reading invalid
        // storage.
        if (!this.player.world.isRemote && !this.canInteractWith(this.player)) {
            this.player.closeScreen();
            return;
        }
        if (this.player instanceof EntityPlayerMP) {
            this.sendDankChanges((EntityPlayerMP) this.player, false);
        }

        for (int index = 0; index < this.inventorySlots.size(); index++) {
            final Slot slot = this.inventorySlots.get(index);
            final ItemStack current = slot.getStack();
            final boolean playerHotbar = this.player instanceof EntityPlayerMP
                    && this.syncHotbarSlot((EntityPlayerMP) this.player, slot, current);
            final ItemStack previous = this.inventoryItemStacks.get(index);
            if (ItemStack.areItemStacksEqual(previous, current)) {
                continue;
            }

            final ItemStack snapshot = current.copy();
            this.inventoryItemStacks.set(index, snapshot);

            for (final IContainerListener listener : this.listeners) {
                if (listener instanceof EntityPlayerMP) {
                    if (!(slot instanceof SlotDankNullReplica) && !(slot instanceof SlotLocked)
                            && (!playerHotbar || listener != this.player)) {
                        PacketHandler.sendTo((EntityPlayerMP) listener,
                                new PacketUpdateSlotReplica(this.windowId, index, snapshot));
                    }
                } else {
                    listener.sendSlotContents(this, index, snapshot);
                }
            }
        }
        if (this.player instanceof EntityPlayerMP && ((EntityPlayerMP) this.player).isChangingQuantityOnly) {
            // EMPTY acknowledgements do not verify the client's predicted cursor contents.
            ((EntityPlayerMP) this.player).connection.sendPacket(new SPacketSetSlot(
                    -1, -1, this.player.inventory.getItemStack()));
        }
    }

    private void sendDankChanges(final EntityPlayerMP player, final boolean manualMoveComplete) {
        final NBTTagCompound current = this.handler.getSyncState();
        if (current == this.lastSentDank) {
            if (manualMoveComplete) {
                PacketHandler.sendTo(player, new PacketDankUpdateReplica(this.windowId, new NBTTagCompound(), false, true));
            }
            return;
        }

        final boolean full = this.lastSentDank == null;
        final NBTTagCompound update = full ? current : DankNullReplicaHandler.getSyncChanges(this.lastSentDank, current);
        if (full || !update.isEmpty() || manualMoveComplete) {
            PacketHandler.sendTo(player, new PacketDankUpdateReplica(this.windowId, update, full, manualMoveComplete));
        }
        // The open window has synced this state. Keep vanilla's player-inventory snapshot in step.
        if (this.dock == null) {
            this.setPlayerInventoryDankSnapshot(this.dank.copy());
        }
        this.lastSentDank = current;
    }

    private void setPlayerInventoryDankSnapshot(final ItemStack snapshot) {
        final Container inventory = this.player.inventoryContainer;
        final Slot slot = inventory.getSlotFromInventory(this.player.inventory, this.inventorySlot);
        if (slot != null) {
            inventory.inventoryItemStacks.set(slot.slotNumber, snapshot);
        }
    }

    private boolean syncHotbarSlot(final EntityPlayerMP player, final Slot slot, final ItemStack stack) {
        if (slot.inventory != player.inventory || slot instanceof SlotLocked
                || !InventoryPlayer.isHotbar(slot.getSlotIndex())) {
            return false;
        }

        final Container inventory = player.inventoryContainer;
        final Slot hotbarSlot = inventory.getSlotFromInventory(player.inventory, slot.getSlotIndex());
        if (hotbarSlot == null) {
            return false;
        }
        if (player.isChangingQuantityOnly) {
            return true;
        }

        final int index = hotbarSlot.slotNumber;
        final ItemStack previous = inventory.inventoryItemStacks.get(index);
        if (!ItemStack.areItemStacksEqual(previous, stack)) {
            final ItemStack snapshot = stack.copy();
            inventory.inventoryItemStacks.set(index, snapshot);
            if (snapshot.getCount() > Byte.MAX_VALUE) {
                PacketHandler.sendTo(player, new PacketUpdateSlotReplica(this.windowId, slot.slotNumber, snapshot));
            } else if (!ItemStack.areItemStacksEqualUsingNBTShareTag(previous, stack)) {
                player.sendSlotContents(inventory, index, snapshot);
            }
        }
        return true;
    }

    @Override
    public ItemStack slotClick(final int slotId, final int button,
            final ClickType clickType, final EntityPlayer player) {
        if (!this.canInteractWith(player) || slotId >= this.inventorySlots.size()) {
            return ItemStack.EMPTY;
        }
        final int slots = this.handler.getSlots();
        final boolean dankSlot = slotId >= 0 && slotId < slots;

        // Dank transfers use authoritative updates for both the Dank and the cursor.
        if (player.world.isRemote && (clickType == ClickType.QUICK_MOVE || clickType == ClickType.PICKUP_ALL
                || dankSlot && (clickType == ClickType.PICKUP || clickType == ClickType.THROW))) {
            return ItemStack.EMPTY;
        }

        if (clickType == ClickType.PICKUP && dankSlot) {
            final ItemStack cursor = player.inventory.getItemStack();

            if (cursor.isEmpty()) {
                if (!this.handler.getGhostStack(slotId).isEmpty()) {
                    if (button == MOUSE_RIGHT_CLICK) {
                        this.handler.forgetGhost(slotId);
                    }

                    return ItemStack.EMPTY;
                }

                final ItemStack stored = this.handler.getStackInSlot(slotId);
                final int available = Math.min(
                        stored.getCount(), stored.getMaxStackSize());
                // if right click, half stack
                final int amount = button == MOUSE_RIGHT_CLICK
                        ? (available + 1) / 2
                        : available;

                player.inventory.setItemStack(
                        this.handler.extractItem(slotId, amount, false));

                return ItemStack.EMPTY;
            }

            final ItemStack offered = cursor.copy();
            // left-click inserts the held stack, right-click inserts one item
            if (button == MOUSE_RIGHT_CLICK) {
                offered.setCount(1);
            }

            final ItemStack remainder = this.handler.insertAndVoidOverflow(offered, slotId);
            final int consumed = offered.getCount() - remainder.getCount();
            cursor.shrink(consumed);
            player.inventory.setItemStack(
                    cursor.isEmpty() ? ItemStack.EMPTY : cursor);

            return ItemStack.EMPTY;
        } else if (clickType == ClickType.PICKUP_ALL) {
            final ItemStack cursor = player.inventory.getItemStack();

            if (cursor.isEmpty()
                    || cursor.getCount() >= cursor.getMaxStackSize()
                    || slotId < 0
                    || slotId >= this.inventorySlots.size()) {
                return ItemStack.EMPTY;
            }

            final Slot clicked = this.inventorySlots.get(slotId);
            if (clicked.getHasStack() && clicked.canTakeStack(player)) {
                return ItemStack.EMPTY;
            }

            // Do inventory merging first, then from dank
            super.slotClick(slotId, button, clickType, player);

            // Fill any remaining cursor space from the Dank
            this.handler.beginContentsUpdate();
            try {
                for (int i = slots - 1; i >= 0
                        && cursor.getCount() < cursor.getMaxStackSize(); i--) {
                    final ItemStack stored = this.handler.getStackInSlot(i);

                    if (!ItemHandlerHelper.canItemStacksStack(cursor, stored)) {
                        continue;
                    }

                    final ItemStack extracted = this.handler.extractItem(
                            i, cursor.getMaxStackSize() - cursor.getCount(), false);
                    cursor.grow(extracted.getCount());
                }
            } finally {
                this.handler.endContentsUpdate();
            }

            return ItemStack.EMPTY;
        } else if (clickType == ClickType.QUICK_MOVE) {
            if (dankSlot) {
                // Only extract up to one normal stack.
                this.transferStackInSlot(player, slotId);
            } else {
                super.slotClick(slotId, button, clickType, player);
            }
            return ItemStack.EMPTY;
        } else if (clickType == ClickType.SWAP && (dankSlot || button == this.inventorySlot)) {
            return ItemStack.EMPTY;
        }

        return super.slotClick(slotId, button, clickType, player);
    }

    @Override
    public ItemStack transferStackInSlot(final EntityPlayer player, final int index) {
        if (!this.canInteractWith(player)) {
            return ItemStack.EMPTY;
        }
        final Slot slot = this.inventorySlots.get(index);

        // if slot doesn't have an ItemStack or can't take ItemStack out of slot
        if (!slot.getHasStack() || !slot.canTakeStack(player)) {
            return ItemStack.EMPTY;
        }

        final ItemStack stack = slot.getStack();
        final int numDankSlots = this.handler.getSlots();

        if (index < numDankSlots) {
            return this.transferToPlayer(index, numDankSlots, this.inventorySlots.size(), stack.getMaxStackSize(), false);
        }

        // player inv/hotbar -> Dank
        final ItemStack remainder = this.handler.insertAndVoidOverflow(stack.copy());
        if (remainder.getCount() == stack.getCount()) {
            return ItemStack.EMPTY;
        }

        final ItemStack original = stack.copy();
        stack.setCount(remainder.getCount());
        if (stack.isEmpty()) {
            slot.putStack(ItemStack.EMPTY);
        }

        slot.onTake(player, stack);
        return original;
    }

    public void scrollTransfer(final int index, final int amount, final boolean forward) {
        if (amount == 0 || amount == Integer.MIN_VALUE || index < 0 || index >= this.inventorySlots.size()) {
            return;
        }

        final int dankSlots = this.handler.getSlots();
        final boolean dankSlot = index < dankSlots;
        final Slot hovered = this.inventorySlots.get(index);
        final ItemStack cursor = this.player.inventory.getItemStack();
        final ItemStack hoveredItem = dankSlot ? this.handler.getSlotItem(index) : hovered.getStack();
        if (hoveredItem.isEmpty() || BogoInventoryMoves.isLocked(hovered, this.player)
                || !cursor.isEmpty() && !ItemHandlerHelper.canItemStacksStack(cursor, hoveredItem)) {
            return;
        }

        this.handler.beginContentsUpdate();
        try {
            if (amount < 0) {
                if (dankSlot) {
                    int remaining = -amount;
                    while (remaining > 0) {
                        final ItemStack moved = this.transferToPlayer(index, dankSlots, this.inventorySlots.size(),
                                remaining, true);
                        if (moved.isEmpty()) {
                            break;
                        }
                        remaining -= moved.getCount();
                    }
                } else {
                    this.scrollIntoDank(hovered, -amount, -1);
                }
                return;
            }

            // Pull from the other inventory in Mouse Tweaks' configured search order.
            final int first = dankSlot ? dankSlots : 0;
            final int end = dankSlot ? this.inventorySlots.size() : dankSlots;
            int remaining = amount;
            for (int slot = forward ? first : end - 1;
                    slot >= first && slot < end && remaining > 0; slot += forward ? 1 : -1) {
                final Slot source = this.inventorySlots.get(slot);
                if (!ItemHandlerHelper.canItemStacksStack(hoveredItem, source.getStack())) {
                    continue;
                }

                remaining -= dankSlot ? this.scrollIntoDank(source, remaining, index)
                        : this.transferToPlayer(slot, index, index + 1, remaining, true).getCount();
            }
        } finally {
            this.handler.endContentsUpdate(true);
        }
    }

    private int scrollIntoDank(final Slot source, final int amount, final int destination) {
        if (!source.getHasStack() || !source.canTakeStack(this.player) || BogoInventoryMoves.isLocked(source, this.player)) {
            return 0;
        }

        final ItemStack stack = source.getStack();
        final int offered = Math.min(amount, stack.getCount());
        final int moved = offered - this.handler.insertAndVoidOverflow(
                ItemHandlerHelper.copyStackWithSize(stack, offered), destination).getCount();
        if (moved > 0) {
            source.onTake(this.player, source.decrStackSize(moved));
        }
        return moved;
    }

    private ItemStack transferToPlayer(final int source, final int first, final int end, final int amount,
            final boolean wheelTransfer) {
        final ItemStack offered = this.handler.extractItem(source, amount, true);
        if (offered.isEmpty()) {
            return ItemStack.EMPTY;
        }

        final int count = offered.getCount();
        if (wheelTransfer) {
            this.mergeWheelStack(offered, first, end);
        } else {
            this.mergeItemStack(offered, first, end, false);
        }

        return this.handler.extractItemForTransfer(source, count - offered.getCount());
    }

    private void mergeWheelStack(final ItemStack stack, final int first, final int end) {
        // Match the usual order of merging into existing stacks before filling empty slots.
        for (int pass = 0; pass < 2 && !stack.isEmpty(); pass++) {
            for (int index = first; index < end && !stack.isEmpty(); index++) {
                final Slot slot = this.inventorySlots.get(index);
                if (slot.getStack().isEmpty() == (pass == 1) && slot.isItemValid(stack)
                        && !BogoInventoryMoves.isLocked(slot, this.player)) {
                    this.mergeItemStack(stack, index, index + 1, false);
                }
            }
        }
    }
}

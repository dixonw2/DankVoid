package p455w0rd.danknull.blocks.tiles;

import java.util.HashSet;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.server.management.PlayerChunkMapEntry;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import p455w0rd.danknull.core.config.Config;
import p455w0rd.danknull.inventory.DankNullReplicaHandler;
import p455w0rd.danknull.items.ItemDankNullReplica;
import p455w0rd.danknull.util.Tags;

public class TileDankNullDockReplica extends TileEntity {

    private final IItemHandler automation = new DockAutomation();
    private final Set<EntityPlayer> autoSortPausedBy = new HashSet<>();
    private ItemStack dank = ItemStack.EMPTY;
    private ItemStack displayItem = ItemStack.EMPTY;
    private boolean displayGhost;
    @Nullable
    private DankNullReplicaHandler handler;

    public ItemStack getDank() {
        return this.dank;
    }

    public ItemStack getDisplayItem() {
        return this.displayItem;
    }

    public boolean isDisplayGhost() {
        return this.displayGhost;
    }

    @Override
    public boolean shouldRenderInPass(final int pass) {
        return pass == 0 || pass == 1;
    }

    public boolean canAccessDank() {
        return this.handler != null && !this.isInvalid() && this.world != null
                && (this.world.isRemote || !Config.General.disableDock);
    }

    public void dock(final ItemStack stack) {
        this.setDank(stack);
        this.notifyDockChanged();
    }

    public ItemStack undock() {
        final ItemStack removed = this.dank;
        this.setDank(ItemStack.EMPTY);
        return removed;
    }

    public void notifyDockChanged() {
        this.markDirty();
        final IBlockState state = this.world.getBlockState(this.pos);
        this.world.notifyBlockUpdate(this.pos, state, state, 3);
        this.world.notifyNeighborsOfStateChange(this.pos, state.getBlock(), false);
    }

    private void setDank(final ItemStack stack) {
        if (this.handler != null) {
            this.handler.setOnSaved(null);
            this.handler.setAutoSortPaused(false);
        }
        this.autoSortPausedBy.clear();
        this.dank = stack;
        this.handler = ItemDankNullReplica.getHandler(stack);
        if (this.handler != null) {
            this.handler.setOnSaved(this::onDankSaved);
        }
        this.updateDisplayItem();
    }

    public void setAutoSortPaused(final EntityPlayer player, final boolean paused) {
        if (paused) {
            this.autoSortPausedBy.add(player);
        } else {
            this.autoSortPausedBy.remove(player);
        }
        this.handler.setAutoSortPaused(!this.autoSortPausedBy.isEmpty());
    }

    private void onDankSaved() {
        if (this.world instanceof WorldServer) {
            this.markDirty();
            if (this.updateDisplayItem()) {
                final PlayerChunkMapEntry chunk = ((WorldServer) this.world).getPlayerChunkMap()
                        .getEntry(this.pos.getX() >> 4, this.pos.getZ() >> 4);
                if (chunk != null) {
                    // Only the display changed. Keep the client inventory and any open GUI bound to the same stack.
                    chunk.sendPacket(new SPacketUpdateTileEntity(this.pos, 0, this.writeDisplay(new NBTTagCompound())));
                }
            }
            if (this.handler.hasReadyAutoSort()) {
                // A storage bus can access the same slot repeatedly in one transfer.
                this.world.scheduleUpdate(this.pos, this.getBlockType(), 1);
            }
        }
    }

    private boolean updateDisplayItem() {
        ItemStack item = ItemStack.EMPTY;
        boolean ghost = false;
        if (this.handler != null) {
            final int slot = this.handler.getSelected();
            if (slot >= 0 && slot < this.handler.getSlots()) {
                item = this.handler.getSlotItem(slot);
                ghost = !item.isEmpty() && this.handler.getStackInSlot(slot).isEmpty();
            }
        }
        if (ghost == this.displayGhost
                && (item == this.displayItem || ItemHandlerHelper.canItemStacksStack(item, this.displayItem))) {
            return false;
        }
        this.displayItem = item.isEmpty() ? ItemStack.EMPTY : ItemHandlerHelper.copyStackWithSize(item, 1);
        this.displayGhost = ghost;
        return true;
    }

    private NBTTagCompound writeDisplay(final NBTTagCompound nbt) {
        nbt.setTag(Tags.DISPLAY_ITEM, this.displayItem.serializeNBT());
        nbt.setBoolean(Tags.DISPLAY_GHOST, this.displayGhost);
        return nbt;
    }

    private void readDisplay(final NBTTagCompound nbt) {
        this.displayItem = new ItemStack(nbt.getCompoundTag(Tags.DISPLAY_ITEM));
        this.displayGhost = nbt.getBoolean(Tags.DISPLAY_GHOST);
    }

    public void sortPendingContents() {
        if (this.canAccessDank() && this.handler.hasReadyAutoSort()) {
            this.handler.sortContents();
        }
    }

    @Override
    public boolean hasCapability(final Capability<?> capability, @Nullable final EnumFacing face) {
        return capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY ? this.canAccessDank()
                : super.hasCapability(capability, face);
    }

    @Override
    @Nullable
    public <T> T getCapability(final Capability<T> capability, @Nullable final EnumFacing face) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return this.canAccessDank() ? CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(this.automation) : null;
        }
        return super.getCapability(capability, face);
    }

    @Override
    public void readFromNBT(final NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        this.setDank(new ItemStack(nbt.getCompoundTag(Tags.DOCKED_STACK)));
    }

    @Override
    public NBTTagCompound writeToNBT(final NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        nbt.setTag(Tags.DOCKED_STACK, this.dank.serializeNBT());
        return nbt;
    }

    @Override
    public NBTTagCompound getUpdateTag() {
        return this.writeDisplay(this.writeToNBT(new NBTTagCompound()));
    }

    @Override
    public void handleUpdateTag(final NBTTagCompound nbt) {
        super.handleUpdateTag(nbt);
        this.readDisplay(nbt);
    }

    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        return new SPacketUpdateTileEntity(this.pos, 0, this.getUpdateTag());
    }

    @Override
    public void onDataPacket(final NetworkManager network, final SPacketUpdateTileEntity packet) {
        final NBTTagCompound nbt = packet.getNbtCompound();
        if (nbt.hasKey(Tags.DOCKED_STACK)) {
            this.handleUpdateTag(nbt);
        } else {
            this.readDisplay(nbt);
        }
    }

    private final class DockAutomation implements IItemHandler {
        @Override
        public int getSlots() {
            return canAccessDank() ? handler.getSlots() : 0;
        }

        @Override
        public ItemStack getStackInSlot(final int slot) {
            if (!canAccessDank()) {
                return ItemStack.EMPTY;
            }
            final ItemStack stored = handler.getStackInSlot(slot);
            final int available = stored.getCount() - handler.getExtractionMode(stored).getKeepCount();
            return available > 0 ? ItemHandlerHelper.copyStackWithSize(stored, available) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(final int slot, final ItemStack stack, final boolean simulate) {
            return canAccessDank() && Config.General.allowDockInsertion
                    ? handler.insertItemFromAutomation(slot, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(final int slot, final int amount, final boolean simulate) {
            return canAccessDank() ? handler.extractItemForAutomation(slot, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(final int slot) {
            return canAccessDank() ? handler.getSlotLimit(slot) : 0;
        }

        @Override
        public boolean isItemValid(final int slot, final ItemStack stack) {
            return canAccessDank() && Config.General.allowDockInsertion && handler.canInsertFromAutomation(slot, stack);
        }
    }
}

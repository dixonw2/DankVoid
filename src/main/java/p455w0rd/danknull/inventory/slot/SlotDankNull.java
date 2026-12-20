package p455w0rd.danknull.inventory.slot;

import net.minecraft.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;
import p455w0rd.danknull.inventory.DankNullHandler;

public class SlotDankNull extends SlotItemHandler {

    public SlotDankNull(final DankNullHandler handler,
            final int index, final int x, final int y) {
        super(handler, index, x, y);
    }

    @Override
    public DankNullHandler getItemHandler() {
        return (DankNullHandler) super.getItemHandler();
    }

    @Override
    public ItemStack decrStackSize(final int amount) {
        return this.getItemHandler().extractItemForTransfer(this.getSlotIndex(), amount);
    }

    @Override
    public boolean isItemValid(final ItemStack stack) {
        return this.getItemHandler().canInsertIntoSlot(this.getSlotIndex(), stack);
    }

    @Override
    public int getItemStackLimit(final ItemStack stack) {
        return this.isItemValid(stack) ? Math.min(this.getSlotStackLimit(), stack.getMaxStackSize()) : 0;
    }

    @Override
    public void onSlotChanged() {
        this.getItemHandler().markSlotChanged(this.getSlotIndex());
    }
}

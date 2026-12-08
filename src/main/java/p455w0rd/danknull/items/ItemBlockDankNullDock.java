package p455w0rd.danknull.items;

import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import p455w0rd.danknull.blocks.DankBlocks;
import p455w0rd.danknull.core.config.Config;

public class ItemBlockDankNullDock extends ItemBlock {

    public ItemBlockDankNullDock() {
        super(DankBlocks.DANKNULL_DOCK);
        this.setRegistryName(this.getBlock().getRegistryName());
    }

    @Override
    public String getItemStackDisplayName(final ItemStack stack) {
        return Config.Legacy.formatDisplayName(super.getItemStackDisplayName(stack));
    }
}

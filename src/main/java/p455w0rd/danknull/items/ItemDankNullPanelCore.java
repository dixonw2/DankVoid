package p455w0rd.danknull.items;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import p455w0rd.danknull.core.CreativeTab;
import p455w0rd.danknull.core.config.Config;

public class ItemDankNullPanelCore extends Item {
    public ItemDankNullPanelCore() {
        this.setRegistryName("dank_null_panel_core");
        this.setCreativeTab(CreativeTab.INSTANCE);
        this.setTranslationKey("dankVoid.panelCore");
    }

    @Override
    public String getItemStackDisplayName(final ItemStack stack) {
        return Config.Legacy.formatDisplayName(super.getItemStackDisplayName(stack));
    }

}

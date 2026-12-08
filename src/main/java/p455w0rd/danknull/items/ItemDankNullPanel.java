package p455w0rd.danknull.items;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.IRarity;
import p455w0rd.danknull.core.CreativeTab;
import p455w0rd.danknull.core.config.Config;

public class ItemDankNullPanel extends Item {
    public final DankNullTier tier;

    public ItemDankNullPanel(final DankNullTier tier) {
        this.tier = tier;
        this.setRegistryName(this.tier.getDankNullPanelRegistryName());
        this.setCreativeTab(CreativeTab.INSTANCE);
        this.setTranslationKey(this.tier.getUnlocalizedNameForDankVoidPanel());
    }

    @Override
    public IRarity getForgeRarity(final ItemStack stack) {
        return this.tier;
    }

    @Override
    public String getItemStackDisplayName(final ItemStack stack) {
        return Config.Legacy.formatDisplayName(super.getItemStackDisplayName(stack));
    }
}

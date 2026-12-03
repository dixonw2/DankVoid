package p455w0rd.danknull.recipes;

import net.minecraftforge.oredict.ShapedOreRecipe;
import p455w0rd.danknull.items.ItemDankNullPanelReplica;
import p455w0rd.danknull.items.ItemDankNullReplica;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;

public class RecipeDankNullUpgradeReplica extends ShapedOreRecipe {
    private final ItemDankNullReplica input;

    public RecipeDankNullUpgradeReplica(final ItemDankNullReplica input,
            final ItemDankNullPanelReplica panel, final ItemDankNullReplica output) {
        super(null, new ItemStack(output),
                " P ",
                "PDP",
                " P ",
                'P', panel,
                'D', input);
        this.input = input;
    }

    @Override
    public ItemStack getCraftingResult(final InventoryCrafting inventory) {
        for (int slot = 0; slot < inventory.getSizeInventory(); slot++) {
            final ItemStack dank = inventory.getStackInSlot(slot);
            if (dank.getItem() == this.input) {
                final ItemStack result = super.getCraftingResult(inventory);
                if (dank.hasTagCompound()) {
                    result.setTagCompound(dank.getTagCompound().copy());
                }
                return result;
            }
        }
        return ItemStack.EMPTY;
    }
}
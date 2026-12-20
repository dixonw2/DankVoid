package p455w0rd.danknull.recipes;

import net.minecraftforge.oredict.ShapedOreRecipe;
import p455w0rd.danknull.items.ItemDankNullPanel;
import p455w0rd.danknull.items.ItemDankNull;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;

public class RecipeDankNullUpgrade extends ShapedOreRecipe {
    private final ItemDankNull input;

    public RecipeDankNullUpgrade(final ItemDankNull input,
            final ItemDankNullPanel panel, final ItemDankNull output) {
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
package p455w0rd.danknull.recipes;

import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.world.World;
import net.minecraftforge.oredict.DyeUtils;
import net.minecraftforge.registries.IForgeRegistryEntry;
import p455w0rd.danknull.core.config.Config;
import p455w0rd.danknull.items.ItemDankNullReplica;

public class RecipeDankNullDyeReplica extends IForgeRegistryEntry.Impl<IRecipe> implements IRecipe {

    @Override
    public boolean matches(final InventoryCrafting inventory, final World world) {
        return !findDank(inventory).isEmpty();
    }

    private static ItemStack findDank(final InventoryCrafting inventory) {
        if (Config.General.disableDankDyeing) {
            return ItemStack.EMPTY;
        }

        ItemStack dank = ItemStack.EMPTY;
        boolean hasDye = false;
        for (int slot = 0; slot < inventory.getSizeInventory(); slot++) {
            final ItemStack stack = inventory.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.getItem() instanceof ItemDankNullReplica) {
                if (!dank.isEmpty()) {
                    return ItemStack.EMPTY;
                }
                dank = stack;
            } else if (DyeUtils.colorFromStack(stack).isPresent()) {
                hasDye = true;
            } else {
                return ItemStack.EMPTY;
            }
        }
        return hasDye ? dank : ItemStack.EMPTY;
    }

    @Override
    public ItemStack getCraftingResult(final InventoryCrafting inventory) {
        final ItemStack dank = findDank(inventory);
        if (dank.isEmpty()) {
            return ItemStack.EMPTY;
        }

        final int existingColor = ItemDankNullReplica.getFrameColor(dank);
        int red = existingColor == -1 ? 0 : (existingColor >> 16) & 255;
        int green = existingColor == -1 ? 0 : (existingColor >> 8) & 255;
        int blue = existingColor == -1 ? 0 : existingColor & 255;
        int brightness = Math.max(red, Math.max(green, blue));
        int colors = existingColor == -1 ? 0 : 1;
        for (int slot = 0; slot < inventory.getSizeInventory(); slot++) {
            final ItemStack stack = inventory.getStackInSlot(slot);
            if (stack.isEmpty() || stack == dank) {
                continue;
            }
            final EnumDyeColor dye = DyeUtils.colorFromStack(stack).get();
            final float[] rgb = dye.getColorComponentValues();
            final int dyeRed = (int) (rgb[0] * 255);
            final int dyeGreen = (int) (rgb[1] * 255);
            final int dyeBlue = (int) (rgb[2] * 255);
            red += dyeRed;
            green += dyeGreen;
            blue += dyeBlue;
            brightness += Math.max(dyeRed, Math.max(dyeGreen, dyeBlue));
            colors++;
        }

        red /= colors;
        green /= colors;
        blue /= colors;
        final int brightest = Math.max(red, Math.max(green, blue));
        final float averageBrightness = (float) brightness / colors;
        final int color = brightest == 0 ? 0
                : ((int) (red * averageBrightness / brightest) << 16)
                        | ((int) (green * averageBrightness / brightest) << 8)
                        | (int) (blue * averageBrightness / brightest);

        final ItemStack result = dank.copy();
        result.setCount(1);
        ItemDankNullReplica.setFrameColor(result, color);
        return result;
    }

    @Override
    public boolean canFit(final int width, final int height) {
        return width * height >= 2;
    }

    @Override
    public ItemStack getRecipeOutput() {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean isDynamic() {
        return true;
    }
}

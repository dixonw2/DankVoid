package p455w0rd.danknull.core.integration;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.IModRegistry;
import mezz.jei.api.JEIPlugin;
import mezz.jei.api.ingredients.VanillaTypes;
import net.minecraft.item.ItemStack;
import p455w0rd.danknull.blocks.DankBlocks;
import p455w0rd.danknull.items.DankItems;

import javax.annotation.Nonnull;
import java.util.Arrays;

/**
 * @author p455w0rd
 */
@JEIPlugin
public class JEI implements IModPlugin {

    @Override
    public void register(@Nonnull final IModRegistry registry) {
        registry.addIngredientInfo(Arrays.asList(
                new ItemStack(DankItems.REDSTONE_DANKNULL),
                new ItemStack(DankItems.LAPIS_DANKNULL),
                new ItemStack(DankItems.IRON_DANKNULL),
                new ItemStack(DankItems.GOLD_DANKNULL),
                new ItemStack(DankItems.DIAMOND_DANKNULL),
                new ItemStack(DankItems.EMERALD_DANKNULL),
                new ItemStack(DankItems.CREATIVE_DANKNULL)),
                VanillaTypes.ITEM, "dankVoid.integration.jei.dank.desc");
        registry.addIngredientInfo(new ItemStack(DankBlocks.DANKNULL_DOCK), VanillaTypes.ITEM,
                "dankVoid.integration.jei.dock.desc");
    }
}

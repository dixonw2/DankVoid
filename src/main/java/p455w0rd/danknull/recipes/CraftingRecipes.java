package p455w0rd.danknull.recipes;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.crafting.CraftingHelper.ShapedPrimer;
import net.minecraftforge.common.crafting.IShapedRecipe;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.IForgeRegistryModifiable;
import p455w0rd.danknull.DankNull;
import p455w0rd.danknull.core.config.Config;
import p455w0rd.danknull.items.DankItems;
import p455w0rd.danknull.items.ItemDankNullPanel;

/**
 * @author p455w0rd
 */
@EventBusSubscriber(modid = DankNull.MOD_ID)
public class CraftingRecipes {

    @SubscribeEvent
    public static void registerRecipes(final RegistryEvent.Register<IRecipe> event) {
        final IForgeRegistry<IRecipe> registry = event.getRegistry();
        registerPanelRecipes((IForgeRegistryModifiable<IRecipe>) registry);

        registry.register(new RecipeDankNullDye()
                .setRegistryName(new ResourceLocation(DankNull.MOD_ID, "dank_null_dye")));

        // Legacy pack scripts remove the five-panel recipes by their original IDs.
        final boolean legacy = Config.General.legacyRecipes;
        registry.register(new RecipeDankNullUpgrade(
                DankItems.REDSTONE_DANKNULL,
                DankItems.LAPIS_PANEL,
                DankItems.LAPIS_DANKNULL)
                .setRegistryName(new ResourceLocation(DankNull.MOD_ID, legacy ? "redstoneToLapis" : "dank_null_1")));
        registry.register(new RecipeDankNullUpgrade(
                DankItems.LAPIS_DANKNULL,
                DankItems.IRON_PANEL,
                DankItems.IRON_DANKNULL)
                .setRegistryName(new ResourceLocation(DankNull.MOD_ID, legacy ? "lapisToIron" : "dank_null_2")));
        registry.register(new RecipeDankNullUpgrade(
                DankItems.IRON_DANKNULL,
                DankItems.GOLD_PANEL,
                DankItems.GOLD_DANKNULL)
                .setRegistryName(new ResourceLocation(DankNull.MOD_ID, legacy ? "ironToGold" : "dank_null_3")));
        registry.register(new RecipeDankNullUpgrade(
                DankItems.GOLD_DANKNULL,
                DankItems.DIAMOND_PANEL,
                DankItems.DIAMOND_DANKNULL)
                .setRegistryName(new ResourceLocation(DankNull.MOD_ID, legacy ? "goldToDiamond" : "dank_null_4")));
        registry.register(new RecipeDankNullUpgrade(
                DankItems.DIAMOND_DANKNULL,
                DankItems.EMERALD_PANEL,
                DankItems.EMERALD_DANKNULL)
                .setRegistryName(new ResourceLocation(DankNull.MOD_ID, legacy ? "diamondToEmerald" : "dank_null_5")));
    }

    private static void registerPanelRecipes(final IForgeRegistryModifiable<IRecipe> registry) {
        for (final Item item : DankItems.getItems()) {
            if (item instanceof ItemDankNullPanel) {
                final ItemDankNullPanel panel = (ItemDankNullPanel) item;
                final IShapedRecipe original = (IShapedRecipe) registry.remove(
                        new ResourceLocation(DankNull.MOD_ID, panel.getRegistryName().getPath() + "_legacy"));
                if (!Config.General.legacyRecipes) {
                    continue;
                }
                final ShapedPrimer primer = new ShapedPrimer();
                primer.input = original.getIngredients();
                primer.width = original.getRecipeWidth();
                primer.height = original.getRecipeHeight();
                primer.mirrored = true;
                registry.register(new ShapedOreRecipe(null, new ItemStack(panel), primer)
                        .setRegistryName(panel.getRegistryName()));

                final ResourceLocation dankId = panel.tier.getDankNullRegistryName();
                final Item dank = ForgeRegistries.ITEMS.getValue(dankId);
                registry.register(new ShapedOreRecipe(null, dank, " P ", "PPP", " P ", 'P', panel)
                        .setRegistryName(dankId));
            }
        }

        if (Config.General.legacyRecipes) {
            registry.remove(DankItems.PANEL_CORE.getRegistryName());
        }
    }
}

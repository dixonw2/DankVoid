package p455w0rd.danknull.recipes;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.crafting.CraftingHelper;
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
import p455w0rd.danknull.items.ItemDankNullPanelReplica;

/**
 * @author p455w0rd
 */
@EventBusSubscriber(modid = DankNull.MOD_ID)
public class CraftingRecipes {

    @SubscribeEvent
    public static void registerRecipes(final RegistryEvent.Register<IRecipe> event) {
        final IForgeRegistry<IRecipe> registry = event.getRegistry();
        if (Config.General.legacyRecipes) {
            registerLegacyReplicaRecipes((IForgeRegistryModifiable<IRecipe>) registry);
        }

        registry.register(new RecipeDankNullDyeReplica()
                .setRegistryName(new ResourceLocation(DankNull.MOD_ID, "dank_null_dye_replica")));

        registry.registerAll(
                createDankNullUpgrade("redstoneToLapis", new ItemStack(DankItems.LAPIS_PANEL),
                        new ItemStack(DankItems.REDSTONE_DANKNULL)),
                createDankNullUpgrade("lapisToIron", new ItemStack(DankItems.IRON_PANEL),
                        new ItemStack(DankItems.LAPIS_DANKNULL)),
                createDankNullUpgrade("ironToGold", new ItemStack(DankItems.GOLD_PANEL),
                        new ItemStack(DankItems.IRON_DANKNULL)),
                createDankNullUpgrade("goldToDiamond", new ItemStack(DankItems.DIAMOND_PANEL),
                        new ItemStack(DankItems.GOLD_DANKNULL)),
                createDankNullUpgrade("diamondToEmerald", new ItemStack(DankItems.EMERALD_PANEL),
                        new ItemStack(DankItems.DIAMOND_DANKNULL)));

        registry.register(new RecipeDankNullUpgradeReplica(
                DankItems.REDSTONE_REPLICA,
                DankItems.LAPIS_PANEL_REPLICA,
                DankItems.LAPIS_REPLICA)
                .setRegistryName(new ResourceLocation(DankNull.MOD_ID, "dank_null_1_replica")));
        registry.register(new RecipeDankNullUpgradeReplica(
                DankItems.LAPIS_REPLICA,
                DankItems.IRON_PANEL_REPLICA,
                DankItems.IRON_REPLICA)
                .setRegistryName(new ResourceLocation(DankNull.MOD_ID, "dank_null_2_replica")));
        registry.register(new RecipeDankNullUpgradeReplica(
                DankItems.IRON_REPLICA,
                DankItems.GOLD_PANEL_REPLICA,
                DankItems.GOLD_REPLICA)
                .setRegistryName(new ResourceLocation(DankNull.MOD_ID, "dank_null_3_replica")));
        registry.register(new RecipeDankNullUpgradeReplica(
                DankItems.GOLD_REPLICA,
                DankItems.DIAMOND_PANEL_REPLICA,
                DankItems.DIAMOND_REPLICA)
                .setRegistryName(new ResourceLocation(DankNull.MOD_ID, "dank_null_4_replica")));
        registry.register(new RecipeDankNullUpgradeReplica(
                DankItems.DIAMOND_REPLICA,
                DankItems.EMERALD_PANEL_REPLICA,
                DankItems.EMERALD_REPLICA)
                .setRegistryName(new ResourceLocation(DankNull.MOD_ID, "dank_null_5_replica")));
    }

    private static void registerLegacyReplicaRecipes(final IForgeRegistryModifiable<IRecipe> registry) {
        for (final Item item : DankItems.getItems()) {
            if (item instanceof ItemDankNullPanelReplica) {
                final ItemDankNullPanelReplica panel = (ItemDankNullPanelReplica) item;
                final IShapedRecipe original = (IShapedRecipe) registry.remove(panel.tier.getDankNullPanelRegistryName());
                final ShapedPrimer primer = new ShapedPrimer();
                primer.input = original.getIngredients();
                primer.width = original.getRecipeWidth();
                primer.height = original.getRecipeHeight();
                primer.mirrored = true;
                registry.register(new ShapedOreRecipe(null, new ItemStack(panel), primer)
                        .setRegistryName(panel.getRegistryName()));

                final ResourceLocation dankId = panel.tier.getDankNullRegistryReplicaName();
                final Item dank = ForgeRegistries.ITEMS.getValue(dankId);
                final ResourceLocation recipeId = dank == DankItems.REDSTONE_REPLICA ? dankId
                        : new ResourceLocation(DankNull.MOD_ID, dankId.getPath() + "_from_panels");
                registry.register(new ShapedOreRecipe(null, dank, " P ", "PPP", " P ", 'P', panel)
                        .setRegistryName(recipeId));
            }
        }

        registry.remove(DankItems.PANEL_CORE.getRegistryName());
    }

    private static IRecipe createDankNullUpgrade(final String recipeName, final ItemStack panel, final ItemStack dank) {
        final ShapedPrimer primer = CraftingHelper.parseShaped(" a ", "aba", " a ", 'a', panel, 'b', dank);
        return new RecipeDankNullUpgrade(primer.input)
                .setRegistryName(new ResourceLocation(DankNull.MOD_ID, recipeName));
    }

}

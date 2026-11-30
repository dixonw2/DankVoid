package p455w0rd.danknull.client.render;

import javax.vecmath.Matrix4f;

import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.tileentity.TileEntityItemStackRenderer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import org.apache.commons.lang3.tuple.Pair;
import p455w0rd.danknull.DankNull;
import p455w0rd.danknull.core.config.Config;
import p455w0rd.danknull.init.ModItems;
import p455w0rd.danknull.items.DankNullTier;
import p455w0rd.danknull.items.ItemDankNullPanelReplica;
import p455w0rd.danknull.items.ItemDankNullReplica;

@Mod.EventBusSubscriber(modid = DankNull.MOD_ID, value = Side.CLIENT)
public final class DankNullReplicaRenderer extends TileEntityItemStackRenderer {
    private final IBakedModel model;
    private final DankNullTier tier;

    private DankNullReplicaRenderer(final IBakedModel model, final DankNullTier tier) {
        this.model = model;
        this.tier = tier;
    }

    @SubscribeEvent
    public static void onModelBake(final ModelBakeEvent event) {
        for (final Item item : ModItems.getItems()) {
            if (item instanceof ItemDankNullReplica) {
                registerRenderer(event, item, ((ItemDankNullReplica) item).tier);
            } else if (item instanceof ItemDankNullPanelReplica) {
                registerRenderer(event, item, ((ItemDankNullPanelReplica) item).tier);
            }
        }
    }

    private static void registerRenderer(final ModelBakeEvent event, final Item item, final DankNullTier tier) {
        final ModelResourceLocation location = new ModelResourceLocation(item.getRegistryName(), "inventory");
        final IBakedModel model = event.getModelRegistry().getObject(location);
        if (model == null) {
            return;
        }

        item.setTileEntityItemStackRenderer(new DankNullReplicaRenderer(model, tier));
        event.getModelRegistry().putObject(location, new BakedModelWrapper<IBakedModel>(model) {
            @Override
            public boolean isBuiltInRenderer() {
                return Config.Legacy.itemGlint;
            }

            @Override
            public Pair<? extends IBakedModel, Matrix4f> handlePerspective(final TransformType transform) {
                return Pair.of(this, this.originalModel.handlePerspective(transform).getRight());
            }
        });
    }

    @Override
    public void renderByItem(final ItemStack stack, final float partialTicks) {
        RenderModel.render(this.model, stack);
        GlintEffectRenderer.apply(this.model, this.tier.ordinal(), Config.Legacy.itemGlintSlow ? 9000L : 3000L);
    }
}

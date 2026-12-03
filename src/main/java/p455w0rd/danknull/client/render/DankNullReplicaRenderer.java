package p455w0rd.danknull.client.render;

import java.util.List;

import javax.vecmath.Matrix4f;

import org.apache.commons.lang3.tuple.Pair;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

import net.minecraft.block.BlockTorch;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.GlStateManager.DestFactor;
import net.minecraft.client.renderer.GlStateManager.SourceFactor;
import net.minecraft.client.renderer.RenderItem;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntityItemStackRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.client.ForgeHooksClient;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.pipeline.LightUtil;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import p455w0rd.danknull.DankNull;
import p455w0rd.danknull.core.config.Config;
import p455w0rd.danknull.init.ModItems;
import p455w0rd.danknull.inventory.DankNullReplicaHandler;
import p455w0rd.danknull.items.DankNullTier;
import p455w0rd.danknull.items.ItemDankNullPanelReplica;
import p455w0rd.danknull.items.ItemDankNullReplica;

@Mod.EventBusSubscriber(modid = DankNull.MOD_ID, value = Side.CLIENT)
public final class DankNullReplicaRenderer extends TileEntityItemStackRenderer {
    private static final int ROTATION_PERIOD_MILLIS = 12000;
    private static final int GHOST_ALPHA = 160;

    private final IBakedModel model;
    private final DankNullTier tier;
    private TransformType transform = TransformType.NONE;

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

        final DankNullReplicaRenderer renderer = new DankNullReplicaRenderer(model, tier);
        final boolean dank = item instanceof ItemDankNullReplica;
        item.setTileEntityItemStackRenderer(renderer);
        event.getModelRegistry().putObject(location, new BakedModelWrapper<IBakedModel>(model) {
            @Override
            public boolean isBuiltInRenderer() {
                return isHeld(renderer.transform) || Config.Legacy.itemGlint;
            }

            @Override
            public Pair<? extends IBakedModel, Matrix4f> handlePerspective(final TransformType transform) {
                renderer.transform = dank ? transform : TransformType.NONE;
                return Pair.of(this, this.originalModel.handlePerspective(transform).getRight());
            }
        });
    }

    @Override
    public void renderByItem(final ItemStack stack, final float partialTicks) {
        final TransformType perspective = this.transform;
        this.transform = TransformType.NONE;
        if (isHeld(perspective)) {
            drawSelectedItem(stack, isFirstPerson(perspective));
        }
        RenderModel.render(this.model, stack);
        if (Config.Legacy.itemGlint) {
            GlintEffectRenderer.apply(this.model, this.tier.ordinal(), Config.Legacy.itemGlintSlow ? 9000L : 3000L);
        }
    }

    private static boolean isFirstPerson(final TransformType transform) {
        return transform == TransformType.FIRST_PERSON_LEFT_HAND || transform == TransformType.FIRST_PERSON_RIGHT_HAND;
    }

    private static boolean isHeld(final TransformType transform) {
        return isFirstPerson(transform) || transform == TransformType.THIRD_PERSON_LEFT_HAND
                || transform == TransformType.THIRD_PERSON_RIGHT_HAND;
    }

    private static void drawSelectedItem(final ItemStack dank, final boolean firstPerson) {
        final DankNullReplicaHandler handler = ItemDankNullReplica.getHandler(dank);
        if (handler == null) {
            return;
        }
        final int slot = handler.getSelected();
        if (slot < 0 || slot >= handler.getSlots()) {
            return;
        }
        final ItemStack selected = handler.getSlotItem(slot);
        if (selected.isEmpty()) {
            return;
        }

        final Minecraft mc = Minecraft.getMinecraft();
        final RenderItem renderItem = mc.getRenderItem();
        final boolean ghost = handler.getStackInSlot(slot).isEmpty();
        final Item item = selected.getItem();
        final boolean block = item instanceof ItemBlock && !(((ItemBlock) item).getBlock() instanceof BlockTorch);
        final float scale = block ? 0.4F : 0.5F;
        // The original held model raises flat items farther than blocks.
        final float height = block ? (firstPerson ? 0.8F : 0.56F) : (firstPerson ? 1.0F : 0.7F);
        final float angle = 360.0F * (Minecraft.getSystemTime() % ROTATION_PERIOD_MILLIS) / ROTATION_PERIOD_MILLIS;
        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(0.5F, height, 0.5F);
            GlStateManager.scale(scale, scale, scale);
            GlStateManager.rotate(angle, 1.0F, 1.0F, 1.0F);
            final IBakedModel model = ForgeHooksClient.handleCameraTransforms(
                    renderItem.getItemModelWithOverrides(selected, mc.world, mc.player), TransformType.NONE, false);
            if (ghost && !model.isBuiltInRenderer()) {
                drawGhostModel(mc, selected, model);
            } else {
                if (ghost) {
                    GL14.glBlendColor(0.0F, 0.0F, 0.0F, GHOST_ALPHA / 255.0F);
                    GlStateManager.blendFunc(SourceFactor.CONSTANT_ALPHA, DestFactor.ONE_MINUS_CONSTANT_ALPHA);
                }
                renderItem.renderItem(selected, model);
            }
        } finally {
            GlStateManager.popMatrix();
            if (ghost) {
                GL14.glBlendColor(0.0F, 0.0F, 0.0F, 0.0F);
            }
            mc.getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(SourceFactor.SRC_ALPHA, DestFactor.ONE_MINUS_SRC_ALPHA,
                    SourceFactor.ONE, DestFactor.ZERO);
        }
    }

    private static void drawGhostModel(final Minecraft mc, final ItemStack stack, final IBakedModel model) {
        GlStateManager.translate(-0.5F, -0.5F, -0.5F);
        final Tessellator tessellator = Tessellator.getInstance();
        final BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.ITEM);
        for (final EnumFacing face : EnumFacing.VALUES) {
            drawGhostQuads(mc, stack, buffer, model.getQuads(null, face, 0L));
        }
        drawGhostQuads(mc, stack, buffer, model.getQuads(null, null, 0L));
        tessellator.draw();
    }

    private static void drawGhostQuads(final Minecraft mc, final ItemStack stack, final BufferBuilder buffer,
            final List<BakedQuad> quads) {
        for (final BakedQuad quad : quads) {
            final int tint = quad.hasTintIndex() ? mc.getItemColors().colorMultiplier(stack, quad.getTintIndex())
                    : 0xFFFFFF;
            LightUtil.renderQuadColor(buffer, quad, (GHOST_ALPHA << 24) | (tint & 0xFFFFFF));
        }
    }
}

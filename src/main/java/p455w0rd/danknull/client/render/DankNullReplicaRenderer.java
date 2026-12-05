package p455w0rd.danknull.client.render;

import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;

import javax.vecmath.Matrix4f;

import org.apache.commons.lang3.tuple.Pair;
import org.lwjgl.BufferUtils;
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
import net.minecraftforge.client.event.ColorHandlerEvent;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.pipeline.LightUtil;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import p455w0rd.danknull.DankNull;
import p455w0rd.danknull.core.config.Config;
import p455w0rd.danknull.inventory.DankNullReplicaHandler;
import p455w0rd.danknull.items.DankItems;
import p455w0rd.danknull.items.DankNullTier;
import p455w0rd.danknull.items.ItemDankNullPanel;
import p455w0rd.danknull.items.ItemDankNullPanelCore;
import p455w0rd.danknull.items.ItemDankNullPanelReplica;
import p455w0rd.danknull.items.ItemDankNullReplica;

@Mod.EventBusSubscriber(modid = DankNull.MOD_ID, value = Side.CLIENT)
public final class DankNullReplicaRenderer extends TileEntityItemStackRenderer {
    private static final int ROTATION_PERIOD_MILLIS = 12000;
    private static final int GHOST_ALPHA = 160;
    private static final int UNDYED_FRAME_COLOR = 0x333333;
    private static final FloatBuffer MODEL_VIEW = BufferUtils.createFloatBuffer(16);
    private static final String GLASS_TEXTURE_PREFIX = DankNull.MOD_ID + ":items/danknull/glass_";

    private final IBakedModel model;
    private final DankNullTier tier;
    private final List<BakedQuad> frame = new ArrayList<>();
    private final List<BakedQuad> glass = new ArrayList<>();
    private TransformType transform = TransformType.NONE;

    private DankNullReplicaRenderer(final IBakedModel model, final DankNullTier tier, final boolean dank) {
        this.model = model;
        this.tier = tier;
        if (dank) {
            for (final EnumFacing face : EnumFacing.VALUES) {
                this.splitCageQuads(model.getQuads(null, face, 0L));
            }
            this.splitCageQuads(model.getQuads(null, null, 0L));
        }
    }

    private void splitCageQuads(final List<BakedQuad> quads) {
        for (final BakedQuad quad : quads) {
            (quad.getSprite().getIconName().startsWith(GLASS_TEXTURE_PREFIX) ? this.glass : this.frame).add(quad);
        }
    }

    @SubscribeEvent
    public static void registerItemColors(final ColorHandlerEvent.Item event) {
        for (final Item item : DankItems.getItems()) {
            if (item instanceof ItemDankNullReplica) {
                event.getItemColors().registerItemColorHandler((stack, tintIndex) -> {
                    final int color = ItemDankNullReplica.getFrameColor(stack);
                    return color == -1 ? UNDYED_FRAME_COLOR : color;
                }, item);
            } else if (item instanceof ItemDankNullPanel || item instanceof ItemDankNullPanelReplica
                    || item instanceof ItemDankNullPanelCore) {
                event.getItemColors().registerItemColorHandler((stack, tintIndex) -> UNDYED_FRAME_COLOR, item);
            }
        }
    }

    @SubscribeEvent
    public static void onModelBake(final ModelBakeEvent event) {
        for (final Item item : DankItems.getItems()) {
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

        final boolean dank = item instanceof ItemDankNullReplica;
        final DankNullReplicaRenderer renderer = new DankNullReplicaRenderer(model, tier, dank);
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
            this.drawHeldModel(stack, isFirstPerson(perspective));
        } else {
            RenderModel.render(this.model, stack);
        }
        if (Config.Legacy.itemGlint) {
            final long period = Config.Legacy.itemGlintSlow ? 9000L : 3000L;
            if (Config.Legacy.superShine) {
                GlintEffectRenderer.applySuperShine(this.model, this.tier.getHexColor(false), period);
            } else {
                GlintEffectRenderer.apply(this.model, this.tier.ordinal(), period);
            }
        }
    }

    private static boolean isFirstPerson(final TransformType transform) {
        return transform == TransformType.FIRST_PERSON_LEFT_HAND || transform == TransformType.FIRST_PERSON_RIGHT_HAND;
    }

    private static boolean isHeld(final TransformType transform) {
        return isFirstPerson(transform) || transform == TransformType.THIRD_PERSON_LEFT_HAND
                || transform == TransformType.THIRD_PERSON_RIGHT_HAND;
    }

    private void drawHeldModel(final ItemStack dank, final boolean firstPerson) {
        final DankNullReplicaHandler handler = ItemDankNullReplica.getHandler(dank);
        if (handler != null) {
            final int slot = handler.getSelected();
            if (slot >= 0 && slot < handler.getSlots()) {
                final ItemStack selected = handler.getSlotItem(slot);
                if (!selected.isEmpty()) {
                    final boolean ghost = handler.getStackInSlot(slot).isEmpty();
                    if (!this.glass.isEmpty()) {
                        this.drawCageWithSelectedItem(dank, selected, ghost, firstPerson);
                        return;
                    }
                    drawSelectedItem(selected, ghost, firstPerson);
                }
            }
        }
        RenderModel.render(this.model, dank);
    }

    private void drawCageWithSelectedItem(final ItemStack dank, final ItemStack selected, final boolean ghost,
            final boolean firstPerson) {
        MODEL_VIEW.clear();
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, MODEL_VIEW);
        final org.lwjgl.util.vector.Matrix4f view = new org.lwjgl.util.vector.Matrix4f();
        view.load(MODEL_VIEW);
        if (view.invert() == null) {
            drawSelectedItem(selected, ghost, firstPerson);
            RenderModel.render(this.model, dank);
            return;
        }

        final Tessellator tessellator = Tessellator.getInstance();
        final BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.ITEM);
        RenderModel.renderQuads(buffer, this.frame, -1, dank);
        this.drawGlassQuads(buffer, view.m30, view.m32, false);
        tessellator.draw();

        drawSelectedItem(selected, ghost, firstPerson);

        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.ITEM);
        this.drawGlassQuads(buffer, view.m30, view.m32, true);
        tessellator.draw();
    }

    private void drawGlassQuads(final BufferBuilder buffer, final float eyeX, final float eyeZ,
            final boolean foreground) {
        for (final BakedQuad quad : this.glass) {
            final boolean xAxis = quad.getFace().getAxis() == EnumFacing.Axis.X;
            final float plane = Float.intBitsToFloat(quad.getVertexData()[xAxis ? 0 : 2]);
            final float eye = xAxis ? eyeX : eyeZ;
            final boolean inFrontOfItem = plane < 0.5F ? eye < plane : eye > plane;
            if (inFrontOfItem == foreground) {
                LightUtil.renderQuadColor(buffer, quad, -1);
            }
        }
    }

    private static void drawSelectedItem(final ItemStack selected, final boolean ghost, final boolean firstPerson) {
        final Minecraft mc = Minecraft.getMinecraft();
        final RenderItem renderItem = mc.getRenderItem();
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
